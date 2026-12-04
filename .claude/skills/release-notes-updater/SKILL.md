---
name: release-notes-updater
description: "Write the release notes of a change people notice as a fragment, release-notes/unreleased/<branch-description>.json, with a user-friendly note in en, pt and es. Use whenever a change is user-facing, or when asked to add, update or fix release notes."
---

# Release Notes Updater

This skill writes the release notes of the current change as a **fragment**: one file per pull request in
`release-notes/unreleased/`, which the release folds into the app's bundled notes, the stores' "What's New" and the
GitHub release. [docs/release-notes.md](../../../docs/release-notes.md) has the format and the rules: read it in full
the first time.

Never edit `feature/release_notes/src/commonMain/composeResources/files/release_notes/{en,pt,es}.json` to add a
note. The release writes those files; a pull request that edits them conflicts with every other one.

The notes are shown to the people who use the app. They need to be clear and friendly: no jargon, written for
someone who uses the app and knows nothing about software.

## Step-by-step workflow

### 1. Decide whether the change gets a fragment

| The change | The fragment |
|---|---|
| The app does something it couldn't (usually a `feature` branch) | A `new` note |
| Something it already did works or looks better (usually `enhancement`) | An `improved` note |
| Something a person could see going wrong is fixed (usually `fix`) | A `fixed` note |
| A refactor, tests, the build, CI, docs, skills, a dependency bump with no visible effect, code no screen reaches yet | None: stop here |

Go by what the person sees, not by the branch type: a `fix` of a crash nobody could reach has no note, and a `chore`
that makes the app open faster has an `improved` one. The kind matters beyond the wording: the release takes its
version number from the kinds (only `fixed` notes make a patch, a `new` or `improved` one makes a minor), so don't
call a fix an improvement to make it sound better.

### 2. Find out what changed

If the caller (usually `create-pr`) or the conversation already described the change, use that. Otherwise:

```bash
git log origin/main..HEAD --oneline
git diff origin/main...HEAD --stat
git diff HEAD --stat
```

Ask the user only when there is nothing to read or it is too ambiguous to tell what changed for the person:

> "What changed in this version? Describe it simply, as you would explain it to someone who just uses the app."

### 3. Pick the platforms of each note

`platforms` is `["all"]`, or some of `android`, `ios`, `mac`, `web`, in that order (never all four, which is
`["all"]`). The platforms whose UI the change reaches:

- **`all`**, the default: shared ViewModels, use cases and repositories, backend and sync changes, anything every
  platform ships. Changes tied to screen size (tablets, landscape, large screens) are for all too.
- **`android`**: code only in `android/`, `androidApp/`, `androidMain`, or Android-only services (Google Play in-app
  review and updates, Credential Manager, dynamic colors, themed icons).
- **`ios`**: code only in `iosApp/iosApp/`, `iosMain`, or iOS-only UI (Dynamic Island, Live Activities, widgets).
- **`mac`**: code only in `iosApp/macosApp/` or `macosMain` (windows, menus, mouse and keyboard behavior).
- **`web`**: code only in `web/`, `webApp/` or `wasmJsMain`.

The changed paths are the strongest hint. A SwiftUI change both Apple apps draw is `["ios", "mac"]`. When two
platforms need different words, write two notes, one per platform. If you can't tell which platforms a
platform-specific change reaches, ask the user instead of defaulting to `all`.

### 4. Write the notes in three languages

- **No jargon**: "search bar", not "SearchBar component"; "fixed a problem", not "null pointer exception".
- **One sentence per change**, from the person's side: "You can now…", "Fixed a problem that…".
- **Screens and buttons as the app names them** in that language: take the words from the app's strings, not from a
  translation of the English note.
- **No platform prefix**: a note for one platform is only shown there, so no "On Android," at the start. A
  platform's name stays only when it narrows the note further ("On iPhone in landscape,").
- **OS versions age**: write a floor ("on iOS 26 or later"), never a single version, and don't call an OS feature
  "new".
- **Plain text**: no Markdown, no HTML, one line.

Write each note in `en`, `pt` (Portuguese, Brazil) and `es` (Spanish, Latin America), each for its reader rather
than word for word. Read the newest entries of the bundled `en.json`, `pt.json` and `es.json` to match their tone.

Add `"betaOnly": true` to a note about something no stable version has: the fix of a bug that a pull request merged
after the last stable tag introduced (`git tag --list | grep -v beta | sort -V | tail -1` is the last stable
version; `git log <tag>..origin/main -- <file>` shows whether the broken code is newer than it).

### 5. Write the fragment

`release-notes/unreleased/<short-description>.json`, named after the branch's description
(`fix/whitespace-below-search-bar` writes `whitespace-below-search-bar.json`): lowercase letters, digits and
hyphens.

```json
{
  "notes": [
    {
      "kind": "fixed",
      "platforms": ["all"],
      "text": {
        "en": "Fixed extra whitespace that appeared below the search bar on the Books screen.",
        "pt": "Corrigimos um espaço em branco que aparecia abaixo da barra de busca na tela Livros.",
        "es": "Corregimos un espacio en blanco que aparecía debajo de la barra de búsqueda en la pantalla Libros."
      }
    }
  ]
}
```

If this branch already wrote its fragment (`git diff --name-only --diff-filter=A origin/main...HEAD -- release-notes/unreleased/`
lists it, or it is still uncommitted), add the note to it, after the ones it has, rather than writing a second file.
A file of that name that `main` already has is another pull request's, not yet released: never touch it, and name
yours with a suffix instead (`whitespace-below-search-bar-2.json`).

### 6. Check it

```bash
node scripts/release/release-notes.mjs check
```

Fix what it reports, then tell the user briefly which notes were written, their kind and their platforms.
`node scripts/release/release-notes.mjs next-version` prints the version the notes now lead to.

## Example transformations

| Developer says (raw) | Kind, platforms | The English note |
|---|---|---|
| "removed extra whitespace below the search bar on the books screen" | `fixed`, `all` | "Fixed extra whitespace that appeared below the search bar on the Books screen." |
| "added download progress notifications for bible versions" | `new`, `all` | "You now receive notifications about the download progress of Bible versions." |
| "reorganized the Profile screen" | `improved`, `all` | "The Profile screen has been reorganized to be easier to use." |
| "fix null pointer on offline mode" | `fixed`, `all` | "Fixed a problem that could close the app when it was used without an internet connection." |
| "dynamic colors off by default (androidMain)" | `improved`, `android` | "Dynamic colors, which tint the app with the colors of your wallpaper, now come turned off." |
| "SwiftUI accent color from the logo" | `improved`, `ios` + `mac` | "The app now uses the logo's blue as its accent color." |
| "migrated ViewModel from LiveData to StateFlow" | none | *(no fragment: nobody would notice)* |

## Edge cases

- Several changes in one pull request: one note per change, all in the branch's one fragment.
- A released version's notes are wrong (a typo in the app): that is the one case for editing the bundled JSON files,
  the same entry in the three of them, then `python3 scripts/check_release_notes.py`.
- The user says which version this goes into: the version isn't written anywhere in a fragment. It comes from the
  notes' kinds, or is typed when dispatching the release.
