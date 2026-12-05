# bible_version_manage_clicked

**Tier:** P2 | **Domain:** BibleVersions

Captures the user opening Bible version management from the Read screen. Shows how often the version selector is reached from within an active reading session, as opposed to from Settings.

## When it fires

The user taps the Bible version chip on the Read screen, or chooses Manage Bible Versions in the reader's "More options" menu, opening the Bible version selector.

## Trigger source

`feature/read/.../presentation/model/ReadUiEvent.kt` — `ReadUiEvent.ManageBibleVersions`

`feature/read/.../presentation/moreoptions/ReadMoreOptionsHandler.kt` — `ReadUiEvent.OnMoreOptionSelect`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `source` | string | `read_screen` | Surface the manage action was triggered from: `read_screen` (the version chip, or the Manage Bible Versions button of the chapter-not-found error) or `more_options` (the reader's menu) |

## Notes

- The resulting selector screen's own impression is covered by `screen_view` (`screen_name=bible_version_selector`); this event captures the entry point instead.
