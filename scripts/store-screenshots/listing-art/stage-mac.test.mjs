// The tests of stage-mac.mjs: node --test scripts/store-screenshots/listing-art/stage-mac.test.mjs
import assert from "node:assert/strict";
import { mkdirSync, mkdtempSync, readdirSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { test } from "node:test";
import { storyOf } from "./compose.mjs";
import { planMacStaging } from "./stage-mac.mjs";
import { stage } from "./staging.mjs";

const SPANISH = { tag: "es", appStoreLocales: ["es-MX", "es-ES"] };

function drawnArt(tag, { leaveOut } = {}) {
  const art = mkdtempSync(join(tmpdir(), "art-"));
  mkdirSync(join(art, "mac", tag), { recursive: true });
  for (const entry of storyOf("mac")) {
    if (entry.file !== leaveOut) writeFileSync(join(art, "mac", tag, `${entry.file}.png`), "mac");
  }
  // The iOS devices' art beside it is not the Mac's to stage.
  mkdirSync(join(art, "iphone_6_7", tag), { recursive: true });
  writeFileSync(join(art, "iphone_6_7", tag, "05_books.png"), "");
  return art;
}

test("stages the Mac's images under each App Store locale of the language", () => {
  const staged = mkdtempSync(join(tmpdir(), "staged-"));

  const count = stage(planMacStaging({ locales: [SPANISH], art: drawnArt("es"), staged }));

  assert.equal(count, 2 * 6);
  for (const locale of SPANISH.appStoreLocales) {
    const files = readdirSync(join(staged, locale));
    assert.equal(files.length, 6);
    assert.ok(files.includes("01_reading_plan_mac.png"));
    assert.ok(!files.some((file) => file.startsWith("05_books")));
  }
});

test("stages nothing while the Mac lacks an image", () => {
  const staged = mkdtempSync(join(tmpdir(), "staged-"));

  assert.throws(() => planMacStaging({ locales: [SPANISH], art: drawnArt("es", { leaveOut: "09_chat" }), staged }), /mac es lacks 09_chat\.png/);
  assert.deepEqual(readdirSync(staged), []);
});
