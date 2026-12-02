package com.fdevo.carpetaddition.helpers;

import com.fdevo.carpetaddition.FdevoCarpetAddition;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 旧配置迁移。
 *
 * <p>历史包袱：0.1.0 时期的命令是 {@code /fdevocarpet}，规则名带 {@code fdevo} 前缀，配置写在
 * {@code world/fdevocarpet.conf}。后来命令改成 {@code /fca}、规则名去掉前缀，Carpet 只认
 * {@code world/fca.conf}，老服升级后旧配置会被静默忽略。</p>
 *
 * <p>这里照 Carpet TIS Addition 的 {@code SettingsMigration} 的做法，维护一张
 * {@link #RULE_RENAMES} 映射表，在服务器加载时把旧文件翻译成新文件：</p>
 * <ol>
 *   <li>只有「旧文件存在且新文件不存在」时才迁移，绝不覆盖玩家已经调好的新配置；</li>
 *   <li>旧文件改名为 {@code fdevocarpet.conf.bak} 留档，不删除；</li>
 *   <li>返回迁移后的 {@code 规则名 -> 值}，调用方据此把值立即应用到当前这次启动。</li>
 * </ol>
 */
public final class SettingsMigration {

    /** 旧命令名，也是旧配置文件名。 */
    public static final String LEGACY_IDENTIFIER = "fdevocarpet";
    /** 新命令名，也是新配置文件名。 */
    public static final String CURRENT_IDENTIFIER = "fca";

    /** 旧规则名 -> 新规则名。以后每次给规则改名都要在这里补一行。 */
    private static final Map<String, String> RULE_RENAMES = Map.of(
            "fdevoSafeElytra", "safeElytra"
    );

    private SettingsMigration() {
    }

    /**
     * 把 {@code world/fdevocarpet.conf} 迁移成 {@code world/fca.conf}。
     *
     * @return 迁移过来的规则（规则名 -> 值）。没有迁移时返回空 map，不是 null。
     */
    public static Map<String, String> migrate(MinecraftServer server) {
        Path worldDir = server.getWorldPath(LevelResource.ROOT);
        Path legacyFile = worldDir.resolve(LEGACY_IDENTIFIER + ".conf");
        Path currentFile = worldDir.resolve(CURRENT_IDENTIFIER + ".conf");

        if (!Files.isRegularFile(legacyFile)) {
            return Collections.emptyMap();
        }
        if (Files.exists(currentFile)) {
            // 新配置已经存在，说明要么迁移过了，要么玩家从新版本开始用的。两种都不该动。
            return Collections.emptyMap();
        }

        try {
            List<String> lines = Files.readAllLines(legacyFile, StandardCharsets.UTF_8);
            Map<String, String> migrated = new LinkedHashMap<>();
            StringBuilder out = new StringBuilder();

            for (String raw : lines) {
                String line = raw.strip();
                if (line.isEmpty() || line.startsWith("#")) {
                    out.append(raw).append('\n');
                    continue;
                }
                int space = line.indexOf(' ');
                String name = space < 0 ? line : line.substring(0, space);
                String value = space < 0 ? "" : line.substring(space + 1);
                String renamed = RULE_RENAMES.getOrDefault(name, name);
                if (space >= 0) {
                    migrated.put(renamed, value);
                    out.append(renamed).append(' ').append(value).append('\n');
                } else {
                    out.append(renamed).append('\n');
                }
            }

            Files.writeString(currentFile, out.toString(), StandardCharsets.UTF_8);
            Files.move(legacyFile, worldDir.resolve(LEGACY_IDENTIFIER + ".conf.bak"),
                    StandardCopyOption.REPLACE_EXISTING);

            FdevoCarpetAddition.LOGGER.info(
                    "[fca] migrated {} settings from {}.conf to {}.conf",
                    migrated.size(), LEGACY_IDENTIFIER, CURRENT_IDENTIFIER);
            return migrated;
        } catch (IOException e) {
            FdevoCarpetAddition.LOGGER.warn(
                    "[fca] failed to migrate {}.conf: {}", LEGACY_IDENTIFIER, e.toString());
            return Collections.emptyMap();
        }
    }
}
