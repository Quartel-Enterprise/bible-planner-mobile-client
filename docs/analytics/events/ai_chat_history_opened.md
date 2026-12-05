# ai_chat_history_opened

**Tier:** P2 | **Domain:** AiChat

Opens of the conversation history drawer, with how many conversations the user has — a proxy for chat retention.

## When it fires

The user taps the history icon in the chat app bar.

## Trigger source

`feature/chat/.../presentation/viewmodel/ChatViewModel.kt` — `ChatUiEvent.OnHistoryClick`

## Parameters

| Name | Type | Example | Description |
|---|---|---|---|
| `count` | int | `7` | Conversations the user currently has |

## Notes

- The list is refreshed from the server on open, so `count` is the value known at tap time (before the refresh lands).
- A wide layout that keeps the conversations in a fixed pane beside the thread (Android from 840 dp, iPadOS and macOS
  from 840 points) has no history icon, so it never sends this event and the pane isn't refreshed from the server on
  open: opens of the history on wide screens are missing from this count.
