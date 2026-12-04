#!/usr/bin/env node
// The release notes of the app, from the fragments the pull requests leave in release-notes/unreleased/ to what a
// release publishes: the version's entry of the three JSON files the apps bundle, which the stores' "What's New"
// (fastlane/Fastfile) and the GitHub release (scripts/github_release_notes.py) are read from, and the version's files
// of the site, whose feed the apps read. docs/release-notes.md says what a fragment takes and how a release reads them.
//
//   node scripts/release/release-notes.mjs check
//       Fails on a fragment of the working tree that a release couldn't read (CI, and before a commit).
//   node scripts/release/release-notes.mjs next-version [--ref <commit>]
//       Prints the version the fragments lead to, X.Y.Z, counted from the versionName of version.xcconfig.
//   node scripts/release/release-notes.mjs collect <version> [--ref <commit>] [--remove]
//       Folds the notes of <version> (2.16.0, 2.16.0-beta-2) into the bundled JSON files, under its X.Y.Z key.
//       --remove also takes the fragments it read out of the working tree: the merge-back of a stable version.
//   node scripts/release/release-notes.mjs collect <version> [--ref <commit>] --site <checkout> [--date YYYY-MM-DD]
//       Writes the notes of a stable <version> as the site's files, release-notes/<language>/<version>.json, in a
//       checkout of it, and leaves the bundled files alone. A version the site already has is left as it is.
//       --date is the day the version was released, today when left out.
//
// --ref reads the fragments and the version from a commit instead of the working tree, fetching it when the checkout
// doesn't have it: every job of a release folds the commit its plan read, wherever main is by then.
//
// Plain Node, no dependencies: the release workflow and the check run it as it is.

import { execFileSync } from "node:child_process";
import { existsSync, mkdirSync, readdirSync, readFileSync, realpathSync, rmSync, writeFileSync } from "node:fs";
import { dirname, join, resolve } from "node:path";
import { fileURLToPath } from "node:url";
import { parseArgs } from "node:util";

/** The languages of the notes, English first: the ones the bundled files have. */
export const LANGS = ["en", "pt", "es"];
/** The platforms a note names, in the order it lists them; "all" stands alone, for every one of them. */
export const PLATFORMS = ["android", "ios", "mac", "web"];
/** What a note is, in the order a version lists its notes. Only "fixed" leaves the version a patch. */
export const KINDS = ["new", "improved", "fixed"];
export const FRAGMENTS_DIR = "release-notes/unreleased";
/** The files the apps bundle, one per language: each version's notes in buckets, newest version first. */
export const BUNDLED_DIR = "feature/release_notes/src/commonMain/composeResources/files/release_notes";
/** The file every platform reads its version from; its versionName is the last stable version. */
export const VERSION_FILE = "version.xcconfig";
/**
 * The bucket of the bundled files each platform reads next to "common", in the order an entry lists them
 * (PlatformReleaseNotesMapper). The Mac app's is "desktop", its name from before the notes had fragments.
 */
export const BUCKETS = { all: "common", android: "android", ios: "ios", mac: "desktop", web: "web" };
/** The folder of the site's repository with its release notes, one folder per language and one file per version. */
export const SITE_DIR = "release-notes";

const VERSION = /^(0|[1-9]\d*)\.(0|[1-9]\d*)\.(0|[1-9]\d*)(?:-beta-([1-9]\d*))?$/;
const STABLE = /^\d+\.\d+\.\d+$/;
/** A language's folder in the site: a language code, with its region or script when it has one (pt, pt-PT, zh-Hant). */
const LANG_FOLDER = /^[a-z]{2,3}(-[A-Za-z0-9]{2,8})*$/;
const FRAGMENT_NAME = /^[a-z0-9][a-z0-9-]*\.json$/;

export class NotesError extends Error {}
const fail = (file, message) => {
  throw new NotesError(`${file}: ${message}`);
};

// --- A fragment ------------------------------------------------------------------------------------------------------

function only(file, value, keys, what) {
  if (value === null || typeof value !== "object" || Array.isArray(value)) fail(file, `${what} is an object`);
  const other = Object.keys(value).find((key) => !keys.includes(key));
  if (other !== undefined) fail(file, `${what} takes only ${keys.join(", ")}, not ${other}`);
}

/** Whether a note is for every platform: `["all"]` and nothing else, a nested list or a longer one included. */
const isForAll = (platforms) => platforms.length === 1 && platforms[0] === "all";

function checkPlatforms(file, what, platforms) {
  const choices = `["all"], or some of ${PLATFORMS.join(", ")}`;
  if (!Array.isArray(platforms) || platforms.length === 0) fail(file, `${what}'s platforms is a list: ${choices}`);
  if (isForAll(platforms)) return;
  const unknown = platforms.find((platform) => !PLATFORMS.includes(platform));
  if (unknown !== undefined) fail(file, `${what}'s platforms takes ${choices}, not ${JSON.stringify(unknown)}`);
  if (new Set(platforms).size !== platforms.length) fail(file, `${what} names a platform twice`);
  if (platforms.length === PLATFORMS.length) fail(file, `${what} names every platform: write ["all"]`);
  const ordered = PLATFORMS.filter((platform) => platforms.includes(platform));
  if (platforms.join() !== ordered.join()) fail(file, `${what}'s platforms come in the order ${PLATFORMS.join(", ")}`);
}

/** The apps, the stores and the GitHub release draw a note as one plain line. */
function checkText(file, what, text) {
  if (typeof text !== "string" || text.trim() === "" || text !== text.trim() || /[\n\r\t]/.test(text)) {
    fail(file, `${what} is one line, with no space around it`);
  }
  if (/[<>`]|\*\*|__|\]\(/.test(text)) fail(file, `${what} is plain, with no Markdown and no HTML`);
}

/**
 * A fragment's notes, checked: each a kind, the platforms it is for, its text in every language, and whether only
 * the beta versions tell it.
 */
export function parseFragment(file, source) {
  let fragment;
  try {
    fragment = JSON.parse(source);
  } catch (error) {
    fail(file, `not JSON: ${error.message}`);
  }
  only(file, fragment, ["notes"], "the file");
  if (!Array.isArray(fragment.notes) || fragment.notes.length === 0) fail(file, "notes is a list with at least one note");
  return fragment.notes.map((note, index) => {
    const what = `note ${index + 1}`;
    only(file, note, ["kind", "platforms", "betaOnly", "text"], what);
    if (!KINDS.includes(note.kind)) fail(file, `${what}'s kind is one of ${KINDS.join(", ")}`);
    checkPlatforms(file, what, note.platforms);
    if (note.betaOnly !== undefined && typeof note.betaOnly !== "boolean") fail(file, `${what}'s betaOnly is true or false`);
    only(file, note.text, LANGS, `${what}'s text`);
    for (const lang of LANGS) {
      if (!(lang in note.text)) fail(file, `${what} has no text in ${lang}: every note is written in ${LANGS.join(", ")}`);
      checkText(file, `${what}'s text in ${lang}`, note.text[lang]);
    }
    return { kind: note.kind, platforms: note.platforms, betaOnly: note.betaOnly === true, text: note.text };
  });
}

function checkName(path) {
  const name = path.slice(path.lastIndexOf("/") + 1);
  if (!FRAGMENT_NAME.test(name)) fail(path, "a fragment is <branch-description>.json, in lowercase letters, digits and hyphens");
}

// --- Which notes a version tells -------------------------------------------------------------------------------------

/** A version's name as numbers to order by: a version's betas come before it, in their own order. */
export function versionKey(name) {
  const match = VERSION.exec(name);
  if (!match) throw new NotesError(`${name}: a version is X.Y.Z or X.Y.Z-beta-N`);
  const [, major, minor, patch, beta] = match;
  return [Number(major), Number(minor), Number(patch), beta === undefined ? Infinity : Number(beta)];
}

export function compareVersions(a, b) {
  const [x, y] = [versionKey(a), versionKey(b)];
  const at = x.findIndex((part, index) => part !== y[index]);
  return at < 0 ? 0 : x[at] > y[at] ? 1 : -1;
}

export const isBeta = (version) => version.includes("-beta-");

/** The key of the bundled files a version's notes go under: a beta's is its version's, X.Y.Z. */
export const entryKey = (version) => versionKey(version).slice(0, 3).join(".");

/**
 * The notes a version tells, from the fragments it is built with (path and notes each, in the order of their paths):
 * all of them, in the order new, improved, fixed. A stable version leaves out the notes only a beta tells.
 */
export function selectNotes(fragments, stable) {
  const notes = fragments.flatMap((fragment) => fragment.notes).filter((note) => !(stable && note.betaOnly));
  return KINDS.flatMap((kind) => notes.filter((note) => note.kind === kind));
}

/** The version after `stable` that these notes, the ones since it, lead to: a minor one unless they only fix. */
export function bump(stable, notes) {
  if (!STABLE.test(stable)) throw new NotesError(`${stable}: the version the notes count from is X.Y.Z`);
  const [major, minor, patch] = versionKey(stable);
  const adds = notes.some((note) => !note.betaOnly && note.kind !== "fixed");
  return adds ? `${major}.${minor + 1}.0` : `${major}.${minor}.${patch + 1}`;
}

// --- What a release publishes ----------------------------------------------------------------------------------------

/** The buckets a note goes into: "common" for all, else each of its platforms'. */
const bucketsOf = (note) => note.platforms.map((platform) => BUCKETS[platform]);

/**
 * The bundled files (one object per language) with a version's notes in them, newest version first. An entry the
 * files already have, written by hand or by an earlier run, keeps its notes, and gets after them the ones it lacks,
 * so folding twice changes nothing. A note is one the entry has only when a bucket has its text in every language:
 * judged per language, a note whose Portuguese alone was already there would leave the files with different counts.
 */
export function withNotes(bundled, version, notes) {
  const entries = Object.fromEntries(LANGS.map((lang) => [lang, structuredClone(bundled[lang][version] ?? {})]));
  for (const note of notes) {
    for (const bucket of bucketsOf(note)) {
      if (LANGS.every((lang) => entries[lang][bucket]?.includes(note.text[lang]))) continue;
      for (const lang of LANGS) (entries[lang][bucket] ??= []).push(note.text[lang]);
    }
  }
  return Object.fromEntries(
    LANGS.map((lang) => {
      const ordered = Object.fromEntries(Object.values(BUCKETS).filter((bucket) => bucket in entries[lang]).map((bucket) => [bucket, entries[lang][bucket]]));
      const versions = [...new Set([...Object.keys(bundled[lang]), version])].sort(compareVersions).reverse();
      return [lang, Object.fromEntries(versions.map((each) => [each, each === version ? ordered : bundled[lang][each]]))];
    }),
  );
}

/**
 * A version's file of the site in one language: the day it was released and its notes, each with the platforms it is
 * for as the fragment names them. The site builds its feed from these files.
 */
export function siteFile(notes, lang, date) {
  return { date, notes: notes.map((note) => ({ text: note.text[lang], platforms: note.platforms })) };
}

/**
 * What is left of a fragment once a stable version told `told`, the notes it had in that version's commit: the notes
 * a later pull request added, or null with none. A note was told when its English text is one of the told ones, or
 * when it stands where a told note stood whose text is gone: that note reworded since, which is not a new one to tell.
 */
export function leftover(notes, told) {
  const english = new Set(told.map((note) => note.text.en));
  const now = new Set(notes.map((note) => note.text.en));
  const reworded = (index) => index < told.length && !now.has(told[index].text.en);
  const left = notes.filter((note, index) => !english.has(note.text.en) && !reworded(index));
  if (left.length === 0) return null;
  const written = left.map(({ betaOnly, ...note }) => (betaOnly ? { ...note, betaOnly } : note));
  return `${JSON.stringify({ notes: written }, null, 2)}\n`;
}

// --- Git and files ---------------------------------------------------------------------------------------------------

const git = (...args) => execFileSync("git", args, { encoding: "utf8", maxBuffer: 64 * 1024 * 1024, stdio: ["ignore", "pipe", "pipe"] });

/** A commit the checkout has, fetched alone when it doesn't: a release's jobs check out one commit of main each. */
function ensureCommit(ref) {
  try {
    git("cat-file", "-e", `${ref}^{commit}`);
  } catch {
    try {
      git("fetch", "--quiet", "--depth", "1", "origin", ref);
    } catch (error) {
      throw new NotesError(`${ref}: not a commit of this checkout, and origin doesn't give it: ${error.stderr?.trim() ?? error.message}`);
    }
  }
}

/** An entry of the fragments' folder, which holds files only: a folder named as a fragment can't be read as one. */
function fileName(entry) {
  if (!entry.isFile()) fail(`${FRAGMENTS_DIR}/${entry.name}`, "not a file: the folder holds one fragment file per pull request");
  return entry.name;
}

/** A source of the repository's files: the working tree, or with a ref that commit. */
function source(ref) {
  if (ref === undefined) {
    return {
      names: () => (existsSync(FRAGMENTS_DIR) ? readdirSync(FRAGMENTS_DIR, { withFileTypes: true }).map(fileName) : []),
      read: (path) => readFileSync(path, "utf8"),
    };
  }
  ensureCommit(ref);
  return {
    names: () => git("ls-tree", "--name-only", ref, `${FRAGMENTS_DIR}/`).split("\n").filter(Boolean).map((path) => path.slice(FRAGMENTS_DIR.length + 1)),
    read: (path) => git("show", `${ref}:${path}`),
  };
}

/** The fragments of a source, checked, in the order of their paths. A hidden file (macOS's .DS_Store) isn't one. */
function fragmentsOf({ names, read }) {
  return names()
    .filter((name) => !name.startsWith("."))
    .sort()
    .map((name) => {
      const path = `${FRAGMENTS_DIR}/${name}`;
      checkName(path);
      return { path, notes: parseFragment(path, read(path)) };
    });
}

function stableVersionOf({ read }) {
  const version = /^versionName=(.+)$/m.exec(read(VERSION_FILE))?.[1].trim();
  if (version === undefined || !STABLE.test(version)) fail(VERSION_FILE, `its versionName is the last stable version, X.Y.Z, not ${version ?? "missing"}`);
  return version;
}

/** The version the fragments lead to: with none, or with only fixes, a patch over the last stable version. */
export function nextVersion(ref) {
  const from = source(ref);
  return bump(stableVersionOf(from), selectNotes(fragmentsOf(from), true));
}

const bundledFile = (lang) => `${BUNDLED_DIR}/${lang}.json`;

const readBundled = () => Object.fromEntries(LANGS.map((lang) => [lang, JSON.parse(readFileSync(bundledFile(lang), "utf8"))]));

/** Writes a version's notes into the files the apps bundle. Nothing with no note: a version has no empty entry. */
function writeBundled(version, notes) {
  if (notes.length === 0) return;
  const folded = withNotes(readBundled(), entryKey(version), notes);
  for (const lang of LANGS) writeFileSync(bundledFile(lang), `${JSON.stringify(folded[lang], null, 2)}\n`);
}

const siteVersionFile = (site, lang, version) => join(site, SITE_DIR, lang, `${version}.json`);

/**
 * Refuses a folder that isn't the site's checkout, and a site with release notes in a language the fragments don't
 * have: the site would refuse a version without it, so the language goes in LANGS and in the fragments first.
 */
function checkSite(site) {
  const dir = join(site, SITE_DIR);
  if (!existsSync(dir)) fail(dir, "the folder is missing: not a checkout of the site, or one from before it had release notes");
  // Why by its name: a folder the site keeps there for something else (a schema) is not a language to refuse.
  const langs = readdirSync(dir, { withFileTypes: true }).filter((entry) => entry.isDirectory() && LANG_FOLDER.test(entry.name));
  const unknown = langs.find((entry) => !LANGS.includes(entry.name));
  if (unknown !== undefined) fail(join(dir, unknown.name), `the site has release notes in ${unknown.name} and the fragments don't: add it to LANGS and to the fragments`);
}

/**
 * Writes a version's notes as the site's files, one per language, and says what it did. A version the site already
 * has in any language, sent by an earlier run or written there by hand, is left as it is; a version with no note
 * gets no file.
 */
function writeSite(site, version, date, notes) {
  checkSite(site);
  if (LANGS.some((lang) => existsSync(siteVersionFile(site, lang, version)))) return "the site already has the version, left as it is";
  if (notes.length === 0) return "nothing to write";
  for (const lang of LANGS) {
    const file = siteVersionFile(site, lang, version);
    mkdirSync(dirname(file), { recursive: true });
    writeFileSync(file, `${JSON.stringify(siteFile(notes, lang, date), null, 2)}\n`);
  }
  return `written to ${join(site, SITE_DIR)}/`;
}

/** Whether a YYYY-MM-DD is a day of the calendar: February 31 parses, as March 3. */
const isDay = (date) => {
  const time = Date.parse(`${date}T00:00:00Z`);
  return !Number.isNaN(time) && new Date(time).toISOString().slice(0, 10) === date;
};

/** Today where the app is released from, so a version released in the evening isn't dated the day after. */
const today = () => new Intl.DateTimeFormat("en-CA", { timeZone: "America/Sao_Paulo" }).format(new Date());

/**
 * Takes out of the working tree the fragments a stable version told, the ones its commit had. One a later pull
 * request changed keeps the notes that version didn't have, for the next one.
 */
function removeTold(fragments) {
  let removed = 0;
  for (const { path, notes } of fragments) {
    if (!existsSync(path)) continue;
    const left = leftover(parseFragment(path, readFileSync(path, "utf8")), notes);
    if (left === null) {
      rmSync(path);
      removed += 1;
    } else {
      writeFileSync(path, left);
      console.log(`${path}: changed since the release read it, its other notes stay for the next version`);
    }
  }
  return removed;
}

// --- The commands ----------------------------------------------------------------------------------------------------

/**
 * A version the bundled files have and no release wrote: one above the last stable version. Only a release adds an
 * entry, after raising the versionName, so an entry above it was added by hand, by a pull request from before the
 * fragments for instance, and no store would ever read it.
 */
function checkBundled(from) {
  const stable = stableVersionOf(from);
  for (const [lang, bundled] of Object.entries(readBundled())) {
    const ahead = Object.keys(bundled).find((version) => compareVersions(version, stable) > 0);
    if (ahead !== undefined) fail(bundledFile(lang), `${ahead} is above ${stable}, the versionName of ${VERSION_FILE}: the next version's notes go in ${FRAGMENTS_DIR}/, and a release writes its entry here`);
  }
}

function check() {
  const from = source();
  checkBundled(from);
  return fragmentsOf(from).length;
}

/**
 * A stable version's notes, sent to the site and nowhere else: the release's last job runs it once the stores have
 * the version, and it must leave its checkout's bundled files as they are.
 */
function collectForSite(version, { ref, site, date = today() }) {
  if (isBeta(version)) throw new NotesError(`${version}: the site takes stable versions only, and a beta's notes are its version's`);
  if (!/^\d{4}-\d{2}-\d{2}$/.test(date) || !isDay(date)) throw new NotesError(`${date}: a date is YYYY-MM-DD`);
  const fragments = fragmentsOf(source(ref));
  const notes = selectNotes(fragments, true);
  console.log(`${version}: ${notes.length} note(s) from ${fragments.length} fragment(s), ${writeSite(site, version, date, notes)}`);
}

function collect(version, { ref, remove = false, site, date }) {
  versionKey(version);
  if (remove && isBeta(version)) throw new NotesError("--remove is for a stable version: the fragments stay through the betas");
  if (site !== undefined) {
    if (remove) throw new NotesError("--remove is the merge-back's, which folds the bundled files: not with --site");
    return collectForSite(version, { ref, site, date });
  }
  if (date !== undefined) throw new NotesError("--date is the site's: the bundled files have no date");
  const fragments = fragmentsOf(source(ref));
  const notes = selectNotes(fragments, !isBeta(version));
  writeBundled(version, notes);
  const removed = remove ? removeTold(fragments) : 0;
  const where = notes.length > 0 ? `, folded into ${BUNDLED_DIR}/ under ${entryKey(version)}` : "";
  console.log(`${version}: ${notes.length} note(s) from ${fragments.length} fragment(s)${where}${remove ? `, ${removed} fragment(s) removed` : ""}`);
}

/**
 * A command's arguments: `positional` of them, then its options. Anything else is refused, an option whose value is
 * missing too: `next-version <commit>` would otherwise read the working tree and say nothing.
 */
function options(args, positional, takes = {}) {
  let parsed;
  try {
    parsed = parseArgs({ args, options: takes, allowPositionals: true, strict: true });
  } catch (error) {
    throw new NotesError(error.message);
  }
  if (parsed.positionals.length > positional) throw new NotesError(`${parsed.positionals[positional]}: not an argument of this command`);
  return [parsed.positionals, parsed.values];
}

const REF = { ref: { type: "string" } };

function main([command, ...args]) {
  // The paths are the repository's, wherever the script is run from; --site is the caller's.
  const cwd = process.cwd();
  process.chdir(join(dirname(fileURLToPath(import.meta.url)), "..", ".."));
  if (command === "check") {
    options(args, 0);
    console.log(`${check()} fragment(s) in ${FRAGMENTS_DIR}/, all readable`);
  } else if (command === "next-version") {
    const [, { ref }] = options(args, 0, REF);
    console.log(nextVersion(ref));
  } else if (command === "collect") {
    const [[version], found] = options(args, 1, { ...REF, remove: { type: "boolean" }, site: { type: "string" }, date: { type: "string" } });
    if (version === undefined) throw new NotesError("collect takes the version: 2.16.0, 2.16.0-beta-2");
    collect(version, { ...found, site: found.site === undefined ? undefined : resolve(cwd, found.site) });
  } else {
    throw new NotesError("Usage: release-notes.mjs check | next-version [--ref <commit>] | collect <version> [--ref <commit>] [--remove | --site <checkout> [--date YYYY-MM-DD]]");
  }
}

// Only when run, not when the tests import it. The real path, since a folder reached through a link (macOS's /tmp)
// isn't spelled as import.meta.url spells it.
if (process.argv[1] && realpathSync(process.argv[1]) === fileURLToPath(import.meta.url)) {
  try {
    main(process.argv.slice(2));
  } catch (error) {
    if (!(error instanceof NotesError)) throw error;
    console.error(error.message);
    process.exit(1);
  }
}
