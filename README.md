# Arcane Backpacks

A Fabric 1.21.1 mod adding tiered, soulbound backpacks with nested opening, Trinkets support, and custom naming.

## Tiers & Storage

| Backpack       | Rows | Slots | Recipe upgrade from     |
|----------------|------|-------|-------------------------|
| Standard       | 3    | 27    | — (new craft)           |
| Iron           | 4    | 36    | Standard                |
| Copper         | 4    | 36    | Standard                |
| Gold           | 5    | 45    | Iron **or** Copper      |
| Silver         | 5    | 45    | Iron **or** Copper      |
| Diamond        | 7    | 63    | Gold **or** Silver      |
| Obsidian       | 8    | 72    | Diamond                 |

## Features

- **Right-click** while holding a backpack to open it
- **Keybind** (default `B`) opens the first backpack found in your hotbar / off-hand
- **Shift+right-click** shows customisation commands
- **Nested backpacks:** right-click a backpack inside another backpack's GUI to open it
- **Soulbound:** all backpacks survive death (kept on respawn, dropped if inventory is full)
- **Custom name:** `/backpack rename <name>` — renames the held backpack
- **Custom icon:** `/backpack icon <item_id>` — sets a display icon
- **Clear:** `/backpack clear` — removes name & icon
- **Trinkets:** equip any backpack in the `back` trinket slot (soft dependency)

## Building

```bash
./gradlew build
```
Output: `build/libs/arcane-backpacks-1.0.0.jar`

## Notes on Silver Backpack

Vanilla Minecraft has no silver ingot. The silver backpack recipe uses **iron nuggets** as a stand-in.  
If your modpack includes a silver ingot (e.g. from Mythic Metals), add a datapack recipe that overrides `arcanebackpacks:silver_backpack_from_iron` using the silver ingot instead.

## Textures

Placeholder textures need to be added at:
```
src/main/resources/assets/arcanebackpacks/textures/item/
  standard_backpack.png
  iron_backpack.png
  copper_backpack.png
  gold_backpack.png
  silver_backpack.png
  diamond_backpack.png
  obsidian_backpack.png
```
Each should be a 16×16 PNG. You can draw these in any pixel art editor (e.g. Blockbench, Aseprite).
