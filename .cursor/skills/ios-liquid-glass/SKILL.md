---
name: ios-liquid-glass
description: Adopt iOS Liquid Glass only through native system chrome. Use when implementing iOS tab bars, toolbars, or translucent navigation, or when tempted to fake glass in Compose.
---

# iOS Liquid Glass

## Purpose
Use Apple's Liquid Glass for navigation and controls on supported iOS versions, with readable fallbacks.

## Activation
iOS tab bar, toolbar, or glass-control work.

## Principles
- Liquid Glass belongs on the navigation layer, not product cards.
- Regular glass for text-heavy chrome; clear glass only over rich media, with dimming if needed.
- Respect Reduce Transparency, Reduce Motion, Increase Contrast.
- Older iOS keeps an opaque or standard material bar.

## Framework
Official path: native `UITabBar` / SwiftUI `TabView` with Xcode 26+ / iOS 26 SDK. Compose content can sit under a native bar. Do not add unverified glass libraries without approval.

## Components
Native tab bar host in `iosMain`. Compose fallback bar on older iOS.

## Avoid
Glass on every card, stacked blurs, low-contrast labels, simulated blur marketed as Liquid Glass.

## Accessibility
If transparency is reduced, use a solid bar with 4.5:1 label contrast.

## Performance
One glass layer. No per-card backdrop capture.

## Testing
iOS 26 simulator if available, older fallback, dark mode, Reduce Transparency.

## References
- https://developer.apple.com/documentation/technologyoverviews/adopting-liquid-glass
- https://kotlinlang.org/docs/multiplatform/ios-liquid-glass.html
- https://developer.apple.com/design/human-interface-guidelines/materials
