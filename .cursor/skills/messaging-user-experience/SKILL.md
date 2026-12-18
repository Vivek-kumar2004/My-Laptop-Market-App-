---
name: messaging-user-experience
description: Improve dealer conversation lists and chat. Use when changing Messages, bubbles, drafts, unread badges, or enquiry context.
---

# Messaging user experience

## Purpose
Dealers reply quickly and never lose a draft.

## Activation
Messages tab, thread, unread badge, mute/block.

## Principles
Avatar, name, preview, time, unread. Search conversations. Scroll to latest. Keep drafts per contact. No fake online or read receipts.

## Framework
`MessagesScreen`, `ApiMessageRepository`, `VendorPushEvents.viewingContactId`.

## Avoid
Clearing drafts on rotate, notifying the open thread, wrapping Messages onto two lines in the tab bar.

## Accessibility
Unread count in the row description.

## Performance
Do not refetch the catalog to open chat.

## Testing
List, thread, send fail keeps text, badge 99+.

## References
- Existing messages API
