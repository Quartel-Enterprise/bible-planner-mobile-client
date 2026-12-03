// The tests of stage-play.mjs: node --test scripts/store-screenshots/listing-art/stage-play.test.mjs
import assert from "node:assert/strict";
import { existsSync, mkdirSync, mkdtempSync, readdirSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { test } from "node:test";
import { PLAY_DEVICES, storyOf } from "./compose.mjs";
import { planPlayStaging } from "./stage-play.mjs";
import { stage } from "./staging.mjs";

const SPANISH = { tag: "es", playLocales: ["es-419", "es-ES", "es-US"] };

function drawnArt(tag, { leaveOut } = {}) {
  const art = mkdtempSync(join(tmpdir(), "art-"));
  for (const device of PLAY_DEVICES) {
    mkdirSync(join(art, device, tag), { recursive: true });
    for (const entry of storyOf(device)) {
      if (`${device}/${entry.file}` !== leaveOut) writeFileSync(join(art, device, tag, `${entry.file}.png`), device);
    }
  }
  return art;
}

test("stages each device's eight images under its image type, in every Play locale of the language", () => {
  const metadata = mkdtempSync(join(tmpdir(), "metadata-"));
  mkdirSync(join(metadata, "es-419", "images", "phoneScreenshots"), { recursive: true });
  writeFileSync(join(metadata, "es-419", "images", "phoneScreenshots", "10_stale.png"), "");
  mkdirSync(join(metadata, "es-419", "changelogs"), { recursive: true });

  const count = stage(planPlayStaging({ locales: [SPANISH], art: drawnArt("es"), metadata }));

  assert.equal(count, 3 * 3 * 8);
  for (const locale of SPANISH.playLocales) {
    for (const type of ["phoneScreenshots", "sevenInchScreenshots", "tenInchScreenshots"]) {
      assert.deepEqual(readdirSync(join(metadata, locale, "images", type)).length, 8, `${locale} ${type}`);
    }
  }
  assert.ok(!existsSync(join(metadata, "es-419", "images", "phoneScreenshots", "10_stale.png")), "a stale image stayed");
  assert.ok(existsSync(join(metadata, "es-419", "changelogs")), "the listing beside the images went");
  assert.ok(!readdirSync(join(metadata, "es-ES", "images", "phoneScreenshots")).includes("07_day_study_context.png"));
});

test("stages nothing while a device lacks an image", () => {
  const metadata = mkdtempSync(join(tmpdir(), "metadata-"));

  assert.throws(
    () => planPlayStaging({ locales: [SPANISH], art: drawnArt("es", { leaveOut: "play_tablet_7/03_day" }), metadata }),
    /play_tablet_7 es lacks 03_day\.png/,
  );
  assert.deepEqual(readdirSync(metadata), []);
});
