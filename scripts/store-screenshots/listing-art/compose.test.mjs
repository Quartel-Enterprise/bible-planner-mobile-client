// The tests of compose.mjs: node --test scripts/store-screenshots/listing-art/compose.test.mjs
import assert from "node:assert/strict";
import { mkdirSync, mkdtempSync, readFileSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { test } from "node:test";
import { parseCopy, readLocales, readTable, TABLES } from "../tables.mjs";
import { APP_STORE_DEVICES, captureOf, DEVICES, devicesOf, disagreementsWith, layoutOf, pageOf, PLAY_DEVICES, STORY, storyOf } from "./compose.mjs";

test("copy.tsv has a title and a line for every screen in every language of locales.tsv", () => {
  const copy = parseCopy(readFileSync(join(import.meta.dirname, "copy.tsv"), "utf8"));
  for (const { tag } of readLocales()) {
    for (const { screen } of STORY) {
      const words = copy.get(tag)?.get(screen);
      assert.ok(words?.title && words?.description, `copy.tsv has no ${tag} ${screen}`);
    }
  }
  const tags = readLocales().map((locale) => locale.tag);
  assert.deepEqual([...copy.keys()].filter((tag) => !tags.includes(tag)), [], "copy.tsv has a language locales.tsv hasn't");
});

test("a shelf holds what its store takes, in file-name order", () => {
  for (const device of Object.keys(DEVICES)) {
    const files = storyOf(device).map((entry) => entry.file);
    assert.equal(files.length, DEVICES[device].store === "play" ? 8 : 9, device);
    assert.deepEqual(files, [...files].sort(), device);
  }
  assert.ok(!storyOf("play_phone").some((entry) => entry.screen === "study_context"));
});

test("an App Store screen comes from Compose, and from SwiftUI alone when the run asks for the SwiftUI captures", () => {
  const root = mkdtempSync(join(tmpdir(), "listing-art-"));
  const roots = { SWIFTUI_CAPTURES: join(root, "swiftui"), COMPOSE_CAPTURES: join(root, "compose"), PLAY_CAPTURES: join(root, "play") };
  const swiftUiFiles = new Set([STORY[0].file]);
  const plan = STORY[0];
  const write = (folder) => {
    mkdirSync(folder, { recursive: true });
    writeFileSync(join(folder, `${plan.file}.png`), "");
  };

  assert.equal(captureOf("iphone_6_7", plan, "en-US", { roots }), null);
  write(join(roots.COMPOSE_CAPTURES, "reading_plan/iphone67/en-US"));
  assert.equal(captureOf("iphone_6_7", plan, "en-US", { roots }).source, "Compose");
  // Asked for, a SwiftUI capture that isn't there is missing, not made up for by the Compose one.
  assert.equal(captureOf("iphone_6_7", plan, "en-US", { roots, swiftUiFiles }), null);
  write(join(roots.SWIFTUI_CAPTURES, "reading_plan/iphone67/en-US"));
  assert.equal(captureOf("iphone_6_7", plan, "en-US", { roots, swiftUiFiles }).source, "SwiftUI");
  assert.equal(captureOf("iphone_6_7", plan, "en-US", { roots }).source, "Compose");
  // The iPad 11" draws the 13" capture.
  write(join(roots.COMPOSE_CAPTURES, "reading_plan/ipad13/en-US"));
  assert.equal(captureOf("ipad_11", plan, "en-US", { roots }).file, join(roots.COMPOSE_CAPTURES, "reading_plan/ipad13/en-US", `${plan.file}.png`));
  write(join(roots.PLAY_CAPTURES, "playphone/en-US"));
  assert.equal(captureOf("play_phone", plan, "en-US", { roots, swiftUiFiles }).source, "Robolectric");
});

test("screens.tsv agrees with STORY on every SwiftUI screen's module and theme", () => {
  assert.deepEqual(disagreementsWith(readTable(join(TABLES, "screens.tsv"))), []);
  assert.deepEqual(disagreementsWith([
    { fileName: "01_reading_plan", module: "plan", theme: "dark" },
    { fileName: "06_reading_plan_light", module: "reading_plan", theme: "dark" },
    { fileName: "10_new", module: "x", theme: "dark" },
  ]), [
    "screens.tsv files 01_reading_plan under plan, STORY under reading_plan",
    "screens.tsv captures 06_reading_plan_light dark, STORY draws it light",
    "screens.tsv captures 10_new, which STORY hasn't",
  ]);
});

test("a run draws one store's devices, some devices, or every device with captures", () => {
  assert.deepEqual(devicesOf({ ART_STORE: "app-store" }), APP_STORE_DEVICES);
  assert.deepEqual(devicesOf({ ART_STORE: "play" }, () => false), PLAY_DEVICES);
  assert.deepEqual(devicesOf({ ART_STORE: "app-store", ART_DEVICES: "ipad_11" }), ["ipad_11"]);
  assert.throws(() => devicesOf({ ART_STORE: "app-store", ART_DEVICES: "play_phone" }), /ART_DEVICES names play_phone/);
  assert.throws(() => devicesOf({ ART_STORE: "web" }), /ART_STORE is app-store or play/);
  assert.deepEqual(devicesOf({}, () => false), APP_STORE_DEVICES);
  assert.deepEqual(devicesOf({}, () => true), Object.keys(DEVICES));
});

test("the device keeps the capture's proportions and stays on the canvas, under the words", () => {
  const captures = { iphone65: [1284, 2778], iphone67: [1290, 2796], ipad13: [2048, 2732], playphone: [1236, 2676], playtablet7: [1200, 1920], playtablet10: [1600, 2560] };
  for (const [device, spec] of Object.entries(DEVICES)) {
    const [width, height] = captures[spec.slot];
    const layout = layoutOf(spec, width, height);
    const screenRatio = (layout.deviceHeight - 2 * layout.bezel) / (layout.deviceWidth - 2 * layout.bezel);
    assert.ok(Math.abs(screenRatio - height / width) < 0.01, `${device} stretches its capture`);
    assert.ok(layout.left >= 0 && layout.left + layout.deviceWidth <= spec.width, `${device} is wider than its canvas`);
    assert.ok(layout.top + layout.deviceHeight <= spec.height, `${device} runs off the bottom`);
    assert.ok(layout.top >= (spec.wordsTop + spec.wordsHeight) * spec.height, `${device} covers its words`);
  }
});

test("a page escapes its words and draws the status bar dark on a light screen", () => {
  const spec = DEVICES.iphone_6_7;
  const layout = layoutOf(spec, 1290, 2796);
  const page = pageOf({ spec, layout, capture: "/c.png", words: { title: "A <b>", description: "\"q\" & r" }, theme: "light", tag: "en-US" });

  assert.match(page, /A &lt;b&gt;/);
  assert.match(page, /&quot;q&quot; &amp; r/);
  assert.match(page, /color:#000/);
  assert.match(page, />9:41</);
});
