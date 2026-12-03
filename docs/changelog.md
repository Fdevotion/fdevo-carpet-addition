# 更新记录

## 0.44.0

### 新增规则 `endGatewayPlayerCooldown`（折跃门玩家传送冷却，默认关）

- 同一个玩家穿过任意折跃门后，**40 tick（2 秒）**内不会再被任何折跃门传送；只拦「再次进入」，已经挂上的这次传送不会被取消。
- 开启后**折跃门方块自带的冷却不再生效**，所以生物、掉落物、末影珍珠、投掷物穿过任何门都没有延迟，只有玩家要等。
- 原版把冷却记在方块上（换一扇门就能立刻再穿；Carpet Igny 的 `endGatewayPortalNoCooldown` 是直接把这个冷却整个去掉），这条规则记在玩家身上，两者可以同时开：一个管门、一个管人。

### 扫地机（`fdevoSweeper`）不再一进世界就自动开

- 每次进入世界时扫地机是**待机**状态（新增 `sweeper:boot`：开关压回 0、血条隐藏、循环清掉，且不播报）。
- 要开工得自己动手：抬头看天 + 下蹲打开面板点 `[开启]`、`/trigger sweeper.trigger set 3`，或 `/fca sweeper on`。
- 关掉之后重进世界保持关闭。
- 修掉一个坑：规则本来就开着时敲 `/fca sweeper on` 以前什么都不发生（值没变不触发回调），现在会显式「装包 + 启动」。

### 其它

- 写 `carpet.conf` 时剥掉首行 BOM，Carpet 不再打 `[CM] ... "# is not a valid rule"` 的噪音（早先被 PowerShell 写过 BOM 的世界配置会自愈）。

## 0.43.0

### 规则持久化（`/fca` 不用再配 `/carpet setDefault`）

- `/fca <规则> <值>` 改完**直接写进 `<世界>/carpet.conf`**（同名行会被替换，不会堆两行），重进世界、重启服务器都保留。以前它只改内存，得再敲一次 Carpet 的命令才留得住，而 Carpet 26.3 的 `/carpet setDefault` 实际上只是往世界配置落一行、规则却仍显示 `modified value`，很容易让人以为「设不了默认」。
- 新增 `/fca setDefault <规则> <值>`：除了改当前世界的值，还写一份 `config/carpet/default_carpet.conf`，给「没有自己 `carpet.conf` 的世界」当默认值。
- 写盘失败（比如世界目录只读）只提示不报错，规则在当前会话里仍然生效。

## 0.42.0

### 龙蛋折跃门

- **点环上基岩也能开门**：以前必须把准星对准中间那颗龙蛋，而 12 格基岩环的上沿正好和玩家眼睛齐平——站姿下射线永远先打到基岩，看着就像「点了没反应」。现在点龙蛋**或**点环上任意一块基岩都会开门（`EndGatewayHelper.resolveEgg` / `eggForRingBlock`）。
- **新增 `customEndGatewayDimension`**（`end` / `nether` / `overworld` / `any`，默认 `end`）：限制哪些维度里能把命名龙蛋变成折跃门。条件不满足时会在动作栏提示原因（以前会静默落到原版龙蛋的右键传送，蛋自己跑掉）。
- **`mineableEndGateway` 并入 `customEndGateway`**：不再单独存在，开着 `customEndGateway` 时折跃门方块就是黑曜石硬度、只能用镐挖、不掉落；关掉就是原版不可破坏。老的 `mineableEndGateway` 配置项会被 Carpet 忽略并由 `ConfigPrune` 清掉。

### 投影容器界面

- 规则没开时按鼠标中键**不再弹提示**（中键本来是选取方块，误按很吵）；准星没对着方块、方块不是投影里的容器也静默处理，只保留「没装 Litematica」「读取投影失败」「FAF 找不到 FCA」三种真错误的提示。`/fsa replace` 命令在规则没开时仍会报错。

## 0.41.0

- `customEndGateway`：任意名字的龙蛋 + 12 格基岩 + 打火石生成末地折跃门，同名两扇门自动配对，光柱颜色由名字算出（客户端染色）。
- `endGatewayItemMirror`：掉落物与玩家从哪个面进，就从对面门的对应面出，动量保留。
- `silkTouchSpawner`：精准采集镐挖刷怪笼，连同生物数据一起带走，放回去还是原来那只。
- 投影容器界面支持带旋转 / 镜像摆放的投影。

## 从 0.1.0 升级（配置自动迁移）

0.1.0 的命令是 `/fdevocarpet`、规则名带 `fdevo` 前缀、配置写在 `world/fdevocarpet.conf`。现在都改了：

| 旧 | 新 |
| --- | --- |
| `/fdevocarpet ...` | `/fca ...` |
| `world/fdevocarpet.conf` | `world/fca.conf` |
| `fdevoSafeElytra` | `safeElytra` |

服务器第一次加载时会自动迁移（照 Carpet TIS Addition 的 `SettingsMigration` 做法）：

1. 只在「旧文件存在、新文件不存在」时触发，绝不覆盖已经调好的新配置；
2. 旧文件改名为 `world/fdevocarpet.conf.bak` 留档；
3. 迁移完立刻把值应用到当前这次启动，不用重启两次；
4. 日志会打 `[fca] migrated N settings from fdevocarpet.conf to fca.conf`。

另外，**规则被删掉后留在 `fca.conf` 里的旧键会自动清理**（`helpers/ConfigPrune.java`）：
加载时把本 manager 认不出的 `规则名 值` 行摘掉，注释与顺序保持原样，改写前留一份
`world/fca.conf.bak`，并打 `[fca] pruned N obsolete setting(s) from fca.conf: ...`。
没有要删的键时不写盘。注意 Carpet 自己在读配置阶段仍会先打一行
`[CM]: ... Setting <名> is not a valid rule - ignoring...`，那是 Carpet 的正常提示，清理发生在其后。
