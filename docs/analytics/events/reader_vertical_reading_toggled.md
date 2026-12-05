# reader_vertical_reading_toggled

**Tier:** P2 | **Domain:** Reader

Continuous reading — appending the next chapter to the same scroll — was turned on or off.

## When it fires

The user flips the Vertical reading switch in the appearance sheet, or chooses Vertical reading in the reader's "More options" menu.

## Trigger source

`feature/read/.../presentation/appearance/ReaderAppearanceViewModel.kt` — `ReaderAppearanceUiEvent.OnVerticalReadingChange`

`feature/read/.../presentation/moreoptions/ReadMoreOptionsHandler.kt` — `ReadUiEvent.OnMoreOptionSelect`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `is_enabled` | string | `"true"` | The state the setting was moved to |
| `source` | string | `more_options` | `appearance_sheet` or `more_options`. Absent in app versions from before the menu existed, where only the sheet sent the event |

## Notes

- While on, the reader loads two chapters at once, so [chapter_read_toggled](chapter_read_toggled.md) can arrive for either of them.
