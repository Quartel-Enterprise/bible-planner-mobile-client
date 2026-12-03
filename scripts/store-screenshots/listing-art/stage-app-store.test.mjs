// The tests of stage-app-store.mjs: node --test scripts/store-screenshots/listing-art/stage-app-store.test.mjs
import assert from "node:assert/strict";
import { existsSync, mkdirSync, mkdtempSync, readdirSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { test } from "node:test";
import { APP_STORE_DEVICES, storyOf } from "./compose.mjs";
import { planAppStoreStaging } from "./stage-app-store.mjs";
import { stage } from "./staging.mjs";

const SPANISH = { tag: "es", appStoreLocales: ["es-MX", "es-ES"] };

function drawnArt(tag, { leaveOut } = {}) {
  const art = mkdtempSync(join(tmpdir(), "art-"));
  for (const device of APP_STORE_DEVICES) {
    mkdirSync(join(art, device, tag), { recursive: true });
    for (const entry of storyOf(device)) {
      if (`${device}/${entry.file}` !== leaveOut) writeFileSync(join(art, device, tag, `${entry.file}.png`), device);
    }
  }
  return art;
}

test("stages every device's images under each App Store locale of the language, named by screen and device", () => {
  const staged = mkdtempSync(join(tmpdir(), "staged-"));
  mkdirSync(join(staged, "es-MX"));
  writeFileSync(join(staged, "es-MX", "stale_iphone_6_5.png"), "");

  const count = stage(planAppStoreStaging({ locales: [SPANISH], art: drawnArt("es"), staged }));

  assert.equal(count, 2 * 4 * 9);
  for (const locale of SPANISH.appStoreLocales) {
    const files = readdirSync(join(staged, locale));
    assert.equal(files.length, 36);
    assert.ok(files.includes("01_reading_plan_iphone_6_5.png"));
    assert.ok(files.includes("07_day_study_context_ipad_11.png"));
  }
  assert.ok(!existsSync(join(staged, "es-MX", "stale_iphone_6_5.png")), "a stale image stayed");
});

test("stages nothing while a device lacks an image", () => {
  const staged = mkdtempSync(join(tmpdir(), "staged-"));

  assert.throws(
    () => planAppStoreStaging({ locales: [SPANISH], art: drawnArt("es", { leaveOut: "ipad_11/09_chat" }), staged }),
    /ipad_11 es lacks 09_chat\.png/,
  );
  assert.deepEqual(readdirSync(staged), []);
});
