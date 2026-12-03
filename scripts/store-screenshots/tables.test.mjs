// The tests of tables.mjs: node --test scripts/store-screenshots/tables.test.mjs
import assert from "node:assert/strict";
import { test } from "node:test";
import { narrowed, parseCopy, parseLocales, parseTable, readLocales } from "./tables.mjs";

test("reads rows by the last commented header and skips comments and blank lines", () => {
  const rows = parseTable("# about the table\n# a\tb\nx\ty\n\n# a note\n1\t2\n");

  assert.deepEqual(rows, [{ a: "x", b: "y" }, { a: "1", b: "2" }]);
});

test("refuses a row typed with spaces for a tab", () => {
  assert.throws(() => parseTable("# a\tb\nx y\n", "t.tsv"), /t\.tsv: "x y" has 1 fields, not 2/);
});

test("splits each store's locales", () => {
  const [spanish] = parseLocales("# tag\tappleLanguage\tappleLocale\tplayLocales\tappStoreLocales\nes\tes\tes_419\tes-419,es-ES\tes-MX, es-ES\n");

  assert.deepEqual(spanish.playLocales, ["es-419", "es-ES"]);
  assert.deepEqual(spanish.appStoreLocales, ["es-MX", "es-ES"]);
});

test("refuses a screen written twice for one language", () => {
  assert.throws(() => parseCopy("# tag\tscreen\ttitle\tdescription\nen-US\tplan\tA\tB\nen-US\tplan\tC\tD\n"), /en-US plan twice/);
});

test("narrows to the names asked for, in the list's order, and refuses an unknown one", () => {
  assert.deepEqual(narrowed(["a", "b", "c"], "c,a", "ART_X"), ["a", "c"]);
  assert.deepEqual(narrowed(["a", "b"], "", "ART_X"), ["a", "b"]);
  assert.deepEqual(narrowed(["a", "b"], undefined, "ART_X"), ["a", "b"]);
  assert.throws(() => narrowed(["a"], "z", "ART_X"), /ART_X names z/);
});

test("locales.tsv gives every language a Play and an App Store locale", () => {
  for (const locale of readLocales()) {
    assert.ok(locale.playLocales.length, `${locale.tag} has no Play locale`);
    assert.ok(locale.appStoreLocales.length, `${locale.tag} has no App Store locale`);
  }
});
