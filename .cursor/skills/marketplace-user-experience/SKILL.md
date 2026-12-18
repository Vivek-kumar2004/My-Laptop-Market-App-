---
name: marketplace-user-experience
description: Improve Market browsing, product cards, details, filters, and dealer workflows. Use when changing stock grids, requirements, product details, or sell/buy flows.
---

# Marketplace user experience

## Purpose
Dealers scan hundreds of lots quickly, then message or list stock.

## Activation
Market, cards, details, filters, wishlist, requirements, sell forms.

## Principles
Two-column phone grid, more columns on tablets. Two-line names, INR price, quantity, dealer, verification. Preserve filters and scroll. Pull to refresh. No fake listings.

## Framework
`MarketScreen`, `LotCard`, `LotDetailScreen`, `PreviewStore.lots()`.

## Avoid
Redundant Market headings, cropped photos, resetting filters on tab change, consumer deal styling.

## Accessibility
Card content description includes name, price, quantity.

## Performance
Stable keys, Coil cache, no full reload on back from details.

## Testing
Search, filter, empty, error, back restores grid.

## References
- PRODUCT.md
