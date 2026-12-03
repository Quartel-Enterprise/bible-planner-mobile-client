// Stages the Mac App Store's listing art (store_listings/listing-art/mac/<tag>/, compose.mjs draws it) where deliver
// uploads the Mac app's from: fastlane/screenshots_mac/<App Store locale>/<file>_mac.png, flat per locale, apart from
// the iOS app's, since the Mac app is an App Store Connect app of its own. Each language goes to every App Store
// locale of its row of locales.tsv.
//
//   node scripts/store-screenshots/listing-art/stage-mac.mjs
//   ART_LOCALES=en-US node scripts/store-screenshots/listing-art/stage-mac.mjs
//
// Everything is checked before anything is replaced, and a locale's folder is replaced whole: deliver replaces every
// screenshot of a locale with what it is handed.
import { join } from "node:path";
import { pathToFileURL } from "node:url";
import { narrowed, readLocales, ROOT } from "../tables.mjs";
import { MAC_DEVICES, OUTPUT } from "./compose.mjs";
import { planStaging, stage } from "./staging.mjs";

export const STAGED = join(ROOT, "fastlane/screenshots_mac");

export function planMacStaging({ locales, art = OUTPUT, staged = STAGED }) {
  return planStaging({
    locales,
    devices: MAC_DEVICES,
    art,
    storeLocalesOf: (locale) => locale.appStoreLocales,
    targetOf: (storeLocale, device, name) => join(staged, storeLocale, `${name.replace(/\.png$/, "")}_${device}.png`),
    folderOf: (storeLocale) => join(staged, storeLocale),
  });
}

if (import.meta.url === pathToFileURL(process.argv[1]).href) {
  const all = readLocales();
  const tags = narrowed(all.map((locale) => locale.tag), process.env.ART_LOCALES, "ART_LOCALES");
  const staged = stage(planMacStaging({ locales: all.filter((locale) => tags.includes(locale.tag)) }));
  console.log(`Staged ${staged} images into ${STAGED}`);
}
