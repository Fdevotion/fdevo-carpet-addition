# 构建与发布

## 构建

需要 **JDK 25**（工程用自带的 Gradle 9.5.1 wrapper，`options.release = 25`）。

编译期还要往 `libs/` 放四个 jar（这些 jar 不进仓库，体积和许可都不合适）：

| 文件 | 用途 | 从哪来 |
| --- | --- | --- |
| `fabric-carpet-26.3.jar` | `CarpetExtension` / `SettingsManager` API | Modrinth 的 Carpet 26.3 |
| `litematica-fabric-26.3-0.29.1.jar` | 投影容器界面（`client/ProjectedContainers` 直接引用它的类） | Modrinth 的 Litematica |
| `malilib-fabric-26.3-0.30.2.jar` | Litematica 的依赖，编译期要能解析 | Modrinth 的 MaLiLib |
| `minecraft-merged.jar` | 26.3 的合并 jar；`build.gradle` 里有个补救任务会用它覆盖 loom 缓存里那个空 jar | loom 的 `minecraftMaven` 缓存，或自己用 loom 生成一份 |

```sh
gradlew.bat build          # Windows
./gradlew build            # Linux / macOS
```

产物：`build/libs/fdevo-carpet-addition-0.44.0.jar`，丢进 `mods/` 即可。

> 只想编服务端那部分、暂时不想要投影容器界面的话，可以删掉 `src/main/java/com/fdevo/carpetaddition/client/` 下的
> `ProjectedContainers` / `ProjectedContainerScreen` / `FcaProjectionApi` 三个类，以及 `build.gradle` 里 litematica/malilib
> 那两行 `compileOnly files(...)`。

## GitHub 发布

仓库里带了 `tools/gh-publish.gradle`（不依赖 git / gh 命令行，直接走 REST API）：

```sh
gradlew.bat ghPublish -PghOwner=Fdevotion -PghRepo=fdevo-carpet-addition -PghTokenFile=tools/.gh-token -PghTag=v0.44.0
```

`tools/.gh-token` 里放一行 classic PAT（`repo` 权限），该文件已被 `.gitignore` 忽略。
任务会建仓库（不存在时）、把源码提交成一次 commit、建 tag 并发 Release，把 `build/libs` 里的 jar 作为附件上传。



## 加一条新规则

`[CM]: ... Setting <名> is not a valid rule - ignoring...`，那是 Carpet 的正常提示，清理发生在其后。
没有要删的键时不写盘。注意 Carpet 自己在读配置阶段仍会先打一行
`world/fca.conf.bak`，并打 `[fca] pruned N obsolete setting(s) from fca.conf: ...`。
加载时把本 manager 认不出的 `规则名 值` 行摘掉，注释与顺序保持原样，改写前留一份
另外，**规则被删掉后留在 `fca.conf` 里的旧键会自动清理**（`helpers/ConfigPrune.java`）：

4. 日志会打 `[fca] migrated N settings from fdevocarpet.conf to fca.conf`。
3. 迁移完立刻把值应用到当前这次启动，不用重启两次；
2. 旧文件改名为 `world/fdevocarpet.conf.bak` 留档；
1. 只在「旧文件存在、新文件不存在」时触发，绝不覆盖已经调好的新配置；

服务器第一次加载时会自动迁移（照 Carpet TIS Addition 的 `SettingsMigration` 做法）：

| `fdevoSafeElytra` | `safeElytra` |
| `world/fdevocarpet.conf` | `world/fca.conf` |
| `/fdevocarpet ...` | `/fca ...` |
| --- | --- |
| 旧 | 新 |

0.1.0 的命令是 `/fdevocarpet`、规则名带 `fdevo` 前缀、配置写在 `world/fdevocarpet.conf`。现在都改了：

## 从 0.1.0 升级（配置自动迁移）


  数据包装卸与载荷推送（`[fca] data pack ... enabled`、`[fca] chunk ticket view enabled` 这些日志）。
- 规则观察者挂在主管理器上，所以 `/carpet <规则> <值>` 与 `/fca <规则> <值>` 一样会触发
- 客户端命令是 `/fsa replace`（不是 `/fca replace`，原因见上文）；
  `/fca <规则> <值>`、`/fca cl`、`/fca sweeper ...`），改的值和 `/carpet` 是同一份；
- `/fca` 仍是本模组注册的**别名入口**（帮助、`/fca Feature` 分类浏览、`/fca <规则>`、
- 配置读写全在 `<世界>/carpet.conf`，`/carpet setDefault <规则> <值>` 就是持久化；
- `extensionSettingsManager()` 返回 `null` —— Carpet 不再建 `fca` 管理器，也就没有 `fca.conf` 了；
  规则从此是主管理器的规则（分类 `[FCA]` / `[feature]` / `[survival]`）；
- `FdevoCarpetExtension#onGameStarted()` 只做一件事：`CarpetServer.settingsManager.parseSettingsClass(FdevoSettings.class)`，

**0.39.0 起彻底并进主管理器**：

来自 `fca` 的那份查 `fca.rule.*` 显示中文，来自主管理器的那份查 `carpet.rule.*` 落空、回落成英文原名。
结果所有枚举管理器的界面（例如 DDS 的规则管理器）把 28 条规则显示成 56 条：
0.38.0 曾尝试「两边都登记」（同一批规则对象再 `addCarpetRule` 进主管理器），

AMS / TIS / REMS 能出现，是因为它们把规则注册进了主管理器。
所以只挂在自己管理器上的扩展（identifier = `fca`）本来永远不会出现在那份分类表里 ——
（`SettingsManager#getCategories()` 内部就是 `getCarpetRules()`，不跨管理器合并），
`/carpet` 的 “Browse categories” 只统计 **Carpet 主管理器自己的规则**

## 与 Carpet 主管理器的关系（0.39.0 起）


## 发布前 checklist

- [ ] `fabric.mod.json` 补 `contact`（homepage / sources / issues）——现在留空，等仓库地址确定后加：
      ```json
      "contact": {
        "homepage": "https://github.com/<你>/fdevo-carpet-addition",
        "sources":  "https://github.com/<你>/fdevo-carpet-addition",
        "issues":   "https://github.com/<你>/fdevo-carpet-addition/issues"
      },
      ```
- [ ] `icon.png` 是 128×128（已生成在 `assets/fdevo-carpet-addition/icon.png`，可用 `tools/gen_icon.py` 重画）
- [ ] `license` 与仓库里的 LICENSE 一致（当前声明 LGPL-3.0，正文在 `LICENSE`，它引用的 GPL-3.0 在 `COPYING`）

