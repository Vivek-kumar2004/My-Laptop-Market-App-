---
name: android-material-design-3
description: Apply Material Design 3 and Material 3 Expressive patterns on Android. Use when changing Android navigation bars, chips, sheets, ripples, edge-to-edge layout, or predictive back.
---

# Android Material Design 3

## Purpose
Make the Android vendor app feel like a modern Material app while keeping the My Laptop Market blue brand.

## Activation
Android chrome, navigation bar, chips, sheets, dialogs, insets, or motion.

## Principles
- Navigation bar: 3–5 destinations, icon plus label, active indicator.
- Material 3 Expressive flexible/short bar is preferred when the Compose Material3 version in this repo actually provides it. Do not bump Compose solely for a visual API.
- Edge-to-edge with system insets. 48dp targets. Native ripple.
- Filter chips, Material search, pull to refresh, predictive back where the Activity already supports it.

## Framework
Compose Material3 in `composeApp`. Production shell is `MainActivity` with `enableEdgeToEdge()`.

## Components
`AdaptiveBottomNavigation` uses Material `NavigationBar` on Android. Chips for categories and filters.

## Avoid
iOS glass tab bars on Android, unlabeled icons, content under the system bars, heavy shadows.

## Accessibility
TalkBack labels, 48dp hits, contrast on brand blue.

## Performance
Keep the bar simple on budget phones. No extra blur.

## Testing
Small phone, gesture nav, large font, dark theme if enabled.

## References
- https://m3.material.io/components/navigation-bar/guidelines
- https://developer.android.com/develop/ui/compose/system/predictive-back
- https://developer.android.com/develop/ui/compose/system/insets
