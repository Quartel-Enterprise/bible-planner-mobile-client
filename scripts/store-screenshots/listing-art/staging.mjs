// What stage-app-store.mjs and stage-play.mjs share: checking that the art of every device and language is whole, and
// replacing the staged folders with it.
import { copyFileSync, mkdirSync, readdirSync, rmSync } from "node:fs";
import { join } from "node:path";
import { storyOf } from "./compose.mjs";

/**
 * The copies that stage the art of `devices` in `locales`, each language under every store locale `storeLocalesOf`
 * gives it, at the path `targetOf(storeLocale, device, fileName)`; `folders` are the staged folders the copies replace.
 * Refuses, naming each, a device and language whose art lacks an image of its shelf or has one no shelf shows.
 */
export function planStaging({ locales, devices, art, storeLocalesOf, targetOf, folderOf }) {
  const copies = [];
  const problems = [];
  for (const locale of locales) {
    const storeLocales = storeLocalesOf(locale);
    if (!storeLocales.length) problems.push(`locales.tsv gives ${locale.tag} no store locale`);
    for (const device of devices) {
      const expected = storyOf(device).map((entry) => `${entry.file}.png`);
      const folder = join(art, device, locale.tag);
      let found = [];
      try {
        found = readdirSync(folder).filter((name) => name.endsWith(".png"));
      } catch {
        // No folder: every image is missing
      }
      const missing = expected.filter((name) => !found.includes(name));
      const extra = found.filter((name) => !expected.includes(name));
      if (missing.length) problems.push(`${device} ${locale.tag} lacks ${missing.join(", ")}: run compose.mjs`);
      if (extra.length) problems.push(`${device} ${locale.tag} has ${extra.join(", ")}, which no shelf shows`);
      for (const name of expected) {
        for (const storeLocale of storeLocales) copies.push({ from: join(folder, name), to: targetOf(storeLocale, device, name) });
      }
    }
  }
  if (problems.length) throw new Error(`Nothing staged:\n  ${problems.join("\n  ")}`);
  return { copies, folders: [...new Set(locales.flatMap(storeLocalesOf))].map(folderOf) };
}

/** Replaces the staged folders with the copies, and says how many images it staged. */
export function stage({ copies, folders }) {
  for (const folder of folders) rmSync(folder, { recursive: true, force: true });
  for (const { from, to } of copies) {
    mkdirSync(join(to, ".."), { recursive: true });
    copyFileSync(from, to);
  }
  return copies.length;
}
