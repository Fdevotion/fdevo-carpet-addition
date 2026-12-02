# 更新记录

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

