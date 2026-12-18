---
name: responsive-layouts
description: Adapt marketplace layouts for phones, tablets, and large text. Use when changing grids, navigation rails, or width-dependent chrome.
---

# Responsive layouts

## Purpose
Phones stay two-column. Tablets use width, not stretched cards.

## Activation
Grids, tab bars, headers, forms on wide screens.

## Principles
Breakpoints by width: compact <600, medium 600–839, expanded ≥840. Tablet grids 3–4 columns. Optional navigation rail on expanded Android. iPad can keep a tab bar or sidebar.

## Framework
`BoxWithConstraints` or window size. Do not check device names.

## Avoid
Fixed 2 columns on iPad, horizontal overflow of chips without scroll.

## Accessibility
Large text may drop to one column if cards clip.

## Testing
360dp, 411dp, 800dp widths.

## References
- https://m3.material.io/foundations/layout/applying-layout/window-size-classes
- https://developer.apple.com/design/human-interface-guidelines/layout
