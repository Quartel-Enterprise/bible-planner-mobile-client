// Draws the store listing's art (docs/store-listing-screenshots.md): for each device and language, the screens of
// STORY in a device, on the listing's blue, under the title and line copy.tsv gives them. The captures are bare
// screens: the iOS app's, which capture-ios.sh takes on the simulator, the Mac app's window, which capture-mac.sh
// photographs, and the Android app's, which Robolectric draws for Google Play. Each page is laid out in a headless Chrome (../chrome.mjs) and written to
// store_listings/listing-art/<device>/<tag>/<file>.png, opaque.
//
//   node scripts/store-screenshots/listing-art/compose.mjs
//   ART_DEVICES=iphone_6_7,ipad_13 ART_LOCALES=en-US,pt-BR node scripts/store-screenshots/listing-art/compose.mjs
//   ART_STORE=app-store node scripts/store-screenshots/listing-art/compose.mjs
//   ART_STORE=mac node scripts/store-screenshots/listing-art/compose.mjs
import { existsSync, readFileSync } from "node:fs";
import { mkdir, readFile, rm, writeFile } from "node:fs/promises";
import { join } from "node:path";
import { pathToFileURL } from "node:url";
import { launchChrome } from "../chrome.mjs";
import { describePng, withoutAlpha } from "../png.mjs";
import { narrowed, parseCopy, readLocales, readTable, ROOT, TABLES } from "../tables.mjs";

const HERE = import.meta.dirname;
export const SWIFTUI_CAPTURES = join(ROOT, "build/outputs/swiftui-screenshot-captures");
export const PLAY_CAPTURES = join(ROOT, "build/outputs/play-art-captures");
export const OUTPUT = join(ROOT, "store_listings/listing-art");
const PAGES = join(ROOT, "build/outputs/listing-art-pages");

// The logo's blue, dimmed so the app's own accents stay the brightest thing in each image.
const BACKGROUND = "#141C3D";

/**
 * The images of a listing, in shelf order: the stores sort a shelf by file name, so `file`'s prefix is the order. The
 * screen names its words in copy.tsv, the module the feature its captures are filed under, and the theme the status
 * bar's color. Google Play holds eight a device, so the study's context, the thinnest, is the App Store's alone. A
 * `tapped` screen needs a tap on a tab first, which only the iOS UI test makes, so the Mac's shelf goes without it.
 */
export const STORY = [
  { screen: "plan", file: "01_reading_plan", module: "reading_plan", theme: "dark" },
  { screen: "reader", file: "02_read", module: "read", theme: "dark" },
  { screen: "day", file: "03_day", module: "day", theme: "dark" },
  { screen: "study", file: "04_day_study", module: "day_study", theme: "dark" },
  { screen: "books", file: "05_books", module: "books", theme: "dark", tapped: true },
  { screen: "plan_light", file: "06_reading_plan_light", module: "reading_plan", theme: "light" },
  { screen: "study_context", file: "07_day_study_context", module: "day_study", theme: "dark", appStoreOnly: true, tapped: true },
  { screen: "study_questions", file: "08_day_study_questions", module: "day_study", theme: "dark", tapped: true },
  { screen: "chat", file: "09_chat", module: "chat", theme: "dark" },
];

// Where the words and the device sit, as fractions of the canvas: the words' box from `wordsTop` down `wordsHeight`, their sizes
// as fractions of its width, and the device from `deviceTop` to `deviceBottom` above the bottom edge, at most
// `deviceWidth` of the width, its bezel `bezel` of the width thick and its corners `radius` of its own width round.
const PHONE = {
  wordsTop: 0.05, wordsHeight: 0.165, side: 0.07, title: 0.066, description: 0.036, titleLines: 2, descriptionLines: 3,
  deviceTop: 0.235, deviceBottom: 0.03, deviceWidth: 0.86, bezel: 0.021, radius: 0.13,
};
// The Mac's canvas is landscape: one line of title over the window, which is drawn as it is, its own corners and all,
// with a shadow in place of a device's bezel.
const MAC = {
  wordsTop: 0.045, wordsHeight: 0.17, side: 0.12, title: 0.034, description: 0.019, titleLines: 2, descriptionLines: 2,
  deviceTop: 0.245, deviceBottom: 0.05, deviceWidth: 0.86, bezel: 0, radius: 0, window: true,
};
const TABLET = {
  wordsTop: 0.045, wordsHeight: 0.15, side: 0.1, title: 0.05, description: 0.028, titleLines: 2, descriptionLines: 2,
  deviceTop: 0.215, deviceBottom: 0.035, deviceWidth: 0.86, bezel: 0.017, radius: 0.055,
};

/**
 * Every device the art is drawn for: its canvas, the capture slot it draws, how wide that capture is in points (dp on
 * Android), which sizes the status bar drawn over it, and the status bar's kind. The iPad 11" draws the 13" capture on
 * its own canvas, as the App Store asks for one image per display size. The Mac's window, 1440 points wide, has no
 * status bar: its title bar is the window's own.
 */
export const DEVICES = {
  iphone_6_5: { store: "apple", width: 1284, height: 2778, slot: "iphone65", points: 428, status: "iphone", ...PHONE },
  iphone_6_7: { store: "apple", width: 1290, height: 2796, slot: "iphone67", points: 430, status: "iphone", ...PHONE },
  ipad_13: { store: "apple", width: 2048, height: 2732, slot: "ipad13", points: 1024, status: "ipad", ...TABLET },
  ipad_11: { store: "apple", width: 1668, height: 2388, slot: "ipad13", points: 1024, status: "ipad", ...TABLET },
  mac: { store: "mac", width: 2880, height: 1800, slot: "mac", points: 1440, status: "none", ...MAC },
  play_phone: { store: "play", width: 1242, height: 2484, slot: "playphone", points: 412, status: "android", ...PHONE },
  play_tablet_7: { store: "play", width: 1200, height: 1920, slot: "playtablet7", points: 600, status: "android", ...TABLET },
  play_tablet_10: { store: "play", width: 1600, height: 2560, slot: "playtablet10", points: 800, status: "android", ...TABLET },
};

export const APP_STORE_DEVICES = Object.keys(DEVICES).filter((device) => DEVICES[device].store === "apple");
export const PLAY_DEVICES = Object.keys(DEVICES).filter((device) => DEVICES[device].store === "play");
export const MAC_DEVICES = Object.keys(DEVICES).filter((device) => DEVICES[device].store === "mac");

/** The images a device's shelf shows, in order. */
export function storyOf(device) {
  const { store } = DEVICES[device];
  if (store === "play") return STORY.filter((entry) => !entry.appStoreOnly);
  if (store === "mac") return STORY.filter((entry) => !entry.tapped);
  return STORY;
}

/**
 * Where STORY and screens.tsv, which lists the screens the Apple apps are captured for, disagree: a file name STORY
 * hasn't, another module, theme or tap for it, or an App Store image nothing captures. Each would draw a screen from
 * the wrong capture, in the wrong colors, or not at all, or leave the Mac's shelf without a capture of it.
 */
export function disagreementsWith(screens) {
  const captured = new Set(screens.map((screen) => screen.fileName));
  return [
    ...screens.flatMap(({ fileName, module, theme, tab }) => {
      const entry = STORY.find((candidate) => candidate.file === fileName);
      if (!entry) return [`screens.tsv captures ${fileName}, which STORY hasn't`];
      const tapped = tab !== "-";
      return [
        ...(entry.module === module ? [] : [`screens.tsv files ${fileName} under ${module}, STORY under ${entry.module}`]),
        ...(entry.theme === theme ? [] : [`screens.tsv captures ${fileName} ${theme}, STORY draws it ${entry.theme}`]),
        ...(Boolean(entry.tapped) === tapped
          ? []
          : [`screens.tsv ${tapped ? "taps" : "doesn't tap"} a tab for ${fileName}, STORY says it ${entry.tapped ? "does" : "doesn't"}`]),
      ];
    }),
    ...STORY.filter((entry) => !captured.has(entry.file)).map((entry) => `screens.tsv doesn't capture ${entry.file}`),
  ];
}

/**
 * The capture a device draws for a screen, or null when there is none: Google Play's from Robolectric, filed by slot,
 * the App Store's from the iOS or the Mac app, filed by module and slot.
 */
export function captureOf(device, entry, tag, roots = { SWIFTUI_CAPTURES, PLAY_CAPTURES }) {
  const { store, slot } = DEVICES[device];
  const candidate = store === "play"
    ? { source: "Robolectric", file: join(roots.PLAY_CAPTURES, slot, tag, `${entry.file}.png`) }
    : { source: "SwiftUI", file: join(roots.SWIFTUI_CAPTURES, entry.module, slot, tag, `${entry.file}.png`) };
  return existsSync(candidate.file) ? candidate : null;
}

/**
 * Whether a device has captures to draw from: its slot's folder, which capture-ios.sh, capture-mac.sh and Robolectric
 * each write whole. The Apple apps' are filed under the screens' modules.
 */
export function hasCaptures(device, roots = { SWIFTUI_CAPTURES, PLAY_CAPTURES }) {
  const { store, slot } = DEVICES[device];
  if (store === "play") return existsSync(join(roots.PLAY_CAPTURES, slot));
  const modules = [...new Set(STORY.map((entry) => entry.module))];
  return modules.some((module) => existsSync(join(roots.SWIFTUI_CAPTURES, module, slot)));
}

/**
 * The devices a run draws: those of ART_DEVICES, or of one store with ART_STORE=app-store, mac or play, or else every
 * device with captures to draw from.
 */
export function devicesOf(environment, isCaptured = () => true) {
  const stores = { "app-store": APP_STORE_DEVICES, mac: MAC_DEVICES, play: PLAY_DEVICES };
  if (environment.ART_STORE && !stores[environment.ART_STORE]) {
    throw new Error(`ART_STORE is app-store, mac or play, not ${environment.ART_STORE}`);
  }
  const all = stores[environment.ART_STORE] ?? Object.keys(DEVICES);
  if (environment.ART_DEVICES) return narrowed(all, environment.ART_DEVICES, "ART_DEVICES");
  return environment.ART_STORE ? all : all.filter((device) => isCaptured(device));
}

/**
 * Where the device and its screen sit on the canvas, in pixels, for a capture of `captureWidth` by `captureHeight`:
 * as tall as the room under the words allows, narrower when that would make it wider than the device may be.
 */
export function layoutOf(spec, captureWidth, captureHeight) {
  const bezel = Math.round(spec.bezel * spec.width);
  const room = spec.height * (1 - spec.deviceTop - spec.deviceBottom);
  let screenHeight = room - 2 * bezel;
  let screenWidth = (screenHeight * captureWidth) / captureHeight;
  const widest = spec.deviceWidth * spec.width - 2 * bezel;
  if (screenWidth > widest) {
    screenWidth = widest;
    screenHeight = (screenWidth * captureHeight) / captureWidth;
  }
  const deviceWidth = Math.round(screenWidth + 2 * bezel);
  const deviceHeight = Math.round(screenHeight + 2 * bezel);
  const radius = Math.round(spec.radius * deviceWidth);
  return {
    left: Math.round((spec.width - deviceWidth) / 2),
    top: Math.round(spec.deviceTop * spec.height),
    deviceWidth,
    deviceHeight,
    bezel,
    radius,
    screenRadius: Math.max(0, radius - bezel),
    // One point (or dp) of the capture, in canvas pixels.
    point: screenWidth / spec.points,
  };
}

export const escapeHtml = (text) =>
  text.replace(/[&<>"]/g, (character) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;" })[character]);

const SIGNAL = `<svg viewBox="0 0 18 12"><rect x="0" y="8" width="3" height="4" rx="1"/><rect x="5" y="5.5" width="3" height="6.5" rx="1"/><rect x="10" y="3" width="3" height="9" rx="1"/><rect x="15" y="0" width="3" height="12" rx="1"/></svg>`;
const WIFI = `<svg viewBox="0 0 16 12"><path d="M8 2.6c2.4 0 4.6.9 6.3 2.5l1.3-1.4A11 11 0 0 0 8 .6 11 11 0 0 0 .4 3.7l1.3 1.4A9 9 0 0 1 8 2.6Zm0 3.8c1.4 0 2.6.5 3.6 1.4l1.4-1.4A7 7 0 0 0 8 4.4a7 7 0 0 0-5 2l1.4 1.4c1-.9 2.2-1.4 3.6-1.4Zm0 3.7a2 2 0 0 0-1.3.5L8 12l1.3-1.4a2 2 0 0 0-1.3-.5Z"/></svg>`;
const BATTERY = `<svg viewBox="0 0 27 13"><rect x=".5" y=".5" width="23" height="12" rx="3.5" fill="none" stroke="currentColor" opacity=".4"/><rect x="2" y="2" width="20" height="9" rx="2"/><path d="M25 4.5v4c.8-.3 1.3-1.1 1.3-2s-.5-1.7-1.3-2Z" opacity=".4"/></svg>`;
const ANDROID_WIFI = `<svg viewBox="0 0 24 24"><path d="M12 21 0 7.5C3.2 4.7 7.4 3 12 3s8.8 1.7 12 4.5Z"/></svg>`;
const ANDROID_SIGNAL = `<svg viewBox="0 0 24 24"><path d="M2 22 22 2v20Z"/></svg>`;
const ANDROID_BATTERY = `<svg viewBox="0 0 24 24"><path d="M16 4h-2V2h-4v2H8a1 1 0 0 0-1 1v16a1 1 0 0 0 1 1h8a1 1 0 0 0 1-1V5a1 1 0 0 0-1-1Z"/></svg>`;

/**
 * The status bar drawn over the strip the capture leaves empty on top: Apple's 9:41 on an iPhone (with its Dynamic
 * Island) and an iPad, Android's 12:00 on Google Play's devices, light on a dark screen and dark on a light one.
 */
export function statusBarOf(spec, layout, theme) {
  if (spec.status === "none") return "";
  const color = theme === "light" ? "#000" : "#fff";
  const p = (points) => `${(points * layout.point).toFixed(1)}px`;
  if (spec.status === "iphone") {
    return `<div class="status" style="height:${p(54)};color:${color};font:600 ${p(17)}/1 var(--ios)"><span style="position:absolute;left:0;width:${p(150)};top:${p(17)};text-align:center">9:41</span><div class="island" style="left:50%;top:${p(11)};width:${p(125)};height:${p(37)};margin-left:${p(-62.5)}"></div><span class="icons" style="right:${p(30)};top:${p(19)};gap:${p(6)};height:${p(12)}"><i style="width:${p(18)}">${SIGNAL}</i><i style="width:${p(16)}">${WIFI}</i><i style="width:${p(27)}">${BATTERY}</i></span></div>`;
  }
  if (spec.status === "ipad") {
    return `<div class="status" style="height:${p(24)};color:${color};font:600 ${p(14)}/1 var(--ios)"><span style="position:absolute;left:${p(22)};top:${p(5)}">9:41</span><span class="icons" style="right:${p(22)};top:${p(6)};gap:${p(6)};height:${p(11)}"><i style="width:${p(16)}">${WIFI}</i><i style="width:${p(25)}">${BATTERY}</i></span></div>`;
  }
  return `<div class="status" style="height:${p(32)};color:${color};font:500 ${p(14)}/1 var(--android)"><span style="position:absolute;left:${p(22)};top:${p(9)}">12:00</span><span class="icons" style="right:${p(18)};top:${p(9)};gap:${p(4)};height:${p(14)}"><i style="width:${p(14)}">${ANDROID_WIFI}</i><i style="width:${p(14)}">${ANDROID_SIGNAL}</i><i style="width:${p(14)}">${ANDROID_BATTERY}</i></span></div>`;
}

const CSS = `
:root{--ios:-apple-system,BlinkMacSystemFont,"SF Pro Text","Helvetica Neue",Inter,Roboto,Arial,sans-serif;--android:Roboto,"Google Sans",Inter,"Helvetica Neue",Arial,sans-serif}
*{box-sizing:border-box;margin:0}html,body{overflow:hidden;background:${BACKGROUND}}
body{position:relative;color:#fff;font-family:-apple-system,BlinkMacSystemFont,"SF Pro Display","Helvetica Neue",Inter,Roboto,"Noto Sans",Arial,sans-serif;-webkit-font-smoothing:antialiased}
.words{position:absolute;display:flex;flex-direction:column;align-items:center;justify-content:center;text-align:center}
h1{font-weight:800;letter-spacing:-.02em;line-height:1.12;text-wrap:balance}
p{margin-top:.55em;color:#C5CCEB;font-weight:500;line-height:1.3;text-wrap:balance}
.device{position:absolute;background:linear-gradient(145deg,#4b5468,#151a27 35%,#0b0e16 70%,#3d4659);box-shadow:0 70px 140px rgba(0,0,0,.45),0 18px 44px rgba(0,0,0,.35),inset 0 0 0 2px rgba(255,255,255,.12)}
.screen{position:relative;width:100%;height:100%;overflow:hidden;background:#000}
.screen>img{display:block;width:100%;height:100%}
.window{background:none;box-shadow:none}.window .screen{overflow:visible;background:none}.window .screen>img{filter:drop-shadow(0 40px 70px rgba(0,0,0,.5)) drop-shadow(0 10px 24px rgba(0,0,0,.35))}
.status{position:absolute;left:0;right:0;top:0}
.island{position:absolute;border-radius:999px;background:#000}
.icons{position:absolute;display:flex;align-items:center}.icons i{display:block;height:100%}.icons svg{display:block;width:100%;height:100%;fill:currentColor}`;

/** The page of one image. */
export function pageOf({ spec, layout, capture, words, theme, tag }) {
  const W = spec.width;
  const box = `left:${Math.round(spec.side * W)}px;right:${Math.round(spec.side * W)}px;top:${Math.round(spec.wordsTop * spec.height)}px;height:${Math.round(spec.wordsHeight * spec.height)}px`;
  return `<!doctype html><html lang="${tag}"><head><meta charset="utf-8"><style>${CSS}html,body{width:${W}px;height:${spec.height}px}</style></head><body>
<div class="words" style="${box}" data-title-lines="${spec.titleLines}" data-description-lines="${spec.descriptionLines}"><h1 style="font-size:${Math.round(spec.title * W)}px">${escapeHtml(words.title)}</h1><p style="font-size:${Math.round(spec.description * W)}px">${escapeHtml(words.description)}</p></div>
<div class="device${spec.window ? " window" : ""}" style="left:${layout.left}px;top:${layout.top}px;width:${layout.deviceWidth}px;height:${layout.deviceHeight}px;padding:${layout.bezel}px;border-radius:${layout.radius}px"><div class="screen" style="border-radius:${layout.screenRadius}px"><img src="${pathToFileURL(capture).href}" alt="">${statusBarOf(spec, layout, theme)}</div></div>
</body></html>`;
}

// Shrinks the words until the title and the line fit their box and their number of lines, then says what still
// doesn't fit.
const FIT = `(() => {
  const box = document.querySelector('.words');
  const [title, line] = [box.querySelector('h1'), box.querySelector('p')];
  const linesOf = (element) => Math.round(element.getBoundingClientRect().height / parseFloat(getComputedStyle(element).lineHeight));
  const fits = () => box.scrollHeight <= box.clientHeight && linesOf(title) <= Number(box.dataset.titleLines) && linesOf(line) <= Number(box.dataset.descriptionLines);
  let scale = 1;
  const [titleSize, lineSize] = [parseFloat(getComputedStyle(title).fontSize), parseFloat(getComputedStyle(line).fontSize)];
  while (!fits() && scale > 0.6) {
    scale -= 0.02;
    title.style.fontSize = titleSize * scale + 'px';
    line.style.fontSize = lineSize * scale + 'px';
  }
  return fits() ? null : title.textContent;
})()`;

async function main() {
  const copy = parseCopy(readFileSync(join(HERE, "copy.tsv"), "utf8"));
  const tags = narrowed(readLocales().map((locale) => locale.tag), process.env.ART_LOCALES, "ART_LOCALES");
  const devices = devicesOf(process.env, hasCaptures);
  const screens = readTable(join(TABLES, "screens.tsv"));
  const disagreements = disagreementsWith(screens);
  if (disagreements.length) throw new Error(`STORY and screens.tsv disagree:\n  ${disagreements.join("\n  ")}`);
  // Everything is checked before anything is drawn: a missing word or capture would stop the run halfway.
  const plan = [];
  const missing = [];
  for (const device of devices) {
    for (const tag of tags) {
      for (const entry of storyOf(device)) {
        const words = copy.get(tag)?.get(entry.screen);
        if (!words) missing.push(`copy.tsv has no ${tag} ${entry.screen}`);
        const capture = captureOf(device, entry, tag);
        if (!capture) missing.push(`no capture of ${entry.file} for ${device} (${DEVICES[device].slot}) in ${tag}`);
        plan.push({ device, tag, entry, words, capture });
      }
    }
  }
  if (missing.length) {
    throw new Error(`Nothing drawn:\n  ${missing.join("\n  ")}\nCapture first: docs/store-listing-screenshots.md`);
  }
  await rm(PAGES, { recursive: true, force: true });
  await mkdir(PAGES, { recursive: true });
  for (const device of devices) {
    for (const tag of tags) await rm(join(OUTPUT, device, tag), { recursive: true, force: true });
  }
  const chrome = await launchChrome();
  try {
    for (const { device, tag, entry, words, capture } of plan) {
      const spec = DEVICES[device];
      const { width, height } = describePng(await readFile(capture.file));
      const layout = layoutOf(spec, width, height);
      const page = join(PAGES, `${device}-${tag}-${entry.file}.html`);
      await writeFile(page, pageOf({ spec, layout, capture: capture.file, words, theme: entry.theme, tag }));
      await chrome.setViewport(spec.width, spec.height, 1);
      const url = pathToFileURL(page).href;
      await chrome.open(url);
      // Why: Page.navigate answers before the new document replaces the last one, which is just as complete.
      await chrome.waitFor(`location.href === ${JSON.stringify(url)} && document.readyState === 'complete' && document.fonts.status === 'loaded' && [...document.images].every((image) => image.complete && image.naturalWidth > 0)`);
      const overflowing = await chrome.evaluate(FIT);
      const folder = join(OUTPUT, device, tag);
      await mkdir(folder, { recursive: true });
      const file = join(folder, `${entry.file}.png`);
      if (overflowing) console.warn(`${file}: the words are still too long for their place: ${overflowing}`);
      const flat = withoutAlpha(await chrome.screenshot());
      const size = describePng(flat);
      if (size.width !== spec.width || size.height !== spec.height) {
        throw new Error(`${file} came out ${size.width}x${size.height}, not ${spec.width}x${spec.height}`);
      }
      await writeFile(file, flat);
      console.log(`Drew ${device} ${tag} ${entry.file} from the ${capture.source} capture`);
    }
  } finally {
    await chrome.close();
  }
}

if (import.meta.url === pathToFileURL(process.argv[1]).href) await main();
