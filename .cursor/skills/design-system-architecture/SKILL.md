---
name: design-system-architecture
description: Maintain the My Laptop Market design tokens and reusable components. Use when adding colours, spacing, type, radii, or shared UI primitives.
---

# Design system architecture

## Purpose
One token source for brand, spacing, type, motion, and status.

## Activation
New components, hardcoded colours, spacing drift, or theme work.

## Tokens
Primary `#0767D8`, surfaces, ink, muted, line, success, warning, error, verification blue. Spacing 4–32. Radii 12/16. Motion 150–280ms.

## Framework
`ui/theme/MlmTokens.kt` is the source. `PreviewColor` and Material theme should read those values.

## Components
Buttons, chips, cards, badges, headers consume tokens. No one-off hex unless matching a token.

## Avoid
A second palette, indigo/teal accents, hardcoded 13/18/22 spacing without reason.

## Accessibility
Token pairs must keep text contrast.

## Performance
Tokens are constants; no runtime theme parsing.

## Testing
Screenshot or unit-check token values. Grep for leftover `#2563EB` in production UI.

## References
- DESIGN.md
- PRODUCT.md
