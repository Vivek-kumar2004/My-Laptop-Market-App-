---
name: social-video-experience
description: Maintain immersive dealer Shorts playback. Use when changing the Shorts feed, overlays, preload, mute, or share actions.
---

# Social video experience

## Purpose
Full-screen vertical dealer Shorts with one video playing at a time.

## Activation
`VideosScreen`, short player, overlays, add-short sheet.

## Principles
Only real uploaded videos. Tap pause. Mute. Message, save, share, dealer profile. Contrast behind controls. Pause when leaving the page.

## Framework
Existing `GalleryShortPlayer` and `VerticalPager`.

## Avoid
Autoplaying multiple players, fake shorts, low-contrast white icons on bright frames.

## Accessibility
Play/pause and mute labels. Do not rely on colour alone.

## Performance
Release players off-screen. Preload only neighbours.

## Testing
Swipe, pause, background, add short.

## References
- Existing Shorts implementation in PreviewScreens.kt
