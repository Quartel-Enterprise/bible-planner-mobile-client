# annotation_menu_dismissed

**Tier:** P2 | **Domain:** Verse annotations

The overflow menu of an annotation row closed.

## When it fires

The dropdown's `onDismissRequest` fires.

## Trigger source

`feature/verse/annotations/.../presentation/viewmodel/AnnotationsViewModel.kt` — `AnnotationsUiEvent.OnItemMenuDismiss`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|

None.

## Notes

- Generic dismiss callback: treat volumes directionally.
- The iOS app draws this menu with SwiftUI's native `Menu`, which doesn't report opening or closing, so iOS app versions from the SwiftUI annotations screen on never send it.
