---
name: mobile-motion-design
description: Add brief, platform-native motion to the vendor apps. Use when animating tabs, headers, search, sheets, or page transitions.
---

# Mobile motion design

## Purpose
Motion should confirm an action, not delay it.

## Activation
Tab changes, collapsing headers, search expand, sheets, pull to refresh.

## Principles
- 150–280ms. Android: fade-through or shared axis. iOS: spring, interactive dismiss.
- Respect reduced motion: snap instead of slide.
- One authored moment per interaction.

## Framework
Compose `Animatable`, `tween`, `spring`. Gate with platform reduced-motion actuals when available.

## Avoid
Long tab slides, bounce on every card, animations that block input.

## Accessibility
Reduced motion turns transitions into cuts.

## Performance
Animate transform/opacity. Do not animate layout of the whole grid.

## Testing
Tab switch, back, reduced motion.

## References
- https://m3.material.io/styles/motion
- https://developer.apple.com/design/human-interface-guidelines/motion
