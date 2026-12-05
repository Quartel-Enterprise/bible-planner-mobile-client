# reader_side_panel_selected

**Tier:** P2 | **Domain:** Reader

The person chose what the panel beside the reader shows on a wide window: the chapter study or the listening player.

## When it fires

Tap on Study or Listen in the selector at the top of the reader's side panel.

## Trigger source

`feature/read/.../presentation/listening/ReadListeningViewModel.kt` — `OnSidePanelSelect`.

## Parameters

| Name | Type | Example | Description |
|------|------|---------|-------------|
| `panel` | string | `listen` | What the panel now shows: `study` (the chapter study) \| `listen` (the listening player) |

## Notes

- The panel also turns to the player by itself when listening starts beside it, or when the mini player is tapped
  there. That change is not a selection and sends no event of its own: `chapter_listening_entry_clicked` and
  `chapter_listening_player_opened` already cover those taps (see their notes).
