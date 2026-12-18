---
name: mobile-performance
description: Keep marketplace scrolling, images, video, and startup efficient. Use when changing lists, image loading, API refresh, or video lifecycle.
---

# Mobile performance

## Purpose
Smooth grids and Shorts on budget Android phones and older iPhones.

## Activation
Catalog load, grids, images, video, tab switches, search.

## Principles
Lazy lists, stable keys, Coil memory/disk cache, debounce search, cancel stale requests, one video player, no catalog reload on every tab.

## Framework
Existing Coil disk cache in `DesignPreviewApp`. `store.reload` only when data must refresh.

## Avoid
Reporting speedups without measurements. Loading full-size images into tiny cards when a smaller URL exists.

## Testing
Measure only what you ran: build time, APK size, or profiler output. Say when a device was unavailable.

## References
- https://coil-kt.github.io/coil/
- https://developer.android.com/topic/performance
