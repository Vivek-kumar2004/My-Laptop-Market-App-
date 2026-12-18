---
name: microinteractions
description: Add small feedback for save, send, filter, and upload actions. Use when a control needs confirmation without a blocking dialog.
---

# Microinteractions

## Purpose
Dealers should feel save, send, and upload succeed immediately.

## Activation
Wishlist, chips, send message, upload, verification badge, pull to refresh.

## Principles
Haptic tick on selection where the platform allows. Toast or inline state, not extra confirms. Wishlist fills immediately and persists.

## Framework
Existing `store.show` toasts. Add haptic actuals. Keep optimistic UI only when rollback is possible.

## Avoid
Fake delivery ticks, fake online dots, confirmation dialogs for reversible saves.

## Accessibility
State change announced by label/content description.

## Performance
No extra network for the animation.

## Testing
Save/unsave, send failure keeps draft, upload failure keeps form.

## References
- DESIGN.md motion
