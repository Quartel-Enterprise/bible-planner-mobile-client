# Release Process

This document explains how Bible Planner is released to the **Google Play Store** and the
**Apple App Store** through the automated pipeline defined in
[`.github/workflows/release.yml`](../.github/workflows/release.yml).

## Overview

A release is a single manual action: you run the **release** workflow from the GitHub Actions
tab. The pipeline resolves the version from the [release notes](release-notes.md) the pull requests
left, pauses for your approval, builds and uploads the mobile apps with those notes, and then tags
the release and merges the version bump back into `main`.

Nothing is created or published before you approve the run, and all credentials live in the
`Production` GitHub Environment — only jobs that pass the approval gate can read them.

## Pipeline at a glance

```mermaid
flowchart TD
    A([Trigger: Run workflow]) --> B[plan<br/>resolve version]
    B --> G{{Production gate<br/>manual approval}}
    G -->|rejected| X([Run stops — nothing built])
    G -->|approved| D1[android-build<br/>AAB]
    G -->|approved| E1[ios-build<br/>IPA]
    G -->|approved| V[ios-prepare-version<br/>editable App Store version]
    D1 --> D2[android-upload<br/>Google Play]
    D2 --> D3[android-screenshots<br/>render + one upload per locale]
    E1 --> E2[ios-upload<br/>binary to App Store Connect]
    E2 --> E3[ios-submit<br/>listing + review submission]
    V -.->|never blocks| E3
    D2 --> F[finalize]
    E3 --> F
    F --> F1[Create release/X.Y.Z branch + version bump<br/>stable: folded notes, fragments removed]
    F1 --> F2[Open + squash-merge the merge-back PR into main]
    F2 --> F3([Publish GitHub Release X.Y.Z])
    F3 -.->|stable only, never blocks| S[site-release-notes<br/>notes to bibleplanner.app]
```

| Job | Runner | Gated | What it does |
|-----|--------|-------|--------------|
| `plan` | ubuntu | no | Resolves the version from the release notes' fragments, records the commit it read them from, and shows the version in the run summary |
| `android-build` | ubuntu | yes | Checks out the commit `plan` read, folds the release notes, builds the signed AAB and saves it as a build artifact |
| `android-upload` | ubuntu | yes | Folds the release notes and uploads the AAB to Google Play with its "What's new" |
| `android-screenshots` | ubuntu | yes | Calls the `store screenshots` workflow: one job renders the Play screenshots, then one job per locale uploads them |
| `ios-build` | macOS | yes | Checks out the commit `plan` read, folds the release notes, builds the signed IPA and saves it as a build artifact |
| `ios-upload` | macOS | yes | Uploads the IPA to App Store Connect — the binary only |
| `ios-prepare-version` | ubuntu | yes | Creates the editable App Store version next to `ios-build`, so App Store Connect has copied the previous version's screenshots into it long before `ios-submit`. Non-blocking |
| `ios-submit` | macOS | yes | Folds the release notes, updates the App Store listing and submits the uploaded build for review |
| `finalize` | ubuntu | no | Branch + version bump (for a stable version, with the folded notes and without the fragments it told), merge-back PR, GitHub Release |
| `site-release-notes` | ubuntu | yes | Sends a stable version's notes to the site through a pull request there. Nothing waits on it, and without its token it ends green with a notice ([below](#the-sites-release-notes)) |

## Retrying a failed run

**Re-run failed jobs** repeats whole jobs, never single steps, so every stage that can fail on
its own is a job of its own, and what one produces reaches the next as a build artifact. Retrying
picks up from the job that failed:

| What failed | What runs again | What does not |
|-------------|-----------------|---------------|
| `android-upload` | The upload | The AAB build |
| `ios-upload` | The binary upload | The IPA build |
| One locale's upload job of `android-screenshots` | That locale's screenshot upload | The render, and the other locales' uploads |
| `ios-submit` | The listing update and the review submission | The IPA build, the binary upload, the screenshots |

The jobs that depend on the retried one run again after it. Three of them are built for that:

- `ios-upload` looks the build up on App Store Connect first and skips the upload when it is
  already there, since App Store Connect refuses a build number it has already taken.
- `android-upload` does the same on Google Play, which refuses a versionCode it has already
  taken. When a release on the track that isn't a draft already carries the versionCode, the job
  only updates the listing copy. When the bundle is only in the Play library, it puts that bundle
  on the track with the release notes, without uploading it again. A lookup that fails falls
  back to the upload.
- `finalize` does nothing once the GitHub release is published, so a retry that comes after the
  release was tagged — a retried review submission, say — does not try to tag it a second time.

`site-release-notes` runs again after `finalize` too, and sends nothing the site already has; it can
also be run on its own ([The site's release notes](#the-sites-release-notes)).

A retried `android-build` or `ios-build` builds the commit `plan` read again, not `main` as it
is by then: a build that failed for something in the code needs the fix merged and a new run. The
other jobs check out `main`, so a lane fixed there (`fastlane/Fastfile`) reaches the retry.

The signed binaries are kept as artifacts for one day and the screenshots for seven, so a retry has
to happen within that window. After it, start a new run.

`finalize` runs only when `android-upload` and `ios-submit` both succeeded. The screenshot jobs
are the exception to everything above: they never hold a release, see
[Store listing screenshots](#store-listing-screenshots).

## Triggering a release

1. Nothing to prepare for the notes: every pull request with a change people notice left its
   fragment in `release-notes/unreleased/` (see [Release notes](#release-notes-whats-new)).
   `./scripts/suggest-version.sh` prints the version they lead to. What merges after `plan` ran
   waits for the next version, code and note alike: the builds check out the commit `plan` read.
2. Open **GitHub → Actions → release → Run workflow**.
3. Fill in the inputs (all optional):
   - **version** — leave blank to auto-resolve, or type an explicit `X.Y.Z`.
   - **platforms** — `all` (default, android + ios), `android` or `ios`.
   - **track** — Android Play Store track: `production` (default), `beta`, `alpha`, `internal`.
   - **complete_android_release** — `true` (default) rolls the Android release out; `false`
     uploads it to the track as a draft you release manually from the Play Console.
   - **submit_ios_for_review** — `true` (default) submits the iOS build for App Store review;
     `false` only uploads it to App Store Connect / TestFlight (use it for test runs).
   - **prerelease** — `false` (default). `true` ships a beta that never reaches the public:
     the version is named `X.Y.Z-beta-N`, Android goes to the Play **internal** track, iOS to
     TestFlight without review, and the GitHub Release is marked as a
     **pre-release**. `track` and `submit_ios_for_review` are ignored (forced to `internal` /
     off), and `platforms` must be `all`.

Alternatively, run `./scripts/release/release.sh` from the terminal — it asks for the same inputs
as a menu (with the same defaults) and prints the link to the dispatched run. For a full
production release on every platform with no prompts, run `./scripts/release/prod/release-prod-all.sh`;
for a pre-release beta with no prompts, run `./scripts/release/release-beta.sh`.
4. Click **Run workflow**.
5. The `plan` job runs and prints the resolved version in the run summary. The run then pauses
   on the **Production** environment.
6. Open the run, review the planned version, and **approve** (or **reject** and start over).
7. The build, upload and finalize steps run automatically.

### Example — full production release of 1.14.0

```text
version:                  (blank — auto-resolved to 1.14.0 from the release notes' fragments)
platforms:                all
track:                    production
complete_android_release: true
submit_ios_for_review:    true
```

### Example — safe test run (no production impact)

```text
version:                  (blank)
platforms:                all
track:                    internal
complete_android_release: false
submit_ios_for_review:    false
```

Android uploads to the internal testing track as a draft and iOS lands in App Store Connect /
TestFlight without being submitted for review. The `finalize` job only runs for
`platforms = all` **and** `track = production` (or a pre-release), so a test run creates
no tag, GitHub Release or merge-back PR.

### Example — pre-release beta of 2.4.0

```text
version:                  (blank — auto-resolved, becomes 2.4.0-beta-1)
platforms:                all
track:                    (ignored — forced to internal)
complete_android_release: true
submit_ios_for_review:    (ignored — forced off)
prerelease:               true
```

Unlike a test run, a pre-release **does** finalize: it tags `2.4.0-beta-N`, squash-merges a
versionCode-only bump back into `main` (the `versionName` in `version.xcconfig` stays at the
last stable until the real release) and publishes a GitHub Release marked as a **pre-release**.
The beta number `N` is computed automatically from the existing
`2.4.0-beta-*` tags. The `beta-N` suffix appears on the Android `versionName`, the tag and the
GitHub Release — Apple rejects suffixed version strings, so the iOS build keeps the plain
`X.Y.Z` and is distinguished in TestFlight by its build number (the `versionCode`). The store
"What's New" still comes from the plain `X.Y.Z` entry of the release notes, which a beta's jobs
fold from the fragments without committing it: the fragments stay in `main` until the stable
version.

## How the version is resolved

The `plan` job runs [`scripts/suggest-version.sh`](../scripts/suggest-version.sh), which picks
the version in this order:

```mermaid
flowchart TD
    A([Resolve version]) --> B{version input<br/>provided?}
    B -->|yes| C[Use the input]
    B -->|no| D{A new or improved note among<br/>the fragments of release-notes/unreleased?}
    D -->|yes| E[Minor bump of versionName in version.xcconfig]
    D -->|no: only fixed notes, or no fragment| F[Patch bump of versionName in version.xcconfig]
```

- The **`versionCode`** (Android) / **`CURRENT_PROJECT_VERSION`** (iOS) is always the current
  value **+ 1** — including for pre-releases, which is why each beta merges a versionCode-only
  bump back into `main`.
- The version comes from the notes, so the number and the "What's New" tell the same story:
  `versionName` in `version.xcconfig` is the last stable version, the fragments are what changed
  since it, and `betaOnly` notes don't count. See
  [The version a release gets](release-notes.md#the-version-a-release-gets).
- A major version is typed in the `version` input. The commits' prefixes are no longer read: a
  release with no fragment at all is a patch.
- `plan` also records the commit it read (`notes_ref`). The builds check it out and every later
  job folds its fragments, wherever `main` is by then.
- For a pre-release, the resolved `X.Y.Z` additionally gets a `-beta-N` suffix, where `N` is
  one past the highest existing `X.Y.Z-beta-*` tag.

## Release notes ("What's New")

Release notes are written by the pull requests, one **fragment** each in
`release-notes/unreleased/`, with a note's kind (`new`, `improved`, `fixed`), platforms and text in
`en`, `pt` and `es`. [release-notes.md](release-notes.md) has the format, which changes get one and
how a note is written; the `release-notes-updater` skill writes them, and the `translations`
workflow checks them (`node scripts/release/release-notes.mjs check`).

The apps, the stores and the GitHub release read three JSON files, keyed by version and grouped
into platform buckets:

```
feature/release_notes/src/commonMain/composeResources/files/release_notes/{en,pt,es}.json
```

```json
{
  "1.14.0": {
    "common": [
      "You can now change the app language from the 'More' screen."
    ],
    "android": [
      "Fixed content hidden behind the navigation bar."
    ],
    "ios": [
      "The tab bar now uses the system's own look."
    ]
  }
}
```

The buckets are `common`, `android`, `ios`, `desktop` (the Mac app) and `web`, all optional. Every
platform shows `common` followed by its own bucket, so a platform-specific note never reaches users
who can't see the change. In the app's release notes screen, a version with nothing for the current
platform is hidden.

Nobody edits those files for a new version. The release **folds** the fragments into them
(`node scripts/release/release-notes.mjs collect <version> --ref <commit>`), under the version's
plain `X.Y.Z` key, new notes first and fixes last:

- Every job that packs or reads the files folds first, in its own checkout: `android-build` and
  `ios-build` (the apps bundle them), `android-upload` and `ios-submit` (the stores' text) and
  `finalize` (the GitHub release). They all fold the fragments of the commit `plan` read, and the
  two builds check that commit out, so a pull request merged while the run waits for approval is
  in neither the build nor its notes; a test of the script fails when a job reads the notes without
  folding. The upload jobs and `finalize` check out `main`.
- A **stable** version leaves out the `betaOnly` notes. Its merge-back commits the folded files and
  removes from `release-notes/unreleased/` the fragments that commit had.
- A **pre-release** folds every note, and commits nothing of it: the fragments stay for the next
  beta and for the stable version.

[`scripts/check_release_notes.py`](../scripts/check_release_notes.py) runs in the `translations`
workflow and fails the PR when a bucket of the JSON files is unknown or empty, or when the three
languages disagree on versions, buckets or number of notes.

At release time the pipeline reads the entry for the version being shipped:

- **Google Play** — `common` + `android`, written as changelog files for every listing locale
  (`en-US`, `pt-BR`, `es-419`, `es-ES`, `es-US`).
- **App Store** — `common` + `ios`. The listing's locales are discovered at runtime via the App
  Store Connect API, and the notes are matched by language.
- **GitHub Release** — the English notes of every bucket, one section per platform
  ([`scripts/github_release_notes.py`](../scripts/github_release_notes.py)), above GitHub's
  generated list of pull requests.

If there is no fragment, and so no JSON entry for the version, the build still ships — the store
"What's New" is just left unchanged, and `ios-submit` leaves the build unsubmitted, since the App
Store refuses a review without one. If the entry exists but has nothing for a store's platform, that store gets a
generic "Bug fixes and performance improvements" instead, so the iOS submission for review isn't
held back by a release whose notes are all for other platforms.

## Store listing screenshots

A production release also refreshes Play's listing screenshots, through the `store screenshots`
workflow once the AAB is on the production track with a completed rollout. That job is
non-blocking, so a failure never holds the binary.

The App Store's are not part of the release: they are captured from the SwiftUI app on a Mac's
simulator, looked at, and uploaded by hand with `fastlane ios upload_screenshots` while the version
is editable (see [Store listing screenshots](store-listing-screenshots.md#how-they-reach-the-stores)).
`ios-prepare-version` creates the version right after the gate, and App Store Connect copies the
previous version's screenshots onto it, so `ios-submit` submits with those when nobody uploaded new
ones. To upload new ones, do it before `ios-submit` runs, or release with `submit_ios_for_review`
off. The `submit` lane leaves the build unsubmitted when a locale has no screenshots at all, which
Apple would refuse to review: upload that locale's, then submit from App Store Connect or re-run
`ios-submit`.

Play's uploads are one job per locale, run one after the other: each locale goes up on its own, so
a locale the store refused is the only one a retry sends again, and the ones already uploaded stay
where they landed. The order is forced by Play, which keeps a single edit active per app.
How the images are generated, edited and republished between releases is covered in
[Store listing screenshots](store-listing-screenshots.md).

## Play Data safety

The Play Data safety form is versioned too, in `fastlane/metadata/android/data_safety.csv`, the
Play Console's own export format (**App content › Data safety › Export to CSV**). After the AAB is
uploaded, `android-upload` runs `fastlane android upload_data_safety`, which posts the CSV through
the Google Play Developer API (`applications.dataSafety`) — on production releases only, never on
pre-releases or test tracks. To change the declarations, export the current CSV, edit it, and land
it here: the next production release sends it, and editing the console instead gets overwritten.

Not covered by any API, so still done by hand in the stores at release time: Play's **Ads**
declaration ("Contains ads", under App content) and the App Store's **App Privacy** labels (the
API key the pipeline uses cannot edit them).

### Foreground service declarations

Play's **Foreground service permissions** declaration (under App content) has no API either, and
every foreground service type needs its own entry. A build whose manifest adds a type, like
`mediaPlayback` in 2.12.0, fails `android-upload` with "You must let us know whether your app uses
any Foreground Service permissions". Play drops the whole upload, so the new type never reaches the
form, which only lists the types of bundles already on a release. To unlock it:

1. Download the `android-aab` artifact of the failed run and upload it under **Test and release ›
   Latest releases and bundles › Upload new version**. It goes into the library, not onto a track.
2. Create a draft release on the run's track with that bundle (**Add from library**) and save it.
   Its review step now reports the missing declaration; **Go to declaration** opens the form with
   the new type in it.
3. Pick the tasks and paste a link to a video of the feature using the service. A screen recording
   of the emulator, shared on Drive with anyone who has the link, will do. Save it.
4. **Re-run failed jobs** on the run. `android-upload` finds the bundle in the library and puts it
   on the track with the release notes, replacing the draft. It rolls the release out, or leaves
   it as a draft when the run had `complete_android_release` off. `finalize` tags the release after it.

A release finished in the Console instead is fine too. The re-run then finds it released, updates
only the listing copy, and lets `finalize` run.

## Approval gate

The `android` and `ios` jobs target the `Production` GitHub Environment, which has **required
reviewers**. The run pauses before those jobs until a reviewer approves it. Because `plan` has
already run, the reviewer can see the resolved version in the run summary before approving.

To use a different version than the one resolved, **reject** the run and start a new one with
the `version` input set.

## After a release

Once the store uploads succeed, `finalize`:

1. Creates the `release/X.Y.Z` branch with the version bump commit (Android, iOS and macOS —
   see [`scripts/bump-version.sh`](../scripts/bump-version.sh)). The same commit carries the
   version's notes, folded into the JSON files, and removes the fragments it told.
2. Opens a `chore: merge back X.Y.Z into main` pull request and squash-merges it into `main`. A pull
   request opened with `GITHUB_TOKEN` starts no workflow, so it reports the two checks `main`'s
   ruleset requires itself: `check-translations` after running the translation and release notes scripts, and
   `duplication`, running the copied-code check only when the bump commit touches what it scans.
3. Publishes a **GitHub Release** `X.Y.Z` with auto-generated notes.

Then, for a stable version, `site-release-notes` sends its notes to the site
([The site's release notes](#the-sites-release-notes)).

For a pre-release the branch is `release/X.Y.Z-beta-N`, the bump commit only advances the
`versionCode` (the fragments and the JSON files stay as they are), and the GitHub Release `X.Y.Z-beta-N` carries the **pre-release** badge. Pre-releases are never marked "Latest", so anything that consumes the latest
release (like `scripts/install-latest-release-android.sh`) keeps seeing the last stable.

## The site's release notes

The site, bibleplanner.app, publishes the feed the apps read a version's notes from. Its repository,
[`Quartel-Enterprise/bible-planner-landing-page`](https://github.com/Quartel-Enterprise/bible-planner-landing-page),
keeps one file per version and language ([release-notes.md](release-notes.md#the-site)), and deploys when its
`main` changes.

`site-release-notes`, the last job of a stable release, calls the
[`site release notes`](../.github/workflows/site-release-notes.yml) workflow once `finalize` tagged the version. It
checks the site out, writes the version's files from the fragments of the commit `plan` read
([`scripts/release/send-release-notes-to-site.sh`](../scripts/release/send-release-notes-to-site.sh)), runs the
site's own check, and opens and squash-merges a pull request there from `release-notes/X.Y.Z`. A pre-release sends
nothing.

The release never depends on it. By the time it runs the builds are in the stores, the version is tagged and the
merge-back is in `main`, and no job waits on it, so a failure only shows as a red job of a finished release.

The job runs in the `Production` environment, where its token is. While that environment has required reviewers
it asks for one more approval after `finalize`, and a run left waiting for it holds the `release` concurrency
group, so the next release queues behind it: approve it, or reject it and send the notes later
([Sending a version again](#sending-a-version-again)).

| What happened | What the job does |
| --- | --- |
| The `SITE_RELEASE_NOTES_TOKEN` secret is missing | Ends green, with a notice naming the secret. Nothing is sent |
| The token expired or was revoked | Fails, naming the secret. Any other failure of GitHub's API fails the job with GitHub's own words |
| The site has no `release-notes/` folder: its feed isn't merged yet | Ends green, with a notice. Nothing is sent; run the job again once the feed is there |
| The site already has the version, sent by an earlier run or written there by hand | Ends green, sends nothing |
| The version has no note | Ends green, sends nothing |
| The site's check refuses the files, or its pull request doesn't merge | Fails. Nothing is pushed before the check passes; a pull request left open is merged by the next run |

### Sending a version again

Any of these sends the notes of a version already released, and none sends what the site already has:

- **Re-run the job**: open the release's run and re-run `Site — release notes / Send`. GitHub allows it for 30
  days.
- **Run the workflow**: **Actions → site release notes → Run workflow** on `main`, with the version and the commit
  its plan read the notes from. The merge-back pull request of the version names that commit ("Its notes were read
  from …"):

  ```bash
  gh pr list --state merged --search "merge back 2.16.0 into main in:title" --json body --jq '.[0].body'
  ```

  ```bash
  gh workflow run site-release-notes.yml -f version=2.16.0 -f sha=<commit>
  ```

- **From a Mac**, signed in to the GitHub CLI as someone who can write to the site's repository, with a clone of
  the site. The script works on a branch `release-notes/X.Y.Z` cut from the site's `main`, and the clone ends on
  `main` once the pull request merges; it stays on that branch only when the script stops before merging:

  ```bash
  ./scripts/release/send-release-notes-to-site.sh 2.16.0 <commit> ../bible-planner-landing-page
  ```

To replace notes the site already has, edit its files there, in a pull request of the site. To have a version
written from the fragments again, delete its files there first.

### The site's token

`GITHUB_TOKEN` can't write to another repository, so the job pushes and merges with a token of its own, the
`SITE_RELEASE_NOTES_TOKEN` secret of the `Production` environment. To create it:

1. **GitHub → Settings → Developer settings → Personal access tokens → Fine-grained tokens → Generate new token**,
   as someone with write access to the site's repository.
2. **Resource owner**: `Quartel-Enterprise`. **Repository access**: only select repositories,
   `Quartel-Enterprise/bible-planner-landing-page`.
3. **Repository permissions**: **Contents**: Read and write (the branch's push), **Pull requests**: Read and write
   (opening and merging the pull request). Metadata: Read-only comes with them. Nothing else.
4. Save it as an environment secret, pasting the token when asked:

   ```bash
   gh secret set SITE_RELEASE_NOTES_TOKEN --env Production --repo Quartel-Enterprise/bible-planner-client
   ```

The secret can be created before the site has its feed: until then the job sends nothing and says so.

A fine-grained token expires, in a year at most when the organization caps it: note the date, and make it again
before then. With it expired the job fails naming the secret, the release itself is untouched, and running the job
again after renewing the secret sends the notes.

## If a store rejects the build

Apple/Google review is still a human gate and can reject a build. If that happens, fix the code
and ship it as the next version — the rejected version's GitHub Release/tag can simply be
deleted. The version code is already consumed, which is fine: version codes only need to keep
increasing.

## Manual version bump (local)

To bump versions outside the pipeline (Android, iOS and macOS at once):

```bash
./scripts/bump-version.sh 1.14.0 23
#                          │      └─ versionCode
#                          └──────── versionName
```

## Configuration reference

| Item | Value |
|------|-------|
| Workflow | `.github/workflows/release.yml` |
| Fastlane lanes | `fastlane/Fastfile` (`android build`, `upload`, `upload_screenshots`, `upload_data_safety`; `ios build`, `upload`, `upload_screenshots`, `finish_screenshots`, `submit`) |
| iOS certificates | fastlane match — private repo `bible-planner-certs` |
| Approval gate | `Production` GitHub Environment (required reviewers) |

All secrets are stored in the `Production` environment, never committed:

`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`,
`ANDROID_KEY_PASSWORD`, `PLAY_STORE_SERVICE_ACCOUNT_JSON`, `GOOGLE_SERVICES_JSON`,
`GOOGLE_SERVICE_INFO_PLIST`, `APP_STORE_CONNECT_API_KEY_ID`,
`APP_STORE_CONNECT_API_ISSUER_ID`, `APP_STORE_CONNECT_API_KEY_P8`, `MATCH_PASSWORD`,
`MATCH_SSH_PRIVATE_KEY`, `LOCAL_PROPERTIES`, and `SITE_RELEASE_NOTES_TOKEN`
([The site's token](#the-sites-token)), the only one a release works without.

`LOCAL_PROPERTIES` holds the contents of `local.properties` (minus `sdk.dir`) — the
build-time values consumed by BuildKonfig (Supabase, RevenueCat, donation addresses, the
GitHub token).
The workflow writes it to `local.properties` before building, since that file
is git-ignored and would otherwise be missing on the runner.
