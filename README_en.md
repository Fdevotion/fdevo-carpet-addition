# Fdevo-Carpet-Addition

[![License](https://img.shields.io/github/license/Fdevotion/fdevo-carpet-addition)](https://www.gnu.org/licenses/lgpl-3.0.html)
[![Release](https://img.shields.io/github/v/release/Fdevotion/fdevo-carpet-addition?color=00AF5C&label=Release&logo=github)](https://github.com/Fdevotion/fdevo-carpet-addition/releases)
[![GitHub downloads](https://img.shields.io/github/downloads/Fdevotion/fdevo-carpet-addition/total?color=161616&label=GitHub%20downloads&logo=github)](https://github.com/Fdevotion/fdevo-carpet-addition/releases)
[![Minecraft](https://img.shields.io/badge/Minecraft-26.3-3fb950)](https://minecraft.net)
[![Fabric](https://img.shields.io/badge/Loader-Fabric-dbd0a1)](https://fabricmc.net)
[![Carpet](https://img.shields.io/badge/Requires-Carpet%2026.3-e0533c)](https://modrinth.com/mod/carpet)

[中文](README.md) | **English**

A Carpet extension for Minecraft 26.3 (Fabric). Everything is exposed as a Carpet rule, so one
`/fca <rule> true` turns it on. Rules are registered under both `/fca` and `/carpet`, and settings are
persisted in `world/carpet.conf`.

> The detailed rule list is currently only maintained in Chinese:
> [docs/rules.md](docs/rules.md). This page covers install, highlights and links.

## Highlights

- 🌀 **Custom end gateways** — rename a dragon egg on an anvil, place it inside the vanilla 12-bedrock ring,
  then right-click with flint and steel (clicking the egg *or* any bedrock block of the ring works). Gateways
  created from eggs with the *same name* pair with each other, the beam color is derived from that name, and
  `customEndGatewayDimension` limits where the conversion may happen (default: the End only).
- ⛏ **Mineable gateways** — folded into `customEndGateway`: while it is on, gateway blocks have obsidian
  hardness and can be mined with a pickaxe (no drops); with the rule off they are unbreakable like vanilla.
- 🚪 **Mirrored gateway exits** (`endGatewayItemMirror`) — items and players leave the paired gateway on the
  opposite face they entered, keeping their momentum.
- 📦 **Projected container UI** — aim at a container inside a Litematica schematic and press the middle mouse
  button (bindable in the *FCA* tab of Fdevo Auxiliary Function) to open its inventory. Left-clicking a slot
  remembers that item as the source item for `/fsa replace`. Rotated and mirrored placements are supported.
- ⛏ **Silk touch keeps spawners** — mining a spawner with a silk touch pickaxe drops it with its mob data.
- 30+ more utility rules — see [docs/rules.md](docs/rules.md).

## Screenshots

| Custom gateway beams (color from the egg name) | Idle: identical to vanilla |
| --- | --- |
| ![beam](docs/beam_flash.png) | ![idle](docs/beam_idle.png) |

## Requirements

| Name | Type | Link | Notes |
| --- | --- | --- | --- |
| Minecraft | required | 26.3 | |
| Fabric Loader | required | >= 0.20.1 | |
| Fabric API | required | [Modrinth](https://modrinth.com/mod/fabric-api) | |
| Carpet | required | [Modrinth](https://modrinth.com/mod/carpet) | provides the rule manager this mod hooks into |
| Litematica | optional | [Modrinth](https://modrinth.com/mod/litematica) | needed for the projected container UI |
| MaLiLib | optional | [Modrinth](https://modrinth.com/mod/malilib) | Litematica dependency |
| Fdevo Auxiliary Function | optional | [GitHub](https://github.com/itooken) | hosts the middle-click hotkey in its *FCA* tab |

## Versions

| Minecraft | Status | Current |
| --- | --- | --- |
| 26.3 | maintained | 0.44.0 |

## Links

- [Rule list (Chinese)](docs/rules.md)
- [Commands](docs/commands.md) · [Build & publish](docs/build.md) · [Changelog](docs/changelog.md)
- [Download the latest release](https://github.com/Fdevotion/fdevo-carpet-addition/releases/latest)

## License

[GNU LGPL v3.0](LICENSE) © 2026 itooken
