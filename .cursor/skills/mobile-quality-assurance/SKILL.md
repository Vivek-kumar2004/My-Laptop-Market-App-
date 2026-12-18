---
name: mobile-quality-assurance
description: Verify Android and iOS vendor app changes before release. Use when testing navigation, forms, notifications, builds, or preparing an APK.
---

# Mobile quality assurance

## Purpose
Ship only after tests and a signed Android APK when requested.

## Activation
End of a mobile change, APK request, or regression check.

## Run
Unit tests, Kotlin compile, signed `assembleStoreRelease` when an APK is requested. Do not build AAB or iOS archive unless asked. Do not upload stores. Do not deploy backend without approval.

## Distinguish
Tested vs untested. Device missing vs passed.

## Preserve
Package `com.mylaptopmarket`, bundle `com.mylaptopmarket.app`, signing, version 1.1.21 if unpublished.

## References
- app/build.gradle.kts
- github-sync rule
