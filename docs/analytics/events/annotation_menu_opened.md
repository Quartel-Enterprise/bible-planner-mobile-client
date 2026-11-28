# annotation_menu_opened

**Tier:** P2 | **Domain:** Verse annotations

The overflow menu of an annotation row was opened.

## When it fires

The user taps the ⋮ button of a row.

## Trigger source

`feature/verse/annotations/.../presentation/viewmodel/AnnotationsViewModel.kt` — `AnnotationsUiEvent.OnItemMenuClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|

None.

## Notes

- The iOS app draws this menu with SwiftUI's native `Menu`, which doesn't report opening or closing, so iOS app versions from the SwiftUI annotations screen on never send it.
