# book_unmark_all_confirmation_shown

**Tier:** P2 | **Domain:** Reading

The book details screen asked whether to mark every chapter of a finished book as unread.

## When it fires

User taps the mark-all-chapters toggle on the book details screen while every chapter is read. The book is not changed yet.

## Trigger source

`feature/book_details/src/commonMain/kotlin/com/quare/bibleplanner/feature/bookdetails/presentation/viewmodel/BookDetailsViewModel.kt` — `BookDetailsUiEvent.OnToggleAllChapters`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `gen` | Book the question is about, lowercased `BookId` |

## Notes

- Followed by [book_read_toggled](book_read_toggled.md) with `is_read=false` when the user confirms, or by [book_unmark_all_confirmation_dismissed](book_unmark_all_confirmation_dismissed.md) when they cancel.
- Sent only by the platforms that show the question from the shared state (Android and the web today). iOS and macOS still ask by themselves and send only the confirmed [book_read_toggled](book_read_toggled.md).
