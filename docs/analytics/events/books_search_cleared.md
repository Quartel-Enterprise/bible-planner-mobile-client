# books_search_cleared

**Tier:** P2 | **Domain:** Books

Captures the user tapping the clear (X) button on the Books search field.

## When it fires

User taps the clear button on the search field on the Books tab.

## Trigger source

`feature/books/.../BooksViewModel.kt` — `BooksUiEvent.OnClearSearch`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|

None.

## Notes

- Complements [books_search_used](books_search_used.md), which tracks entering a query.
- The SwiftUI Books tab on iOS clears the search with the search field's own clear and Cancel buttons, which send an empty `OnSearchQueryChange` instead, so iOS app versions from the SwiftUI Books tab on never send it.
