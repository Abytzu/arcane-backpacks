# Arcane Backpacks — Changelog

## [1.1.0] — 2025-04-26

### ✨ New Features

- **Item Filter Upgrade** — Install in an upgrade slot to control which items can enter the backpack. Configure 9 filter slots with Whitelist or Blacklist mode. Scope can be set to apply to all insertions or magnet pickups only.
- **Advanced Item Filter Upgrade** — Same as the Item Filter Upgrade but with 18 filter slots for more precise control.
- **Compact stack counts** — Backpack slots with more than 999 items now display compact labels (`1k`, `2k`, `1M`, etc.) instead of the full number. Hold **Shift** while hovering a slot to see the exact count.
- **Backpack preview tooltip** — Hover over a backpack in your inventory to preview its contents as a compact grid. Hold **F3+H** for a full itemised list.
- **Quick transfer** — Shift-click a backpack in your inventory to instantly transfer all eligible items from your inventory into it. The Item Filter is respected if one is installed.

### 🐛 Bug Fixes

- Fixed the sidebar upgrade panel not being centered between the XP bars and the backpack GUI.

---

## [1.0.0] — Initial Release

- **Stack Upgrades** — 6 tiers: Starter (×1.5), Tier 1 (×2), Tier 2 (×4), Tier 3 (×8), Tier 4 (×16), Omega (unlimited). Multiple upgrades stack multiplicatively.
- **Tank Upgrade system** — 3 tiers storing Water, Lava, and XP. Left-click to deposit all XP, right-click to withdraw, middle-click for a custom amount popup with `k`/`M` shorthand.
- **Refill Upgrade** — Automatically refills partial stacks in the backpack from matching items.
- **Upgrade slot scaling** — Each backpack tier has a distinct number of upgrade slots (1–6).
- **Placed-block mode** — Backpacks can be placed in the world and opened as a container block.
- **Trinkets integration** — Full support for the trinket back slot including renaming, tank interaction, and stack multipliers.
- **ModMenu config screen** — Per-tier row, column, and upgrade slot configuration.
