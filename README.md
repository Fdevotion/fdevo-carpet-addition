# Fdevo-Carpet-Addition

[![License](https://img.shields.io/github/license/Fdevotion/fdevo-carpet-addition)](https://www.gnu.org/licenses/lgpl-3.0.html)
[![Release](https://img.shields.io/github/v/release/Fdevotion/fdevo-carpet-addition?color=00AF5C&label=Release&logo=github)](https://github.com/Fdevotion/fdevo-carpet-addition/releases)
[![GitHub downloads](https://img.shields.io/github/downloads/Fdevotion/fdevo-carpet-addition/total?color=161616&label=GitHub%20downloads&logo=github)](https://github.com/Fdevotion/fdevo-carpet-addition/releases)
[![Minecraft](https://img.shields.io/badge/Minecraft-26.3-3fb950)](https://minecraft.net)
[![Fabric](https://img.shields.io/badge/Loader-Fabric-dbd0a1)](https://fabricmc.net)
[![Carpet](https://img.shields.io/badge/Requires-Carpet%2026.3-e0533c)](https://modrinth.com/mod/carpet)

**中文** | [English](README_en.md)

fdevo 的 Carpet 附属模组：把「折跃门」「投影容器」「刷怪笼」这些想要但原版没有的东西做成 Carpet 规则，
一条 `/fca <规则> true` 就能用。规则命令同时挂在 `/fca` 和 `/carpet` 下，配置持久化到 `world/carpet.conf`。

## 特性

- 🌀 **自定义末地折跃门** — 铁砧改名的龙蛋 + 打火石，在 12 格基岩环里生成末地折跃门；点龙蛋或点环上任意一块基岩都行（站着也点得到）；同名两扇门自动配对互传；光柱颜色由名字决定；生成维度可用 `customEndGatewayDimension` 限制（默认只在末地）
- ⛏ **折跃门可挖** — 已并入 `customEndGateway`：开着它，折跃门方块就是黑曜石硬度、只能用镐挖、不掉落；关掉就是原版不可破坏
- 🚪 **折跃门面镜像** — `endGatewayItemMirror`：掉落物和玩家从哪个面进，就从对面门的对应面出，动量保留
- 📦 **投影容器界面** — 准星对着 Litematica 投影里的容器按鼠标中键，直接打开它的物品界面；左键点格子就把该物品记成 `/fsa replace` 的被替换物；带旋转 / 镜像的投影也能认
- ⛏ **精准采集刷怪笼** — 精准采集镐挖刷怪笼会把它连生物数据一起带走，放回去还是原来那只
- 另外还有 30+ 条实用规则（无限水、更好的扳手、区块加载器、观察者区域……），见 [规则清单](docs/rules.md)

## 截图

| 自定义折跃门的光柱（名字决定颜色） | 静止时与普通折跃门一致 |
| --- | --- |
| ![光柱](docs/beam_flash.png) | ![静止](docs/beam_idle.png) |

## 依赖

| 名称 | 类型 | 链接 | 备注 |
| --- | --- | --- | --- |
| Minecraft | 必须 | 26.3 | |
| Fabric Loader | 必须 | >= 0.20.1 | |
| Fabric API | 必须 | [Modrinth](https://modrinth.com/mod/fabric-api) | |
| Carpet | 必须 | [Modrinth](https://modrinth.com/mod/carpet) | 本模组的规则注册在它的规则管理器里，运行时由它提供 |
| Litematica | 可选 | [Modrinth](https://modrinth.com/mod/litematica) | 投影容器界面要用 |
| MaLiLib | 可选 | [Modrinth](https://modrinth.com/mod/malilib) | Litematica 的依赖 |
| Fdevo Auxiliary Function | 可选 | [GitHub](https://github.com/itooken) | 「打开投影容器」的中键快捷键挂在它的「FCA」配置标签里 |

## 版本支持

| 游戏版本 | 开发状态 | 当前版本 |
| --- | --- | --- |
| 26.3 | 维护中 | 0.44.0 |

## 文档

- [规则清单](docs/rules.md) — 每条规则的类型、默认值和说明
- [命令](docs/commands.md) — `/fca`、`/fsa` 的用法
- [构建与发布](docs/build.md) — 从源码编译要准备什么、怎么发版
- [与 Carpet 的关系、目录结构](docs/carpet.md)
- [更新记录](docs/changelog.md)

## 下载

- [GitHub Releases](https://github.com/Fdevotion/fdevo-carpet-addition/releases/latest) — `fdevo-carpet-addition-0.44.0.jar`

## 快速开始

1. 装好 Fabric Loader 0.20.1+、Java 25、Fabric API、[Carpet](https://modrinth.com/mod/carpet) 26.3
2. 把本模组的 jar 丢进 `mods/`
3. 游戏里 `/fca` 看有哪些规则，`/fca <规则> true` 打开——**改完自动写进 `<世界>/carpet.conf`，重进世界仍然有效**；想让新世界也默认开启就加一句 `/fca setDefault <规则> true`
4. 想玩自定义折跃门：`/fca customEndGateway true`（在主世界玩还要 `/fca customEndGatewayDimension any` 或 `overworld`）→ 拿龙蛋用铁砧改名（比如 `ALPHA`）→ 按原版摆 12 格基岩 → 打火石右键龙蛋，或直接右键环上任意一块基岩；再找一个同名龙蛋开第二扇门，两扇门会自动配对

## 许可

[GNU LGPL v3.0](LICENSE) © 2026 itooken

本模组以 **LGPL-3.0**（GNU 宽通用公共许可证第 3 版）发布：可以自由使用、修改、分发，也可以丢进整合包里一起发；
修改后的本模组代码需要以同样的协议开源。协议正文见 [LICENSE](LICENSE)，
它引用的 [GPL-3.0](COPYING) 正文也一并放在仓库里。
