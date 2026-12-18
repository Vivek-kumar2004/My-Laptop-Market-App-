---
name: accessibility
description: Keep the vendor apps usable with TalkBack, VoiceOver, large text, Hindi, and contrast needs. Use when adding controls, labels, colours, or motion.
---

# Accessibility

## Purpose
Every dealer can browse, message, and list stock with assistive tech.

## Activation
Any interactive UI, colour, type, or motion change.

## Requirements
- Android 48dp, iOS 44pt.
- contentDescription on icon-only controls.
- English and Hindi.
- Support font scaling; no clipped two-line labels without ellipsis.
- Contrast 4.5:1 body text.
- Reduced motion and reduced transparency fallbacks.

## Framework
Compose semantics, Material/iOS labels.

## Avoid
Colour-only verification, unlabeled hearts, tiny 22dp hit targets without padding.

## Testing
Large font, Hindi tab labels, TalkBack/VoiceOver names.

## References
- https://developer.apple.com/design/human-interface-guidelines/accessibility
- https://developer.android.com/guide/topics/ui/accessibility
