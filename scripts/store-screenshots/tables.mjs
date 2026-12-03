// The tab-separated tables of scripts/store-screenshots (locales.tsv, screens.tsv, listing-art/copy.tsv), as the Node
// scripts read them. capture-ios.sh and the iOS UI test read the same files on their own.
import { readFileSync } from "node:fs";
import { join, resolve } from "node:path";

export const ROOT = resolve(import.meta.dirname, "../..");
export const TABLES = join(ROOT, "scripts/store-screenshots");

/**
 * A table's rows as objects named by its header, the last `#` comment line that holds a tab. Refuses a row with
 * another number of fields than the header, which is how spaces typed for a tab show.
 */
export function parseTable(text, name = "table") {
  const lines = text.split("\n").map((line) => line.replace(/\r$/, ""));
  const header = lines.filter((line) => line.startsWith("#") && line.includes("\t")).at(-1);
  if (!header) throw new Error(`${name} has no "# column<TAB>column" header`);
  const columns = header.replace(/^#\s*/, "").split("\t");
  return lines
    .filter((line) => line.trim() && !line.startsWith("#"))
    .map((line) => {
      const fields = line.split("\t");
      if (fields.length !== columns.length) {
        throw new Error(`${name}: "${line}" has ${fields.length} fields, not ${columns.length}`);
      }
      return Object.fromEntries(columns.map((column, index) => [column, fields[index]]));
    });
}

export function readTable(path) {
  return parseTable(readFileSync(path, "utf8"), path);
}

/** The listing languages of locales.tsv, with each store's locales as lists. */
export function parseLocales(text) {
  const list = (value) => value.split(",").map((locale) => locale.trim()).filter(Boolean);
  return parseTable(text, "locales.tsv").map((row) => ({
    tag: row.tag,
    appleLanguage: row.appleLanguage,
    appleLocale: row.appleLocale,
    playLocales: list(row.playLocales),
    appStoreLocales: list(row.appStoreLocales),
  }));
}

export function readLocales(tables = TABLES) {
  return parseLocales(readFileSync(join(tables, "locales.tsv"), "utf8"));
}

/** copy.tsv as tag -> screen -> { title, description }. Refuses a screen written twice for a language. */
export function parseCopy(text) {
  const copy = new Map();
  for (const { tag, screen, title, description } of parseTable(text, "copy.tsv")) {
    if (!copy.has(tag)) copy.set(tag, new Map());
    if (copy.get(tag).has(screen)) throw new Error(`copy.tsv has ${tag} ${screen} twice`);
    copy.get(tag).set(screen, { title, description });
  }
  return copy;
}

/**
 * The names a comma-separated variable (ART_LOCALES, ART_DEVICES) picks out of `all`, in `all`'s order: every one when
 * it is unset or empty. Refuses a name `all` hasn't, which would otherwise draw nothing and pass.
 */
export function narrowed(all, value, variable) {
  const wanted = (value ?? "").split(",").map((name) => name.trim()).filter(Boolean);
  const unknown = wanted.filter((name) => !all.includes(name));
  if (unknown.length) throw new Error(`${variable} names ${unknown.join(", ")}, which is none of ${all.join(", ")}`);
  return wanted.length ? all.filter((name) => wanted.includes(name)) : [...all];
}
