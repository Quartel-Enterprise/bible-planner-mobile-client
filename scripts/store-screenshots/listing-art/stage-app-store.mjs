// Stages the App Store's listing art (store_listings/listing-art/<device>/<tag>/, compose.mjs draws it) where deliver
// uploads from: fastlane/screenshots/<App Store locale>/<file>_<device>.png, flat per locale. deliver files an image on a
// shelf by its size, so the device in the name only keeps one screen's images apart. Each language goes to every App
// Store locale of its row of locales.tsv.
//
//   node scripts/store-screenshots/listing-art/stage-app-store.mjs
//   ART_LOCALES=en-US node scripts/store-screenshots/listing-art/stage-app-store.mjs
//
// Everything is checked before anything is replaced, and a locale's folder is replaced whole: deliver replaces every
// screenshot of a locale with what it is handed, so a device left out would empty its shelf.
import { copyFileSync, mkdirSync, readdirSync, rmSync } from "node:fs";
import { join } from "node:path";
import { pathToFileURL } from "node:url";
import { narrowed, readLocales, ROOT } from "../tables.mjs";
import { APP_STORE_DEVICES, OUTPUT, storyOf } from "./compose.mjs";

export const STAGED = join(ROOT, "fastlane/screenshots");

/** The copies to make, or an error naming every device and language whose art is not whole. */
export function planAppStoreStaging({ locales, art = OUTPUT, staged = STAGED }) {
  const copies = [];
  const problems = [];
  for (const { tag, appStoreLocales } of locales) {
    if (!appStoreLocales.length) problems.push(`locales.tsv gives ${tag} no App Store locale`);
    for (const device of APP_STORE_DEVICES) {
      const expected = storyOf(device).map((entry) => `${entry.file}.png`);
      const folder = join(art, device, tag);
      let found = [];
      try {
        found = readdirSync(folder).filter((name) => name.endsWith(".png"));
      } catch {
        // No folder: every image is missing
      }
      const missing = expected.filter((name) => !found.includes(name));
      const extra = found.filter((name) => !expected.includes(name));
      if (missing.length) problems.push(`${device} ${tag} lacks ${missing.join(", ")}: run compose.mjs`);
      if (extra.length) problems.push(`${device} ${tag} has ${extra.join(", ")}, which no shelf shows`);
      for (const name of expected) {
        for (const storeLocale of appStoreLocales) {
          copies.push({ from: join(folder, name), to: join(staged, storeLocale, `${name.replace(/\.png$/, "")}_${device}.png`) });
        }
      }
    }
  }
  if (problems.length) throw new Error(`Nothing staged:\n  ${problems.join("\n  ")}`);
  return { copies, folders: [...new Set(locales.flatMap((locale) => locale.appStoreLocales))].map((locale) => join(staged, locale)) };
}

export function stage({ copies, folders }) {
  for (const folder of folders) rmSync(folder, { recursive: true, force: true });
  for (const { from, to } of copies) {
    mkdirSync(join(to, ".."), { recursive: true });
    copyFileSync(from, to);
  }
  return copies.length;
}

if (import.meta.url === pathToFileURL(process.argv[1]).href) {
  const all = readLocales();
  const tags = narrowed(all.map((locale) => locale.tag), process.env.ART_LOCALES, "ART_LOCALES");
  const staged = stage(planAppStoreStaging({ locales: all.filter((locale) => tags.includes(locale.tag)) }));
  console.log(`Staged ${staged} images into ${STAGED}`);
}
