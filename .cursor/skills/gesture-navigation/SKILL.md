---
name: gesture-navigation
description: Keep back, swipe, and tab gestures predictable. Use when changing navigation stacks, iOS swipe-back, Android predictive back, or Shorts paging.
---

# Gesture navigation

## Purpose
Back always returns to the previous dealer task, never a removed Home screen.

## Activation
Back handlers, tab roots, sheets, Shorts pager, iOS edge swipe.

## Principles
Android system back pops the stack or closes the menu. iOS uses back chevron and edge swipe. Tab roots do not exit the app unexpectedly. Sheets dismiss interactively on iOS.

## Framework
`PreviewBackHandler`. iOS currently has no system back key; add edge swipe in Compose if native nav is not used.

## Avoid
Back returning to Home. Swallowing back on forms with unsaved data without a prompt when data would be lost.

## Testing
Market detail back, Messages thread back, Sell back, menu back.

## References
- https://developer.android.com/guide/navigation/custom-back/predictive-back-gesture
- https://developer.apple.com/design/human-interface-guidelines/gestures
