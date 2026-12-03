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
import { join } from "node:path";
import { pathToFileURL } from "node:url";
import { narrowed, readLocales, ROOT } from "../tables.mjs";
import { APP_STORE_DEVICES, OUTPUT } from "./compose.mjs";
import { planStaging, stage } from "./staging.mjs";

export const STAGED = join(ROOT, "fastlane/screenshots");

export function planAppStoreStaging({ locales, art = OUTPUT, staged = STAGED, devices = APP_STORE_DEVICES }) {
  return planStaging({
    locales,
    devices,
    art,
    storeLocalesOf: (locale) => locale.appStoreLocales,
    targetOf: (storeLocale, device, name) => join(staged, storeLocale, `${name.replace(/\.png$/, "")}_${device}.png`),
    folderOf: (storeLocale) => join(staged, storeLocale),
  });
}

if (import.meta.url === pathToFileURL(process.argv[1]).href) {
  const all = readLocales();
  const tags = narrowed(all.map((locale) => locale.tag), process.env.ART_LOCALES, "ART_LOCALES");
  const staged = stage(planAppStoreStaging({ locales: all.filter((locale) => tags.includes(locale.tag)) }));
  console.log(`Staged ${staged} images into ${STAGED}`);
}
