# Arcane Backpacks — Changelog

## 1.0.0 — Initial Release
- **Stack Upgrades redesigned** — 6 tiers: Starter (×1.5), Tier 1 (×2), Tier 2 (×4), Tier 3 (×8), Tier 4 (×16), Omega (unlimited). Multiple upgrades stack multiplicatively.
- **Tank Upgrade system** — 3 tiers (I/II/III) storing Water, Lava, and XP. Left-click deposits all XP, right-click withdraws all XP, middle-click opens custom transfer popup with k/M shorthand input.
- **Refill Upgrade** — automatically refills partial stacks from the backpack.
- **Upgrade slot scaling** — each tier now has a different default number of upgrade slots (1–6 scaled by tier).
- **Placed-block mode** — backpacks can be placed in the world and opened as a block. Tank bars update live without reopening.
- **Trinkets integration improvements** — renaming, tank interaction, and stack upgrade multipliers all work correctly from the trinket back slot.
- **ModMenu config screen** — shows per-tier rows, columns, and upgrade slots with proper column headers. Tank Buckets column removed (managed by upgrade items).
- **Backpack textures** — all 7 tiers rebuilt with distinct pixel art icons and separate 3D body/strap/flap block textures.
- **Stack upgrade textures** — each of the 6 tiers has a distinct color-coded texture.
- **Custom XP transfer popup** — middle-click XP bar to deposit or withdraw a specific amount using plain numbers or k/M shorthand.
- **Code cleanup** — removed dead `packedup*` naming, stale comments, and unused silver conversion recipes.
