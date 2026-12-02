# 命令

本模组不占用新的命令命名空间：**服务端规则**都挂在 `/fca`（自己的入口）和 Carpet 的 `/carpet` 下，
**替换投影容器**是纯客户端命令 `/fsa`。

## `/fca`（服务端，需要 OP / 单人有作弊）

| 命令 | 作用 |
| --- | --- |
| `/fca` | 列出规则分类（`[Feature] [Survival] [FCA]`） |
| `/fca <分类>` | 列出该分类下的所有规则和当前值 |
| `/fca <规则>` | 查看一条规则：类型、当前值、默认值、可选值（多选值会列出 `Options:`） |
| `/fca <规则> <值>` | 临时修改，**只对当前世界生效**，重启后回落到默认值 |
| `/fca sweeper status\|on\|off\|now` | 看 / 开关扫地机数据包，`now` 立刻扫一次 |
| `/fca cl ...` | 区块加载器相关子命令 |
| `/fca zone clear ...` | 观察者区域相关子命令 |

## `/carpet`（Carpet 自带）

| 命令 | 作用 |
| --- | --- |
| `/carpet <规则>` | 查看规则 |
| `/carpet <规则> <值>` | 临时修改 |
| `/carpet setDefault <规则> <值>` | 修改默认值，**写进 `world/carpet.conf`，重启后仍然有效** |

> 0.39.0 起本模组的规则也并入了 Carpet 的主管理器，所以上面两条命令对 `fca` 的规则同样适用。
> 想永久生效请用 `/carpet setDefault`，`/fca <规则> <值>` 只是当前世界的临时值。

## `/fsa`（客户端命令，需要 Litematica）

| 命令 | 作用 |
| --- | --- |
| `/fsa replace` | 副手 = 被替换物、主手 = 替换物，替换当前加载投影里的所有匹配容器 |
| `/fsa replace <被替换物> <替换物>` | 直接写物品 id（例如 `/fsa replace minecraft:sand minecraft:glass`） |
| `/fsa replace grab` | 从当前投影的容器里挑最常见的那件物品当被替换物 |

这些命令都要求先 `/fca replaceFiller true`；`replaceFillerTypes` 规则可以限定只处理哪些容器类型。

## 快捷键

| 操作 | 说明 |
| --- | --- |
| **鼠标中键**（默认） | 准星对着投影里的容器时打开它的物品界面；左键点格子 = 把它记成 `/fsa replace` 的被替换物。键位在 **Fdevo Auxiliary Function → 配置 → FCA 标签**里改；没装 FAF 时这条快捷键不可用 |

坐标相关的调试命令（如 `/data get block`、`/execute if block`）都是原版命令，这里不重复。
