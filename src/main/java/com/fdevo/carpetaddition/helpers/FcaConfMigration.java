package com.fdevo.carpetaddition.helpers;

import carpet.api.settings.CarpetRule;
import carpet.api.settings.InvalidRuleValueException;
import carpet.api.settings.SettingsManager;
import com.fdevo.carpetaddition.FdevoCarpetAddition;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 把历史 {@code <world>/fca.conf} 里的值搬进 Carpet 的 {@code carpet.conf}。
 *
 * <p>0.38.0 及以前，本模组用的是自己的 {@code SettingsManager}，配置写在 {@code fca.conf}；
 * 从 0.39.0 起规则直接注册进 Carpet 的主管理器，配置只认 {@code carpet.conf}。
 * 如果什么都不做，老存档升级后就会「所有规则回默认值」，所以服务器加载时搬一次：</p>
 * <ol>
 *   <li>逐行读 {@code fca.conf}（{@code 规则名 值}，跳过空行与 {@code #} 注释，容忍开头的 UTF-8 BOM）；</li>
 *   <li>按名字在主管理器里找规则，找到就 {@code rule.set(source, value)} —— 先让本次会话生效；</li>
 *   <li>再把 {@code 规则名 值} 追加进 {@code carpet.conf}（已有的键不覆盖），下次开服 Carpet 会把它
 *       当成默认值读进来——{@code SettingsManager} 没有公开的「设默认值」API，
 *       {@code /carpet setDefault} 又不能从控制台源直接跑，所以只能自己写这个文件；</li>
 *   <li>搬完把 {@code fca.conf} 改名成 {@code fca.conf.migrated} 留档，避免每次开服重复搬。</li>
 * </ol>
 *
 * <p>必须在 Carpet 读完配置之后（{@code onServerLoaded}）调用。</p>
 */
public final class FcaConfMigration {

    /** 旧配置文件名（本模组自己的 manager 用的）。 */
    private static final String LEGACY_CONFIG = "fca.conf";
    /** 搬完之后的留档名。 */
    private static final String ARCHIVED_CONFIG = "fca.conf.migrated";
    /** Carpet 主管理器的配置文件。 */
    private static final String CARPET_CONFIG = "carpet.conf";

    private FcaConfMigration() {
    }

    /**
     * 执行一次迁移。没有旧文件时什么也不做。
     *
     * @param server  服务器实例，用来定位世界目录与构造命令源
     * @param manager 目标管理器（Carpet 主管理器）
     */
    public static void migrate(MinecraftServer server, SettingsManager manager) {
        if (manager == null) {
            return;
        }
        Path worldDir = server.getWorldPath(LevelResource.ROOT);
        Path legacyFile = worldDir.resolve(LEGACY_CONFIG);
        if (!Files.isRegularFile(legacyFile)) {
            return;
        }

        CommandSourceStack source = server.createCommandSourceStack();
        List<String> applied = new ArrayList<>();
        int skipped = 0;
        try {
            for (String raw : Files.readAllLines(legacyFile, StandardCharsets.UTF_8)) {
                String line = raw.strip();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                if (line.charAt(0) == '\uFEFF') {
                    line = line.substring(1).strip();
                }
                int space = line.indexOf(' ');
                String name = (space < 0 ? line : line.substring(0, space)).strip();
                String value = space < 0 ? "" : line.substring(space + 1).strip();

                CarpetRule<?> rule = manager.getCarpetRule(name);
                if (rule == null || value.isEmpty()) {
                    skipped++;
                    continue;
                }
                try {
                    rule.set(source, value);
                    applied.add(name + " " + value);
                } catch (InvalidRuleValueException e) {
                    skipped++;
                    FdevoCarpetAddition.LOGGER.warn(
                            "[fca] cannot move '{} = {}' from fca.conf to carpet.conf: {}",
                            name, value, e.getMessage());
                }
            }

            int written = appendToCarpetConf(worldDir.resolve(CARPET_CONFIG), applied);
            Files.move(legacyFile, worldDir.resolve(ARCHIVED_CONFIG),
                    StandardCopyOption.REPLACE_EXISTING);
            FdevoCarpetAddition.LOGGER.info(
                    "[fca] moved {} setting(s) from fca.conf to carpet.conf ({} written, {} skipped); fca.conf -> {}",
                    applied.size(), written, skipped, ARCHIVED_CONFIG);
        } catch (IOException e) {
            FdevoCarpetAddition.LOGGER.warn(
                    "[fca] failed to migrate fca.conf into carpet.conf: {}", e.toString());
        }
    }

    /**
     * 把 {@code 规则名 值} 追加进 carpet.conf，已有的键保持原样（不覆盖玩家手改的值）。
     *
     * @return 实际写进去的条数
     */
    private static int appendToCarpetConf(Path confFile, List<String> entries) throws IOException {
        if (entries.isEmpty()) {
            return 0;
        }
        List<String> lines = Files.isRegularFile(confFile)
                ? new ArrayList<>(Files.readAllLines(confFile, StandardCharsets.UTF_8))
                : new ArrayList<>();

        Set<String> present = new HashSet<>();
        for (String line : lines) {
            String trimmed = line.strip();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                continue;
            }
            int space = trimmed.indexOf(' ');
            present.add(space < 0 ? trimmed : trimmed.substring(0, space));
        }

        int written = 0;
        for (String entry : entries) {
            String name = entry.substring(0, entry.indexOf(' '));
            if (present.contains(name)) {
                continue;
            }
            lines.add(entry);
            present.add(name);
            written++;
        }
        if (written > 0) {
            Files.write(confFile, lines, StandardCharsets.UTF_8);
        }
        return written;
    }
}
