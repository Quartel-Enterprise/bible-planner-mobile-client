# reader_more_options_opened

**Tier:** P2 | **Domain:** Reader

The reader's "More options" menu was opened.

## When it fires

Tap on the overflow button of the reader's top bar.

## Trigger source

`feature/read/.../presentation/model/ReadUiEvent.kt` — `ReadUiEvent.OnMoreOptionsClick`

## Parameters

None.

## Notes

- The iOS and Mac apps draw this menu with SwiftUI's native `Menu`, which doesn't report opening or closing, so they never send it; their choices still send [reader_more_option_selected](reader_more_option_selected.md).
- The choice made in the menu is [reader_more_option_selected](reader_more_option_selected.md); closing the menu without a choice sends nothing.
