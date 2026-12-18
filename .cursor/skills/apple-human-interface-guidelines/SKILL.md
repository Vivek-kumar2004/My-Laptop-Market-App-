---
name: apple-human-interface-guidelines
description: Apply Apple Human Interface Guidelines to the iOS vendor app. Use when changing iOS navigation, tab bars, sheets, typography, safe areas, or iPhone/iPad layout.
---

# Apple Human Interface Guidelines

## Purpose
Make the iPhone and iPad app feel native while sharing Compose business logic.

## Activation
Any iOS presentation, gesture, sheet, tab bar, or safe-area change.

## Principles
- Tab bar for top-level destinations only. Keep labels.
- Content stays readable; navigation floats above it.
- Honor safe areas, keyboard, Dynamic Type, Reduce Motion, Reduce Transparency, Increase Contrast.
- Minimum 44pt targets. Prefer SF Symbols when using native controls.

## Framework
Compose Multiplatform cannot draw native Liquid Glass by itself. Native tab/navigation chrome must come from UIKit/SwiftUI. Keep min iOS at the current deployment target.

## Components
iOS tab bar, back chevron plus edge swipe, action sheets, system search, system switches.

## Avoid
Material ripples as the only iOS feedback, hiding the tab bar on root tabs, claiming a Compose blur is Liquid Glass, raising the minimum iOS version without approval.

## Accessibility
VoiceOver labels, Dynamic Type, sufficient contrast on photos and video.

## Performance
Do not stack multiple translucent layers. Pause off-screen video.

## Testing
iPhone compact, iPad regular width, light/dark, Reduce Transparency fallback.

## References
- https://developer.apple.com/design/human-interface-guidelines/tab-bars
- https://developer.apple.com/design/human-interface-guidelines/materials
- https://developer.apple.com/documentation/technologyoverviews/adopting-liquid-glass
