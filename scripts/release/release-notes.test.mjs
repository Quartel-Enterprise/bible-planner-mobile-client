// The tests of release-notes.mjs: node --test scripts/release/release-notes.test.mjs
//
// The rules a fragment follows and what a version's entry looks like are checked on plain values; the commands are
// run on a repository made for the test, with its own commits, since a release reads the fragments from one. The
// last tests hold the release workflow to the script: every job that reads the notes folds them first. The script
// that sends a version to the site is run against a site made for the test, with a stand-in for the GitHub CLI.

import assert from "node:assert/strict";
import { execFileSync } from "node:child_process";
import { chmodSync, existsSync, mkdirSync, mkdtempSync, readFileSync, rmSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { dirname, join } from "node:path";
import { after, afterEach, before, beforeEach, describe, test } from "node:test";
import { fileURLToPath } from "node:url";
import {
  BUNDLED_DIR,
  LANGS,
  NotesError,
  bump,
  compareVersions,
  entryKey,
  leftover,
  parseFragment,
  selectNotes,
  siteFile,
  withNotes,
} from "./release-notes.mjs";

const HERE = dirname(fileURLToPath(import.meta.url));
const SCRIPT = join(HERE, "release-notes.mjs");
const SEND = join(HERE, "send-release-notes-to-site.sh");
const ROOT = join(HERE, "..", "..");

const textOf = (words) => Object.fromEntries(LANGS.map((lang) => [lang, `${words} (${lang})`]));
const note = (kind, words, more = {}) => ({ kind, platforms: ["all"], betaOnly: false, text: textOf(words), ...more });
const fragmentOf = (...notes) => JSON.stringify({ notes: notes.map(({ betaOnly, ...rest }) => (betaOnly ? { ...rest, betaOnly } : rest)) });
const refuses = (source, message) => assert.throws(() => parseFragment("a.json", source), (error) => error instanceof NotesError && message.test(error.message));

describe("a fragment", () => {
  test("is read with its kind, platforms and text", () => {
    const [read] = parseFragment("a.json", fragmentOf(note("new", "Listen to a chapter", { platforms: ["android", "ios"] })));
    assert.deepEqual(read, note("new", "Listen to a chapter", { platforms: ["android", "ios"] }));
  });

  test("tells a note only the betas tell", () => {
    const [read] = parseFragment("a.json", fragmentOf(note("fixed", "The new player opens", { betaOnly: true })));
    assert.equal(read.betaOnly, true);
  });

  test("is refused when it isn't JSON", () => refuses("{", /not JSON/));
  test("is refused without a note", () => refuses(JSON.stringify({ notes: [] }), /at least one note/));
  test("is refused with a key it doesn't take", () => refuses(JSON.stringify({ notes: [], date: "2026-12-04" }), /not date/));
  test("is refused with an unknown kind", () => refuses(fragmentOf(note("patch", "x")), /kind is one of new, improved, fixed/));

  test("is refused without one of the languages", () => {
    const { es, ...text } = textOf("Listen to a chapter");
    refuses(fragmentOf(note("new", "x", { text })), /no text in es/);
  });

  test("is refused with a language the notes don't have", () => {
    refuses(fragmentOf(note("new", "x", { text: { ...textOf("x"), fr: "x" } })), /not fr/);
  });

  test("is refused with text the apps can't draw as it is", () => {
    refuses(fragmentOf(note("new", "x", { text: { ...textOf("x"), en: "Now **faster**" } })), /no Markdown/);
    refuses(fragmentOf(note("new", "x", { text: { ...textOf("x"), en: "Two\nlines" } })), /one line/);
    refuses(fragmentOf(note("new", "x", { text: { ...textOf("x"), en: " padded" } })), /one line/);
  });

  test("is refused with platforms the app doesn't have", () => {
    const withPlatforms = (platforms) => fragmentOf(note("new", "x", { platforms }));
    refuses(withPlatforms([]), /platforms is a list/);
    refuses(withPlatforms(["desktop"]), /not "desktop"/);
    refuses(withPlatforms(["all", "web"]), /not "all"/);
    refuses(withPlatforms([["all"]]), /not \["all"\]/);
    refuses(withPlatforms(["ios", "ios"]), /twice/);
    refuses(withPlatforms(["android", "ios", "mac", "web"]), /write \["all"\]/);
    refuses(withPlatforms(["web", "android"]), /in the order/);
  });

  test("is refused when betaOnly isn't true or false", () => refuses(JSON.stringify({ notes: [{ ...note("new", "x"), betaOnly: "yes" }] }), /betaOnly is true or false/));
});

describe("the versions", () => {
  test("order a version's betas before it, by their number", () => {
    const sorted = ["2.16.0", "2.15.0-beta-10", "2.15.0", "2.15.0-beta-2", "2.16.0-beta-1"].sort(compareVersions);
    assert.deepEqual(sorted, ["2.15.0-beta-2", "2.15.0-beta-10", "2.15.0", "2.16.0-beta-1", "2.16.0"]);
  });

  test("a beta's notes go under its version's key", () => {
    assert.equal(entryKey("2.16.0-beta-3"), "2.16.0");
    assert.equal(entryKey("2.16.0"), "2.16.0");
  });

  test("a name that isn't a version's is refused", () => {
    assert.throws(() => entryKey("2.16"), /a version is X\.Y\.Z or X\.Y\.Z-beta-N/);
    assert.throws(() => entryKey("2.16.0-beta_1"), NotesError);
  });

  test("only fixes lead to a patch", () => assert.equal(bump("2.15.0", [note("fixed", "a"), note("fixed", "b")]), "2.15.1"));
  test("no note at all leads to a patch", () => assert.equal(bump("2.15.4", []), "2.15.5"));
  test("something new leads to a minor", () => assert.equal(bump("2.15.4", [note("fixed", "a"), note("new", "b")]), "2.16.0"));
  test("an improvement leads to a minor", () => assert.equal(bump("2.9.1", [note("improved", "a")]), "2.10.0"));
  test("a note only the betas tell doesn't count", () => assert.equal(bump("2.15.0", [note("new", "a", { betaOnly: true })]), "2.15.1"));
  test("a beta isn't a version to count from", () => assert.throws(() => bump("2.15.0-beta-1", []), /counts? from is X\.Y\.Z/));
});

describe("the notes a version tells", () => {
  const fragments = [
    { path: "release-notes/unreleased/a.json", notes: [note("fixed", "Totals add up"), note("new", "Listen to a chapter")] },
    { path: "release-notes/unreleased/b.json", notes: [note("improved", "Faster search"), note("fixed", "The player opens", { betaOnly: true })] },
    { path: "release-notes/unreleased/c.json", notes: [note("new", "Dark icon")] },
  ];
  const words = (notes) => notes.map((each) => each.text.en.replace(" (en)", ""));

  test("are all of them in a beta, new first and fixes last, in the fragments' order within a kind", () => {
    assert.deepEqual(words(selectNotes(fragments, false)), ["Listen to a chapter", "Dark icon", "Faster search", "Totals add up", "The player opens"]);
  });

  test("leave out, in a stable version, the ones only the betas tell", () => {
    assert.deepEqual(words(selectNotes(fragments, true)), ["Listen to a chapter", "Dark icon", "Faster search", "Totals add up"]);
  });

  test("are none without a fragment", () => assert.deepEqual(selectNotes([], true), []));
});

describe("what a release publishes", () => {
  const notes = [
    note("new", "Listen to a chapter"),
    note("improved", "The sidebar keeps its width", { platforms: ["mac", "web"] }),
    note("fixed", "The widget updates", { platforms: ["android"] }),
    note("fixed", "The share sheet opens", { platforms: ["ios", "mac"] }),
  ];

  const inEvery = (file) => Object.fromEntries(LANGS.map((lang) => [lang, file(lang)]));
  const none = inEvery(() => ({}));

  test("a version's entry has each platform's notes in its bucket, the Mac's in desktop, and no empty bucket", () => {
    assert.deepEqual(withNotes(none, "2.16.0", notes).pt["2.16.0"], {
      common: ["Listen to a chapter (pt)"],
      android: ["The widget updates (pt)"],
      ios: ["The share sheet opens (pt)"],
      desktop: ["The sidebar keeps its width (pt)", "The share sheet opens (pt)"],
      web: ["The sidebar keeps its width (pt)"],
    });
    assert.deepEqual(withNotes(none, "2.16.0", [notes[2]]).en, { "2.16.0": { android: ["The widget updates (en)"] } });
  });

  test("a new version goes first in the file, and the others stay as they are", () => {
    const bundled = inEvery(() => ({ "2.15.0": { common: ["a"] }, "2.14.0": { ios: ["b"] } }));
    const folded = withNotes(bundled, "2.16.0", [notes[0]]).es;
    assert.deepEqual(Object.keys(folded), ["2.16.0", "2.15.0", "2.14.0"]);
    assert.deepEqual(folded["2.15.0"], { common: ["a"] });
  });

  test("a patch of an older version goes where its number puts it", () => {
    const bundled = inEvery(() => ({ "2.16.0": { common: ["a"] }, "2.15.0": { common: ["b"] } }));
    assert.deepEqual(Object.keys(withNotes(bundled, "2.15.1", [notes[0]]).en), ["2.16.0", "2.15.1", "2.15.0"]);
  });

  test("an entry the files already have keeps its notes and gets the ones it lacks, so folding twice changes nothing", () => {
    const bundled = inEvery((lang) => ({ "2.16.0": { ios: [`By hand (${lang})`] } }));
    const once = withNotes(bundled, "2.16.0", [notes[0], notes[3]]);
    assert.deepEqual(once.pt, { "2.16.0": { common: ["Listen to a chapter (pt)"], ios: ["By hand (pt)", "The share sheet opens (pt)"], desktop: ["The share sheet opens (pt)"] } });
    assert.deepEqual(withNotes(once, "2.16.0", [notes[0], notes[3]]), once);
  });

  test("a note the entry has in one language only is still added, in every language", () => {
    // The Portuguese of a note written by hand happens to be the folded note's, and its English isn't.
    const bundled = { en: { "2.16.0": { common: ["Another one"] } }, pt: { "2.16.0": { common: ["Listen to a chapter (pt)"] } }, es: { "2.16.0": { common: ["Otra"] } } };
    const folded = withNotes(bundled, "2.16.0", [notes[0]]);
    assert.deepEqual(LANGS.map((lang) => folded[lang]["2.16.0"].common.length), [2, 2, 2]);
  });

  test("the site's file has the day, and each note's text in its language with its platforms, nothing else", () => {
    assert.deepEqual(siteFile([notes[0], notes[3]], "pt", "2026-12-04"), {
      date: "2026-12-04",
      notes: [
        { text: "Listen to a chapter (pt)", platforms: ["all"] },
        { text: "The share sheet opens (pt)", platforms: ["ios", "mac"] },
      ],
    });
  });

  test("a fragment a stable version told leaves nothing, unless a later pull request added a note to it", () => {
    const told = [note("new", "Listen to a chapter")];
    assert.equal(leftover(told, told), null);
    const left = leftover([...told, note("fixed", "The player opens", { betaOnly: true })], told);
    assert.deepEqual(parseFragment("a.json", left), [note("fixed", "The player opens", { betaOnly: true })]);
  });

  test("a told note reworded since is not one to tell again, and one added after it still is", () => {
    const told = [note("new", "Listen to a chapter"), note("fixed", "Totals add up")];
    const reworded = [note("new", "Listen to any chapter"), told[1]];
    assert.equal(leftover(reworded, told), null);
    assert.deepEqual(parseFragment("a.json", leftover([...reworded, note("new", "Dark icon")], told)), [note("new", "Dark icon")]);
    // A told note taken out, and another one written where it stood: its text is new, and the told one's is gone.
    assert.equal(leftover([told[1], note("new", "Dark icon")], told), JSON.stringify({ notes: [{ kind: "new", platforms: ["all"], text: textOf("Dark icon") }] }, null, 2) + "\n");
  });
});

describe("the commands", () => {
  let repo;
  const git = (...args) => execFileSync("git", args, { cwd: repo, encoding: "utf8" });
  // The script reads the repository it is in, so the test runs a copy of it inside its own.
  const run = (...args) => execFileSync("node", [join(repo, "scripts/release/release-notes.mjs"), ...args], { cwd: repo, encoding: "utf8", stdio: ["ignore", "pipe", "pipe"] });
  const write = (path, content) => {
    mkdirSync(dirname(join(repo, path)), { recursive: true });
    writeFileSync(join(repo, path), content);
  };
  const commit = (message, files) => {
    for (const [path, content] of Object.entries(files)) write(path, content);
    git("add", "-A");
    git("commit", "-q", "-m", message);
    return git("rev-parse", "HEAD").trim();
  };
  const fragment = (name) => `release-notes/unreleased/${name}.json`;
  const bundled = (lang = "en") => JSON.parse(readFileSync(join(repo, BUNDLED_DIR, `${lang}.json`), "utf8"));
  let fixes;
  let withNew;
  let site;
  let bin;
  let origin;
  const siteNotes = (version, lang = "en", from = site) => JSON.parse(readFileSync(join(from, "release-notes", lang, `${version}.json`), "utf8"));
  // A version written by hand in the site, in every language.
  const writeInSite = (version) => {
    for (const lang of LANGS) {
      mkdirSync(join(site, "release-notes", lang), { recursive: true });
      writeFileSync(join(site, "release-notes", lang, `${version}.json`), JSON.stringify({ date: "2026-12-01", notes: [{ text: `By hand (${lang})`, platforms: ["all"] }] }));
    }
  };
  const siteGit = (...args) => execFileSync("git", args, { cwd: site, encoding: "utf8", stdio: ["ignore", "pipe", "pipe"] });
  // The script that sends, with the stand-in for `gh` first in the PATH: what it was called with is in gh.log.
  const sendWith = (env, ...args) =>
    execFileSync("bash", [join(repo, "scripts/release/send-release-notes-to-site.sh"), ...args], {
      cwd: repo,
      encoding: "utf8",
      stdio: ["ignore", "pipe", "pipe"],
      env: { ...process.env, PATH: `${bin}:${process.env.PATH}`, GH_LOG: join(bin, "gh.log"), MERGE_RETRY_SECONDS: "0", ...env },
    });
  const send = (...args) => sendWith({}, ...args);
  // A run that fails says why on either stream: the script's own words as an annotation, the site's check as it likes.
  const sendFails = (said, env, ...args) => assert.throws(() => sendWith(env, ...args), (error) => said.test(`${error.stdout}${error.stderr}`));
  const ghCalls = () => (existsSync(join(bin, "gh.log")) ? readFileSync(join(bin, "gh.log"), "utf8").trim().split("\n") : []);
  const tagDay = (tag) => execFileSync("git", ["log", "-1", "--format=%cd", "--date=format-local:%Y-%m-%d", tag], { cwd: repo, encoding: "utf8", env: { ...process.env, TZ: "America/Sao_Paulo" } }).trim();

  before(() => {
    repo = mkdtempSync(join(tmpdir(), "release-notes-repo-"));
    git("init", "-q", "-b", "main");
    git("config", "user.name", "Test");
    git("config", "user.email", "test@example.com");
    git("config", "commit.gpgsign", "false");
    commit("the app", {
      "scripts/release/release-notes.mjs": readFileSync(SCRIPT, "utf8"),
      "scripts/release/send-release-notes-to-site.sh": readFileSync(SEND, "utf8"),
      "version.xcconfig": "versionName=2.15.0\nversionCode=64\n",
      ...Object.fromEntries(LANGS.map((lang) => [`${BUNDLED_DIR}/${lang}.json`, `${JSON.stringify({ "2.15.0": { common: [`Reading plans (${lang})`] } }, null, 2)}\n`])),
    });
    fixes = commit("widget", { [fragment("widget")]: fragmentOf(note("fixed", "The widget updates", { platforms: ["android"] })) });
    commit("player", { [fragment("player")]: fragmentOf(note("new", "Listen to a chapter"), note("fixed", "The player opens", { betaOnly: true })) });
    withNew = commit("accent", { [fragment("accent")]: fragmentOf(note("improved", "Blue accent", { platforms: ["ios", "mac"] })) });
  });

  after(() => rmSync(repo, { recursive: true, force: true }));

  // Every test starts from the last commit of `before`, whatever the one before it left or failed on.
  afterEach(() => {
    git("reset", "-q", "--hard", withNew);
    git("clean", "-q", "-fd");
    for (const tag of git("tag").split("\n").filter(Boolean)) git("tag", "-d", tag);
  });

  test("check passes on readable fragments and names the one that isn't", () => {
    assert.match(run("check"), /3 fragment\(s\)/);
    write(fragment("Broken"), "{}");
    assert.throws(() => run("check"), /Broken\.json: a fragment is <branch-description>\.json/);
    rmSync(join(repo, fragment("Broken")));
    write("release-notes/unreleased/.DS_Store", "");
    assert.match(run("check"), /3 fragment\(s\)/);
  });

  test("the next version is a patch after only fixes, and a minor once something is new", () => {
    assert.equal(run("next-version", "--ref", fixes).trim(), "2.15.1");
    assert.equal(run("next-version").trim(), "2.16.0");
  });

  test("the next version is a patch with no fragment at all", () => {
    git("rm", "-q", "-r", "release-notes/unreleased");
    assert.equal(run("next-version").trim(), "2.15.1");
  });

  test("the next version is refused when the file's isn't a stable version", () => {
    write("version.xcconfig", "versionName=2.16.0-beta-1\nversionCode=65\n");
    assert.throws(() => run("next-version"), /version\.xcconfig: its versionName is the last stable version/);
  });

  test("a stable version folds its notes into every language's file, newest first, without what only the betas tell", () => {
    assert.match(run("collect", "2.16.0"), /3 note\(s\) from 3 fragment\(s\)/);
    assert.deepEqual(Object.keys(bundled()), ["2.16.0", "2.15.0"]);
    assert.deepEqual(bundled("pt")["2.16.0"], {
      common: ["Listen to a chapter (pt)"],
      android: ["The widget updates (pt)"],
      ios: ["Blue accent (pt)"],
      desktop: ["Blue accent (pt)"],
    });
    assert.deepEqual(bundled("es")["2.15.0"], { common: ["Reading plans (es)"] });
    // The fragments stay: only the merge-back of a stable version takes them out.
    assert.equal(existsSync(join(repo, fragment("player"))), true);
  });

  test("a beta folds every note under its version's key", () => {
    run("collect", "2.16.0-beta-2");
    assert.deepEqual(bundled()["2.16.0"].common, ["Listen to a chapter (en)", "The player opens (en)"]);
  });

  test("folding twice leaves the files as the first time", () => {
    run("collect", "2.16.0");
    const once = readFileSync(join(repo, BUNDLED_DIR, "en.json"), "utf8");
    run("collect", "2.16.0");
    assert.equal(readFileSync(join(repo, BUNDLED_DIR, "en.json"), "utf8"), once);
  });

  test("a release folds the commit its plan read, not what main got since", () => {
    run("collect", "2.15.1", "--ref", fixes);
    assert.deepEqual(bundled()["2.15.1"], { android: ["The widget updates (en)"] });
  });

  test("a commit the checkout doesn't have, and origin doesn't give, is refused", () => {
    assert.throws(() => run("collect", "2.16.0", "--ref", "0123456789012345678901234567890123456789"), /not a commit of this checkout/);
  });

  test("a version with no note leaves the files as they are", () => {
    const first = git("rev-list", "--max-parents=0", "HEAD").trim();
    assert.match(run("collect", "2.15.1", "--ref", first), /0 note\(s\) from 0 fragment\(s\)/);
    assert.equal(git("status", "--porcelain"), "");
  });

  test("the merge-back of a stable version takes out the fragments its commit had, and keeps what came since", () => {
    // A later pull request added a note to a fragment the release read, and another one a fragment of its own.
    commit("since the plan", {
      [fragment("accent")]: fragmentOf(note("improved", "Blue accent", { platforms: ["ios", "mac"] }), note("fixed", "The accent on the Mac", { platforms: ["mac"] })),
      [fragment("search")]: fragmentOf(note("new", "Search the notes")),
    });
    assert.match(run("collect", "2.16.0", "--ref", withNew, "--remove"), /2 fragment\(s\) removed/);
    assert.equal(existsSync(join(repo, fragment("widget"))), false);
    assert.equal(existsSync(join(repo, fragment("player"))), false);
    assert.deepEqual(parseFragment("accent.json", readFileSync(join(repo, fragment("accent")), "utf8")), [note("fixed", "The accent on the Mac", { platforms: ["mac"] })]);
    assert.equal(existsSync(join(repo, fragment("search"))), true);
    assert.equal("web" in bundled()["2.16.0"], false);
    assert.equal(JSON.stringify(bundled()).includes("Search the notes"), false);
    // What is left leads to the version after it, counted from the one just released.
    write("version.xcconfig", "versionName=2.16.0\nversionCode=65\n");
    assert.equal(run("next-version").trim(), "2.17.0");
  });

  test("a beta takes no fragment out", () => {
    assert.throws(() => run("collect", "2.16.0-beta-1", "--remove"), /--remove is for a stable version/);
  });

  test("an option with no value of its own is refused, not read from the next one", () => {
    assert.throws(() => run("collect", "2.16.0", "--ref", "--remove"), /Option '--ref' argument is ambiguous/);
  });

  test("an argument a command doesn't take is refused, not left unread", () => {
    assert.throws(() => run("next-version", fixes), /not an argument of this command/);
    assert.throws(() => run("check", "--ref", fixes), /Unknown option '--ref'/);
    assert.throws(() => run("collect", "2.16.0", "-remove"), /Unknown option '-r'/);
    assert.throws(() => run("collect", "2.16.0", "2.17.0"), /2\.17\.0: not an argument of this command/);
    assert.equal(git("status", "--porcelain"), "");
  });

  // Their own group, so that only they make a site: the tests of the bundled files never use one.
  describe("sent to the site", () => {
    // A checkout of the site as the script gets it: a clone on main with an origin to push to, and its release-notes/.
    beforeEach(() => {
      origin = mkdtempSync(join(tmpdir(), "release-notes-site-origin-"));
      execFileSync("git", ["init", "-q", "--bare", "-b", "main", origin]);
      site = mkdtempSync(join(tmpdir(), "release-notes-site-"));
      siteGit("init", "-q", "-b", "main");
      siteGit("config", "user.name", "Test");
      siteGit("config", "user.email", "test@example.com");
      siteGit("config", "commit.gpgsign", "false");
      mkdirSync(join(site, "release-notes"));
      writeFileSync(join(site, "release-notes", "README.md"), "The notes of each version.\n");
      siteGit("add", "-A");
      siteGit("commit", "-q", "-m", "the site");
      siteGit("remote", "add", "origin", origin);
      siteGit("push", "-q", "origin", "main");
      bin = mkdtempSync(join(tmpdir(), "release-notes-bin-"));
      // No pull request is open, unless GH_OPEN_PR says one is; a merge works, unless GH_MERGE_FAILS.
      writeFileSync(join(bin, "gh"), '#!/usr/bin/env bash\necho "$*" >> "$GH_LOG"\nif [ "$1 $2" = "pr list" ]; then echo "${GH_OPEN_PR:-}"; fi\nif [ "$1 $2" = "pr merge" ] && [ -n "${GH_MERGE_FAILS:-}" ]; then exit 1; fi\n');
      chmodSync(join(bin, "gh"), 0o755);
    });

    afterEach(() => {
      for (const dir of [site, origin, bin]) rmSync(dir, { recursive: true, force: true });
    });

    test("a stable version is written to the site in every language, with its day, and the bundled files stay as they are", () => {
      assert.match(run("collect", "2.16.0", "--site", site, "--date", "2026-12-04"), /3 note\(s\) from 3 fragment\(s\), written to /);
      assert.deepEqual(siteNotes("2.16.0", "pt"), {
        date: "2026-12-04",
        notes: [
          { text: "Listen to a chapter (pt)", platforms: ["all"] },
          { text: "Blue accent (pt)", platforms: ["ios", "mac"] },
          { text: "The widget updates (pt)", platforms: ["android"] },
        ],
      });
      assert.deepEqual(siteNotes("2.16.0", "es").notes.map((each) => each.text), ["Listen to a chapter (es)", "Blue accent (es)", "The widget updates (es)"]);
      assert.equal(JSON.stringify(siteNotes("2.16.0")).includes("The player opens"), false, "a note only the betas tell");
      assert.equal(git("status", "--porcelain"), "");
    });

    test("the site gets the notes of the commit the plan read, dated today when no day is given", () => {
      run("collect", "2.15.1", "--ref", fixes, "--site", site);
      const today = new Intl.DateTimeFormat("en-CA", { timeZone: "America/Sao_Paulo" }).format(new Date());
      assert.deepEqual(siteNotes("2.15.1"), { date: today, notes: [{ text: "The widget updates (en)", platforms: ["android"] }] });
    });

    test("the site's folder is the caller's, wherever the script is run from", () => {
      execFileSync("node", [join(repo, "scripts/release/release-notes.mjs"), "collect", "2.16.0", "--site", "."], { cwd: site, encoding: "utf8" });
      assert.equal(siteNotes("2.16.0").notes.length, 3);
    });

    test("a version the site already has is left as it is, in a language it lacks too", () => {
      writeInSite("2.16.0");
      rmSync(join(site, "release-notes", "es", "2.16.0.json"));
      assert.match(run("collect", "2.16.0", "--site", site), /the site already has the version, left as it is/);
      assert.deepEqual(siteNotes("2.16.0", "pt"), { date: "2026-12-01", notes: [{ text: "By hand (pt)", platforms: ["all"] }] });
      assert.equal(existsSync(join(site, "release-notes", "es", "2.16.0.json")), false);
    });

    test("a version with no note writes nothing to the site", () => {
      const first = git("rev-list", "--max-parents=0", "HEAD").trim();
      assert.match(run("collect", "2.15.1", "--ref", first, "--site", site), /0 note\(s\) from 0 fragment\(s\), nothing to write/);
      assert.equal(siteGit("status", "--porcelain"), "");
    });

    test("a beta is not sent to the site", () => {
      assert.throws(() => run("collect", "2.16.0-beta-1", "--site", site), /the site takes stable versions only/);
      assert.equal(siteGit("status", "--porcelain"), "");
    });

    test("a folder that isn't the site's checkout is refused", () => {
      assert.throws(() => run("collect", "2.16.0", "--site", bin), /release-notes: the folder is missing: not a checkout of the site/);
    });

    test("a site with release notes in a language the fragments don't have is refused by name", () => {
      // A folder that isn't a language's is the site's own business.
      mkdirSync(join(site, "release-notes", "schema"));
      run("collect", "2.15.1", "--ref", fixes, "--site", site);
      mkdirSync(join(site, "release-notes", "fr"));
      assert.throws(() => run("collect", "2.16.0", "--site", site), /release-notes\/fr: the site has release notes in fr and the fragments don't/);
    });

    test("the site's options are refused where they mean nothing", () => {
      assert.throws(() => run("collect", "2.16.0", "--site", site, "--date", "4/12/2026"), /4\/12\/2026: a date is YYYY-MM-DD/);
      assert.throws(() => run("collect", "2.16.0", "--site", site, "--date", "2026-13-40"), /a date is YYYY-MM-DD/);
      assert.throws(() => run("collect", "2.16.0", "--site", site, "--date", "2026-02-31"), /2026-02-31: a date is YYYY-MM-DD/);
      assert.throws(() => run("collect", "2.16.0", "--date", "2026-12-04"), /--date is the site's/);
      assert.throws(() => run("collect", "2.16.0", "--site", site, "--remove"), /not with --site/);
      assert.equal(git("status", "--porcelain"), "");
      assert.equal(siteGit("status", "--porcelain"), "");
    });

    test("sending a version pushes its notes on a branch of the site, dated the day of its tag, and merges their pull request", () => {
      git("tag", "2.16.0");
      send("2.16.0", withNew, site);
      const pushed = execFileSync("git", ["--git-dir", origin, "show", "release-notes/2.16.0:release-notes/pt/2.16.0.json"], { encoding: "utf8" });
      assert.deepEqual(JSON.parse(pushed).notes.map((each) => each.text), ["Listen to a chapter (pt)", "Blue accent (pt)", "The widget updates (pt)"]);
      assert.equal(JSON.parse(pushed).date, tagDay("2.16.0"));
      assert.equal(execFileSync("git", ["--git-dir", origin, "log", "-1", "--format=%s", "release-notes/2.16.0"], { encoding: "utf8" }).trim(), "chore: release notes of 2.16.0");
      const calls = ghCalls();
      assert.match(calls[0], /^pr list --head release-notes\/2\.16\.0 --state open/);
      assert.match(calls[1], /^pr create --base main --head release-notes\/2\.16\.0 --title chore: release notes of 2\.16\.0/);
      assert.equal(calls[2], "pr merge release-notes/2.16.0 --squash --delete-branch");
      assert.equal(calls.length, 3);
      // The repository the script is run from is left as it was, and the clone of the site keeps its own author.
      assert.equal(git("status", "--porcelain"), "");
      assert.equal(siteGit("config", "user.name").trim(), "Test");
      assert.equal(execFileSync("git", ["--git-dir", origin, "log", "-1", "--format=%an", "release-notes/2.16.0"], { encoding: "utf8" }).trim(), "github-actions[bot]");
    });

    test("a site from before its feed gets nothing, and the release isn't failed for it", () => {
      git("tag", "2.16.0");
      siteGit("rm", "-q", "-r", "release-notes");
      siteGit("commit", "-q", "-m", "before the feed");
      siteGit("push", "-q", "origin", "main");
      assert.match(send("2.16.0", withNew, site), /The site has no release-notes\/ folder yet/);
      assert.deepEqual(ghCalls(), []);
      assert.equal(existsSync(join(site, "release-notes")), false);
    });

    test("sending again after a run that left its pull request open pushes over its branch and only merges", () => {
      git("tag", "2.16.0");
      sendFails(/didn't merge/, { GH_MERGE_FAILS: "1" }, "2.16.0", withNew, site);
      assert.equal(ghCalls().filter((call) => call.startsWith("pr merge")).length, 5);
      const pushed = execFileSync("git", ["--git-dir", origin, "rev-parse", "release-notes/2.16.0"], { encoding: "utf8" });
      // The next run finds the checkout as the failed one left it, on its branch, with the notes committed.
      rmSync(join(bin, "gh.log"));
      sendWith({ GH_OPEN_PR: "12" }, "2.16.0", withNew, site);
      // The same notes are not pushed again, which would restart the checks of the pull request.
      assert.equal(execFileSync("git", ["--git-dir", origin, "rev-parse", "release-notes/2.16.0"], { encoding: "utf8" }), pushed);
      assert.deepEqual(ghCalls().map((call) => call.split(" ").slice(0, 2).join(" ")), ["pr list", "pr merge"]);
    });

    test("a version the site already has is not sent", () => {
      git("tag", "2.16.0");
      writeInSite("2.16.0");
      siteGit("add", "-A");
      siteGit("commit", "-q", "-m", "by hand");
      siteGit("push", "-q", "origin", "main");
      assert.match(send("2.16.0", withNew, site), /Nothing of 2\.16\.0 to send to the site: the site already has the version, left as it is/);
      assert.deepEqual(ghCalls(), []);
      assert.equal(siteNotes("2.16.0").date, "2026-12-01");
    });

    test("a version with no note sends nothing", () => {
      git("tag", "2.15.1");
      const first = git("rev-list", "--max-parents=0", "HEAD").trim();
      assert.match(send("2.15.1", first, site), /Nothing of 2\.15\.1 to send to the site: nothing to write/);
      assert.deepEqual(ghCalls(), []);
    });

    test("a version that was never tagged is not sent", () => {
      sendFails(/2\.16\.0 has no tag: it was never released/, {}, "2.16.0", withNew, site);
      assert.equal(siteGit("status", "--porcelain"), "");
    });

    test("the site's own check stops the notes it refuses before anything is pushed", () => {
      git("tag", "2.16.0");
      mkdirSync(join(site, "scripts"));
      writeFileSync(join(site, "scripts", "build-release-notes.mjs"), 'if (process.argv[2] !== "--check") process.exit(2);\nconsole.error("2.16.0: refused by the site");\nprocess.exit(1);\n');
      sendFails(/2\.16\.0: refused by the site/, {}, "2.16.0", withNew, site);
      assert.deepEqual(ghCalls(), []);
      assert.equal(execFileSync("git", ["--git-dir", origin, "branch", "--list", "release-notes/*"], { encoding: "utf8" }), "");
      // Once the site takes them, what the refused run left in the checkout is not read as notes it has, staged or
      // not, and another version's leftovers stay out of this one's pull request.
      rmSync(join(site, "scripts"), { recursive: true });
      siteGit("add", "release-notes");
      writeFileSync(join(site, "release-notes", "en", "2.15.9.json"), "{}");
      send("2.16.0", withNew, site);
      assert.equal(ghCalls().at(-1), "pr merge release-notes/2.16.0 --squash --delete-branch");
      const sent = execFileSync("git", ["--git-dir", origin, "show", "--name-only", "--format=", "release-notes/2.16.0"], { encoding: "utf8" });
      assert.deepEqual(sent.trim().split("\n"), LANGS.map((lang) => `release-notes/${lang}/2.16.0.json`).sort());
    });
  });

  test("check refuses a version added by hand to the bundled files, above the last stable one", () => {
    write(`${BUNDLED_DIR}/pt.json`, JSON.stringify({ "2.15.1": { common: ["À mão"] }, "2.15.0": { common: ["Reading plans (pt)"] } }));
    assert.throws(() => run("check"), /pt\.json: 2\.15\.1 is above 2\.15\.0, the versionName of version\.xcconfig/);
  });

  test("check passes on the entry a stable version's merge-back commits, with its version", () => {
    run("collect", "2.16.0", "--remove");
    assert.throws(() => run("check"), /2\.16\.0 is above 2\.15\.0/);
    write("version.xcconfig", "versionName=2.16.0\nversionCode=65\n");
    assert.match(run("check"), /0 fragment\(s\)/);
  });

  test("check names a folder among the fragments instead of failing to read it", () => {
    write("release-notes/unreleased/folder.json/inside.json", "{}");
    assert.throws(() => run("check"), /folder\.json: not a file/);
  });
});

describe("the release workflow", () => {
  const workflow = readFileSync(join(ROOT, ".github/workflows/release.yml"), "utf8");
  // Each job's text, by its name: from its line to the next line indented as a job's.
  const jobs = Object.fromEntries(
    workflow
      .slice(workflow.indexOf("\njobs:\n"))
      .split(/\n(?=  [a-z][a-z-]*:\n)/)
      .slice(1)
      .map((text) => [/^  ([a-z-]+):/.exec(text)[1], text]),
  );
  const FOLD = 'node scripts/release/release-notes.mjs collect "${{ needs.plan.outputs.display_version }}" --ref "${{ needs.plan.outputs.notes_ref }}"';
  // What reads the bundled files: the builds that pack them, the lanes that write the stores' "What's New" from
  // them, and the GitHub release.
  const READERS = ["fastlane android build", "fastlane android upload track:", "fastlane ios build", "fastlane ios submit", "scripts/github_release_notes.py"];

  test("has the jobs the test knows", () => {
    assert.deepEqual(Object.keys(jobs), ["plan", "android-build", "android-upload", "android-screenshots", "ios-build", "ios-prepare-version", "ios-upload", "ios-submit", "finalize", "site-release-notes"]);
  });

  for (const reader of READERS) {
    test(`folds the notes of the commit the plan read before \`${reader}\``, () => {
      const reading = Object.entries(jobs).filter(([, text]) => text.includes(reader));
      assert.equal(reading.length, 1, `one job runs ${reader}`);
      const [[name, text]] = reading;
      const fold = text.indexOf(FOLD);
      assert.ok(fold >= 0 && fold < text.lastIndexOf(reader), `${name} folds the notes before it reads them`);
    });
  }

  test("builds the commit the plan read, so the code that ships is the code of its notes", () => {
    for (const name of ["android-build", "ios-build"]) {
      assert.match(jobs[name], /uses: actions\/checkout@v\d+\n        with:\n          ref: \$\{\{ needs\.plan\.outputs\.notes_ref \}\}/, name);
      assert.equal(jobs[name].includes("ref: main"), false, name);
    }
  });

  test("no other job reads the notes", () => {
    const others = Object.entries(jobs).filter(([, text]) => !READERS.some((reader) => text.includes(reader)));
    for (const [name, text] of others) assert.equal(/release_notes|stage_play_changelogs|fastlane (android|ios) (build|submit)/.test(text), false, name);
  });

  test("sends a stable version's notes to the site once it is tagged, with nothing waiting on it", () => {
    const job = jobs["site-release-notes"];
    assert.match(job, /needs: \[plan, finalize\]/);
    assert.match(job, /if: \$\{\{ !cancelled\(\) && needs\.finalize\.result == 'success' && needs\.plan\.outputs\.prerelease != 'true' \}\}/);
    assert.match(job, /version: \$\{\{ needs\.plan\.outputs\.version \}\}\n      sha: \$\{\{ needs\.plan\.outputs\.notes_ref \}\}/);
    for (const [name, text] of Object.entries(jobs)) assert.equal(/needs:.*site-release-notes/.test(text), false, name);
  });

  test("the job that sends ends green without the site's token, and sends only with it", () => {
    const sender = readFileSync(join(ROOT, ".github/workflows/site-release-notes.yml"), "utf8");
    assert.match(sender, /if \[ -z "\$SITE_RELEASE_NOTES_TOKEN" \]; then\n\s+echo "::notice [^\n]+\n\s+exit 0\n/);
    const steps = sender.split(/\n      - name: /).slice(1);
    const after = steps.slice(steps.findIndex((step) => step.startsWith("Check the site's token")) + 1);
    assert.equal(after.length, 2);
    for (const step of after) assert.match(step, /if: \$\{\{ steps\.token\.outputs\.send == 'true' \}\}/);
  });

  test("takes the fragments out only in the merge-back of a stable version", () => {
    const removals = workflow.split("\n").filter((line) => line.includes("--remove"));
    assert.equal(removals.length, 1);
    assert.ok(jobs.finalize.includes(removals[0]));
    assert.match(removals[0], /collect "\$\{\{ needs\.plan\.outputs\.version \}\}" --ref "\$\{\{ needs\.plan\.outputs\.notes_ref \}\}" --remove/);
  });
});
