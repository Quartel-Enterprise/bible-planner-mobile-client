# book_unmark_all_confirmation_dismissed

**Tier:** P2 | **Domain:** Reading

The question about marking every chapter of a finished book as unread was closed without unmarking.

## When it fires

User cancels the confirmation, or closes it another way (back, tap outside, Escape), while it is showing. On the web, a screen opened over the book closes it too and sends this event.

## Trigger source

`feature/book_details/src/commonMain/kotlin/com/quare/bibleplanner/feature/bookdetails/presentation/viewmodel/BookDetailsViewModel.kt` — `BookDetailsUiEvent.OnUnmarkAllDismiss`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `book_id` | string | `gen` | Book the question was about, lowercased `BookId` |

## Notes

- Not sent when the question closes because the user confirmed, or because the book stopped being finished (a sync unmarked a chapter).
- Follows [book_unmark_all_confirmation_shown](book_unmark_all_confirmation_shown.md); same platform coverage.
