---
name: adaptive-platform-design
description: Share My Laptop Market logic while adapting Android and iOS presentation. Use when adding adaptive components, platform navigation, or tablet layouts.
---

# Adaptive platform design

## Purpose
One codebase, two native-feeling presentations.

## Activation
Any shared UI that appears on both Android and iOS, or tablet/phone layout changes.

## Share
Auth, APIs, models, state, validation, brand, destinations, notifications, localisation.

## Adapt
Navigation chrome, back gesture, sheets vs action sheets, switches, search, haptics, type ramp.

## Framework
`expect`/`actual` for platform chrome. Common adaptive wrappers in `ui/adaptive`. Do not fork the app.

## Components
AdaptiveScaffold, AdaptiveAppBar, AdaptiveBottomNavigation, AdaptiveButton, AdaptiveSearchBar, AdaptiveDialog, AdaptiveBottomSheet, AdaptiveTextField, AdaptiveSwitch, AdaptiveLoadingIndicator, AdaptiveDatePicker, AdaptiveContextMenu, AdaptiveProductCard, AdaptiveNotificationBadge, AdaptivePageTransition.

## Avoid
Pixel-copying iOS onto Android or Material onto iPhone. Device-model checks; use width breakpoints.

## Accessibility
Platform target sizes and screen readers.

## Performance
Do not duplicate catalog fetches per platform.

## Testing
Phone and tablet widths on both platforms.

## References
- https://kotlinlang.org/docs/multiplatform/compose-multiplatform-ios-layout.html
- DESIGN.md platform notes
