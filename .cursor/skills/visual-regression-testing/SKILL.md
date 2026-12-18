---
name: visual-regression-testing
description: Capture and compare important vendor screens after UI changes. Use when verifying Market, Messages, Shorts, Profile, or navigation chrome.
---

# Visual regression testing

## Purpose
Catch overflow, clipped tabs, and spacing regressions.

## Activation
After UI changes, before claiming a screen is done.

## Method
Prefer emulator/simulator screenshots of Market, Messages, Shorts, Profile, Sell. Compare before/after when a prior capture exists. If no device is available, say so and use compile plus unit tests only.

## Avoid
Declaring visual success from code review alone.

## Checklist
Overflow, clipped Hindi labels, badge alignment, safe areas, keyboard, glass contrast.

## References
- Existing Compose preview/screenshot tooling if present
