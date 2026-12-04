# Release notes

What each version changed, told to the person using the app, is written once, by the pull request that makes the
change, and published by the release:

1. A pull request with a change people notice adds a **fragment**, `release-notes/unreleased/<description>.json`: its
   notes in every language. `create-pr` writes it, with the `release-notes-updater` skill.
2. A release takes its version number from the fragments and folds them into the three JSON files the apps bundle,
   under that version's key. The app's "Release notes" screen, the stores' "What's New" and the GitHub release are
   read from those files, as before the fragments.
3. A stable release then sends the same notes to [the site](#the-site), bibleplanner.app, whose feed the apps are to
   read them from.

Nobody edits the bundled files by hand anymore: every pull request used to add its notes to the same entry of the
same three files, and two of them open at once conflicted there. A fragment is a file only its pull request touches.

[`scripts/release/release-notes.mjs`](../scripts/release/release-notes.mjs) does the reading, plain Node with no
dependencies, and [release-process.md](release-process.md) says how a release runs.

## A fragment

`release-notes/unreleased/chapter-listening.json`:

```json
{
  "notes": [
    {
      "kind": "new",
      "platforms": ["all"],
      "text": {
        "en": "You can now listen to a chapter while you read it.",
        "pt": "Agora você pode ouvir um capítulo enquanto lê.",
        "es": "Ahora puedes escuchar un capítulo mientras lo lees."
      }
    }
  ]
}
```

- **The file's name** is the branch's description (`feature/chapter-listening` writes `chapter-listening.json`), in
  lowercase letters, digits and hyphens. One file per pull request, so two pull requests never edit the same file:
  when `main` already has a fragment of that name, from another pull request not yet released, the new one takes
  another name (`chapter-listening-2.json`). A branch adds notes only to the fragment it wrote itself.
- **`notes`**: one per change the person notices, at least one.
- **`kind`**: `new` (something the app couldn't do), `improved` (something it already did, now better) or `fixed`
  (something that was wrong). A version lists its notes in that order, and its number comes from them
  ([below](#the-version-a-release-gets)).
- **`platforms`**: `["all"]`, or some of `android`, `ios` (iPhone and iPad), `mac` and `web`, in that order; never all
  four, which is `["all"]`. The platforms whose UI the change reaches: a note for a change in the shared ViewModel is
  for all, one for a SwiftUI-only change is `["ios", "mac"]` or one of them. When two platforms need different words
  (a switch only the iPhone has), write two notes, one per platform.
- **`text`**: the note in the three languages of the notes, `en`, `pt` (Brazil) and `es` (Latin America), one plain
  line each, with no Markdown and no HTML: the apps and the stores draw it as it is.
- **`betaOnly`**, optional: `true` for a note about something no stable version ever had, such as the fix of a bug
  another pull request introduced since the last stable version. The beta testers read it, and the stable version
  leaves it out, since nobody on a stable version saw the bug.

`node scripts/release/release-notes.mjs check` fails on a fragment a release couldn't read, as the `translations`
workflow does on the pull request. It also fails when a bundled file has a version above the `versionName` of
`version.xcconfig`: only a release writes an entry there, so one above the last stable version was added by hand
(by a pull request from before the fragments, rebased), and no store would ever read it.

### Which changes get one

A fragment is for what the person using the app would notice. A new feature, a screen that works better, a bug that
is gone, a new language. Nothing for a refactor, a test, a build or CI change, a doc, a skill, a dependency bump with
no visible effect, or code no screen reaches yet: a pull request with none of the first kind adds no fragment.

### How a note is written

- From the person's side: what they can do now, or what stopped going wrong. "You can now…", "Fixed a problem
  that…". Never what the code does: no class, no library, no "refactored".
- One sentence, with no jargon. Screens and buttons are named as the app shows them in that language: take the words
  from the app's strings (`composeResources/values-*/strings.xml`, the iOS `.lproj` tables, `web/src/i18n`), not from
  a translation of the English note.
- No "On Android," at the start: `platforms` says where, and a note for one platform is only shown there. A
  platform's name stays only when it narrows the note further ("On iPhone in landscape,").
- An operating system's version is a floor ("on iOS 26 or later"), never one version, and an OS feature is never
  "new": the notes stay in the app for years.

## The platforms and the bundled files

The apps bundle `feature/release_notes/src/commonMain/composeResources/files/release_notes/{en,pt,es}.json`, each
keyed by version, newest first, with a version's notes in **buckets**. Every platform shows `common` followed by its
own bucket (`PlatformReleaseNotesMapper`), so a note never reaches someone who can't see the change. A fragment's
`platforms` name the buckets its note goes into:

| `platforms` | Bucket | Who reads it |
| --- | --- | --- |
| `all` | `common` | Every app, both stores |
| `android` | `android` | The Android app, Google Play |
| `ios` | `ios` | The iPhone and iPad app, the App Store |
| `mac` | `desktop` | The Mac app. The bucket keeps the name it had before the fragments |
| `web` | `web` | The web app |

A note for two platforms is written into both buckets. Within a bucket the notes come in the order `new`, `improved`,
`fixed`, and within a kind in the order of their fragments' names.
[`scripts/check_release_notes.py`](../scripts/check_release_notes.py) checks the bundled files themselves (known
buckets, none empty, the same shape in the three languages).

## The version a release gets

A release takes its number from the fragments in `release-notes/unreleased/`, the notes since the last stable
version, leaving the `betaOnly` ones out, counted from the `versionName` of `version.xcconfig`, which is the last
stable version:

| The notes since the last stable version | The version |
| --- | --- |
| Only `fixed`, or none | A patch: 2.15.0 leads to 2.15.1 |
| At least one `new` or `improved` | A minor: 2.15.0 leads to 2.16.0 |

`node scripts/release/release-notes.mjs next-version` prints it, and
[`scripts/suggest-version.sh`](../scripts/suggest-version.sh) is what the release runs. A major version is a product
decision no note can make: type the version when dispatching the release, which overrides the notes'. The version
is no longer inferred from the commits' prefixes: a `feature` pull request nobody would notice has no note, and
leaves the version a patch.

The fragments pile up until a stable version, so the number only grows: a first beta with only fixes is
`2.15.1-beta-1`, and after a pull request with a `new` note the next one is `2.16.0-beta-1`. 2.15.1 then never comes
out as a stable version.

## Which notes a version tells

- **A stable version** tells every fragment's notes, without the `betaOnly` ones.
- **A beta** (`X.Y.Z-beta-N`) tells every fragment's notes, the `betaOnly` ones included, under its version's plain
  key, `X.Y.Z`: a beta shows everything its version will tell so far, as it did before the fragments, not only what
  the beta before it didn't have. Blitz Split tells each beta its own notes, from its tags; here the apps and the
  stores read one entry per version, and that was kept.
- **The notes are the ones of the commit the release's plan read**, not of `main` when a job runs: a pull request
  may merge while the run waits for approval. `plan` records its commit (`notes_ref`), the builds check that commit
  out, so the code that ships is the code the version and the notes were resolved from, and every job that reads
  the notes folds that commit's fragments (`collect --ref`). The upload jobs and `finalize` still check out `main`,
  so a lane fixed there reaches a job run again; a build that needs a fix in the code needs a new run. A change
  merged after the plan is in neither the build nor its notes: both wait for the next version.

The fragments stay in `release-notes/unreleased/` through the betas, and nothing of a beta's fold is committed: its
jobs fold in their own checkouts. They leave `main` in the merge-back of a stable version, which commits the folded
JSON files and removes the fragments its plan's commit had (`collect --ref <commit> --remove`), not the ones merged
since. A fragment a later pull request added a note to keeps only that note, for the next version. A note is known
there by its English text, and one reworded since the plan by where it stands in the file: it was told as it was
then, and is not told again. So a note already merged is reworded in place, never moved, and a wording fixed after
the plan reaches the apps only by editing the version's entry of the bundled files once it is released.

A version the bundled files already have keeps its notes, and gets after them the ones it lacks (a note is there
when a bucket has its text in every language): folding twice changes nothing, which is what lets every job of a
release, and a job run again, fold on its own. The order new, improved, fixed holds for the notes one fold writes.

## Where the notes go

| Where | What | When |
| --- | --- | --- |
| The apps | The version's entry of the bundled files, folded before `android-build` and `ios-build` pack them. The Mac and web apps bundle what `main` has, so they get a version's notes with its merge-back | Every release |
| Google Play | `common` + `android` of the entry, per listing locale, cut to 500 characters (`fastlane android upload`) | Every release |
| The App Store | `common` + `ios`, per listing locale (`fastlane ios submit`) | Every release |
| The GitHub release | The English entry, one section per platform ([`scripts/github_release_notes.py`](../scripts/github_release_notes.py)) | Every release |
| [The site](#the-site) | `release-notes/<language>/<version>.json` in its repository, through a pull request the release opens and merges | Every stable release with a note, once it is tagged |

A version with no note at all (no fragment, or only `betaOnly` notes in a stable version) folds nothing: the build
ships and the stores' "What's New" is left as it was, but `ios-submit` leaves the build unsubmitted, since the App
Store refuses a review without one. A version with notes but none for a store's platform gets "Bug fixes and performance improvements." there
([release-process.md](release-process.md#release-notes-whats-new)).

## The site

The site, bibleplanner.app, lives in
[`Quartel-Enterprise/bible-planner-landing-page`](https://github.com/Quartel-Enterprise/bible-planner-landing-page)
(named `bible-planner-web-client` before, a name GitHub still redirects) and deploys when its `main` changes. It
keeps one file per version and language, `release-notes/<language>/<version>.json`, and builds from them the feed the
apps read:

```json
{
  "date": "2026-12-04",
  "notes": [
    { "text": "You can now listen to a chapter while you read it.", "platforms": ["all"] },
    { "text": "The share sheet opens again.", "platforms": ["ios", "mac"] }
  ]
}
```

`date` is the day the version was released, and each note has its text in the file's language and the `platforms`
of its fragment, as they are: `["all"]`, or some of `android`, `ios`, `mac` and `web`. No buckets here, and no
`kind`: the notes come in the order new, improved, fixed.

`node scripts/release/release-notes.mjs collect <version> --ref <commit> --site <checkout> [--date YYYY-MM-DD]`
writes those files in a checkout of the site, from the same fragments the release folded, and leaves the bundled
files alone. [`scripts/release/send-release-notes-to-site.sh`](../scripts/release/send-release-notes-to-site.sh)
runs it, then the site's own check (`scripts/build-release-notes.mjs --check`, when the site has it), and opens and
merges a pull request from `release-notes/<version>` there. The release's last job, `site-release-notes`, runs the
script once `finalize` tagged the version ([release-process.md](release-process.md#the-sites-release-notes)).

- **Only stable versions are sent.** A beta tells every note of its version so far under the plain `X.Y.Z`
  ([above](#which-notes-a-version-tells)), so it has nothing of its own to tell, and `collect --site` refuses one.
  The `betaOnly` notes are never sent.
- **The date** is the day of the version's tag in São Paulo's time, where the app is released from, so sending a
  version again later dates it the same.
- **A version the site already has is left as it is**, in every language, whether an earlier run sent it or someone
  wrote it there by hand: the script sends nothing. So a version's notes are corrected on the site by editing its
  files there, and sent again from here only after deleting them there.
- **Notes written by hand on the site don't come back.** The stores, the bundled files and the GitHub release tell
  the fragments' notes, whatever the site has for the version: the jobs that fold have no checkout of the site, and
  reading it in each of them would tie the stores' text to another repository's state at five different moments.
  The fragments are the one place to write a version's notes before its release.
- **A version with no note** (no fragment, or only `betaOnly` ones) gets no file.
- **The languages** written are `LANGS`. A site with a folder for a language the fragments don't have stops the
  job, naming it: the site would refuse a version without it.

## How the apps read the notes

Every app's "Release notes" screen goes through the shared `ReleaseNotesViewModel` (Compose, the native Android
screen, SwiftUI on iPhone, iPad and Mac, and the web through `ReleaseNotesPresenter`), and reads the notes from the
feed the site publishes, `https://bibleplanner.app/release-notes/<language>.json` for `en`, `pt` and `es`:

```json
{
  "releases": [
    {
      "version": "2.15.0",
      "beta": false,
      "date": "2026-12-01",
      "notes": [{ "text": "You can now listen to a chapter while you read it.", "platforms": ["all"] }]
    }
  ]
}
```

`ReleaseNotesRepositoryImpl` takes them from three places, in this order:

1. **The feed, fresh.** Opening the screen asks the site for the app language's feed, and for the English one when
   that language has none, unless the device has that language's own feed saved.
2. **The last feed saved on the device**, in Room (`release_notes_releases` and `release_notes_notes`, one set per
   language). A feed the app could read replaces it; nothing else does.
3. **The bundled files**, while the device has no feed saved: a first launch offline, or the site without a feed.
   With a feed saved, they still add the versions above every saved one, for a build ahead of the feed: the app
   updated offline, or the site not yet telling the installed version.

The screen never waits on the network: it shows what is saved, or the bundled notes, at once, and changes when the
refresh saves a new feed, keeping the tab the person is on.

- **No feed** is any answer that isn't one: a status other than success (a 404 for a language the site doesn't
  write), the site's HTML page answered with a 200, a body that isn't JSON or has no `releases`, a feed with no
  release the app can read or with nothing for the device's platform, or no connection. None of them touches the saved feed.
- **The feed is read key by key** (`ReleaseNotesFeedParser`), since apps in people's hands read it for years: a key
  the app doesn't know is skipped, and a release or a note it can't read is left out without taking the others with
  it. A date it can't read leaves the release without one. So the feed can gain keys, never lose or rename
  `releases`, `version`, `notes`, `text` and `platforms`.
- **Platforms**: a note shows when its `platforms` has `all` or the running platform's name, `android`, `ios`, `mac`
  (the Mac app) or `web`; a name the app doesn't know matches nothing. Only the device's own notes are saved, and a
  version with none of them stays hidden, as with the buckets.
- **Dates** come from the feed's `date`. The app no longer asks the GitHub API for them, and no build carries a
  GitHub token (`GH_TOKEN` left `local.properties`). The bundled files tell no date, so the notes read from them
  show without one.
- **Versions**: "Latest" is the newest version that is out, even one above the installed version, which the feed
  tells with its date; the rest are past versions. "Upcoming" is left for undated versions above the installed one:
  the bundled notes of a build ahead of the stores. A beta build named `2.15.1-beta-1` counts as 2.15.1.
- **Betas**: a release with `beta: true` shows only on the build of that same version. An older one was replaced by
  its stable version or never became one, and a newer one isn't out for the person reading, and tells of bugs no
  stable version had.
- **The web app** is served from `web.bibleplanner.app`, another origin: the site has to answer the feed with
  `Access-Control-Allow-Origin`, or the web keeps reading the bundled files.

## Adding a language

The languages are `LANGS` in `release-notes.mjs` and `LANGUAGES` in `check_release_notes.py`: a language goes in
both, every fragment in `release-notes/unreleased/` gets its text, or the check fails, and the bundled files get a
`<language>.json`. The `add-translation` skill lists it. The site gets the language's folder with the next version
sent; the versions before it are the site's to add.
