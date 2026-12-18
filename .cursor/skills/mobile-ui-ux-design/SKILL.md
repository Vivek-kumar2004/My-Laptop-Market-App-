---
name: mobile-ui-ux-design
description: Design and refine My Laptop Market mobile screens. Use when changing Compose UI, navigation chrome, marketplace cards, forms, or when the user asks for a mobile UI/UX upgrade.
---

# Mobile UI/UX design

## Purpose
Keep the vendor apps calm, compact, and trade-floor clear. Operate mode: scanability and native conventions beat decoration.

## Activation
Use for any My Laptop Market Android or iOS screen, component, spacing, or flow change.

## Principles
- Brand blue `#0767D8`, quiet chrome, real listing photos.
- Spacing scale: 4, 8, 12, 16, 20, 24, 32.
- One job per screen region. No redundant headings.
- Preserve existing business flows, accounts, and APIs.

## Framework
Kotlin Multiplatform Compose in `composeApp/`. Production UI is `designpreview/`. Share logic; adapt presentation with `ui/adaptive` and `ui/theme/MlmTokens.kt`.

## Components
Prefer `AdaptiveScaffold`, `AdaptiveAppBar`, `AdaptiveBottomNavigation`, `AdaptiveProductCard`, `AdaptiveSearchBar`, `AdaptiveButton`.

## Avoid
Purple accents, glass product cards, oversized empty space, fake data, website edits, two separate apps.

## Accessibility
48dp Android / 44pt iOS targets. Labels on icon buttons. Hindi and English. Respect font scaling.

## Performance
Lazy lists/grids, Coil cache already configured, avoid extra catalog reloads on tab switches.

## Testing
Check overflow, back stack, empty/error/loading, English/Hindi, phone and tablet widths.

## References
- PRODUCT.md, DESIGN.md
- https://m3.material.io/
- https://developer.apple.com/design/human-interface-guidelines/
