# reader_focus_aid_changed

**Tier:** P2 | **Domain:** Reader

The reading ruler or the focused-verse dimming was turned on or off. They are mutually exclusive, so one event with a `focus_aid` value describes all three states.

## When it fires

The user flips either switch in the appearance sheet, chooses Reading ruler in the reader's "More options" menu, or dismisses the ruler with the close button on the ruler band itself.

## Trigger source

`feature/read/.../presentation/appearance/ReaderAppearanceViewModel.kt` — `ReaderAppearanceUiEvent.OnFocusAidChange`

`feature/read/.../presentation/moreoptions/ReadMoreOptionsHandler.kt` — `ReadUiEvent.OnRulerDismissClick`

`feature/read/.../presentation/moreoptions/ReadMoreOptionsHandler.kt` — `ReadUiEvent.OnMoreOptionSelect`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `focus_aid` | string | `ruler` | `ruler`, `focused_verse` or `none` |
| `source` | string | `appearance_sheet` | Where the change came from: `appearance_sheet`, `ruler` or `more_options` |

## Notes

- `source=ruler` is the in-place dismissal, `source=appearance_sheet` and `source=more_options` the deliberate setting changes; a high share of the former means the ruler is being turned on by accident.
- `source=more_options` is preceded by [reader_more_option_selected](reader_more_option_selected.md) with `option=reading_ruler`.
- The focused-verse option is only offered on wide windows, where there is a pointer to follow.
