// Stages Google Play's listing art (store_listings/listing-art/play_*/<tag>/, compose.mjs draws it) where supply
// uploads from: fastlane/metadata/android/<Play locale>/images/<image type>/<file>.png, each image under the name
// compose.mjs gave it (Play sorts a shelf by file name). Each language goes to every Play locale of its row of
// locales.tsv.
//
//   node scripts/store-screenshots/listing-art/stage-play.mjs
//   ART_LOCALES=en-US node scripts/store-screenshots/listing-art/stage-play.mjs
//
// Everything is checked before anything is replaced, and a locale's images/ folder is replaced whole, so a screen that
// was renamed or dropped can't stay on the listing. The listing's words beside it are versioned and left alone.
import { join } from "node:path";
import { pathToFileURL } from "node:url";
import { narrowed, readLocales, ROOT } from "../tables.mjs";
import { OUTPUT, PLAY_DEVICES } from "./compose.mjs";
import { planStaging, stage } from "./staging.mjs";

export const METADATA = join(ROOT, "fastlane/metadata/android");
export const IMAGE_TYPES = { play_phone: "phoneScreenshots", play_tablet_7: "sevenInchScreenshots", play_tablet_10: "tenInchScreenshots" };

export function planPlayStaging({ locales, art = OUTPUT, metadata = METADATA }) {
  return planStaging({
    locales,
    devices: PLAY_DEVICES,
    art,
    storeLocalesOf: (locale) => locale.playLocales,
    targetOf: (playLocale, device, name) => join(metadata, playLocale, "images", IMAGE_TYPES[device], name),
    folderOf: (playLocale) => join(metadata, playLocale, "images"),
  });
}

if (import.meta.url === pathToFileURL(process.argv[1]).href) {
  const all = readLocales();
  const tags = narrowed(all.map((locale) => locale.tag), process.env.ART_LOCALES, "ART_LOCALES");
  const staged = stage(planPlayStaging({ locales: all.filter((locale) => tags.includes(locale.tag)) }));
  console.log(`Staged ${staged} images into ${METADATA}`);
}
