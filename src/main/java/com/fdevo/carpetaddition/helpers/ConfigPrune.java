package com.fdevo.carpetaddition.helpers;

import carpet.api.settings.SettingsManager;
import com.fdevo.carpetaddition.FdevoCarpetAddition;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * 清理 {@code world/fca.conf} 里已经不存在于本模组的规则键。
 *
 * <p>Carpet 的配置是纯文本 {@code 规则名 值}，删掉一条规则后旧键会一直躺在文件里；
 * 本模组读不到它们只是忽略，但管理员看配置文件时会以为规则还在。这里在服务器加载时
 * 把「本 manager 认不出的键」摘掉，并且：</p>
 * <ol>
 *   <li>只动 {@code fca.conf}，不碰 Carpet 自己的 {@code carpet.conf}；</li>
 *   <li>注释行和空行原样保留，顺序不变；</li>
 *   <li>改写前先留一份 {@code fca.conf.bak}（覆盖上一份），出问题能手工找回；</li>
 *   <li>没有任何要删的键时完全不写盘。</li>
 * </ol>
 *
 * <p>时机必须在 Carpet 读完配置之后（{@code onServerLoaded}），否则本次启动仍会读到旧键；
 * 而且要在 {@link SettingsMigration} 之后，避免把刚迁移过来的合法键当成未知键删掉。</p>
 */
public final class ConfigPrune {

    private static final String CONFIG_NAME = "fca.conf";

    private ConfigPrune() {
    }

    /**
     * 去掉 {@code fca.conf} 开头的 UTF-8 BOM。
     *
     * <p>必须在 Carpet 读配置<em>之前</em>做：Carpet 的解析器拿第一行当规则名，带 BOM 时键名会变成
     * {@code "\uFEFFsafeElytra"}，这条规则就被当成不认识的键静默忽略——玩家看到的是「配置文件里写着
     * 值，游戏里却没生效」。注意 {@code pruneUnknown} 自己也会跳 BOM，但那只能防止误删，
     * 救不回这一轮已经没读进去的值，所以要在 {@code SERVER_STARTING} 阶段先把文件洗干净。</p>
     *
     * @return 是否真的改写了文件
     */
    public static boolean stripBom(MinecraftServer server) {
        Path configFile = server.getWorldPath(LevelResource.ROOT).resolve(CONFIG_NAME);
        if (!Files.isRegularFile(configFile)) {
            return false;
        }
        try {
            byte[] bytes = Files.readAllBytes(configFile);
            if (bytes.length < 3
                    || (bytes[0] & 0xFF) != 0xEF
                    || (bytes[1] & 0xFF) != 0xBB
                    || (bytes[2] & 0xFF) != 0xBF) {
                return false;
            }
            byte[] body = new byte[bytes.length - 3];
            System.arraycopy(bytes, 3, body, 0, body.length);
            Files.write(configFile, body);
            FdevoCarpetAddition.LOGGER.info(
                    "[fca] stripped a UTF-8 BOM from {} (the first rule would otherwise be ignored)",
                    CONFIG_NAME);
            return true;
        } catch (IOException e) {
            FdevoCarpetAddition.LOGGER.warn(
                    "[fca] failed to strip BOM from {}: {}", CONFIG_NAME, e.toString());
            return false;
        }
    }

    /**
     * @return 被摘掉的规则名（保持文件里的出现顺序）。没有可删的返回空列表，不是 null。
     */
    public static List<String> pruneUnknown(MinecraftServer server, SettingsManager settingsManager) {
        Path worldDir = server.getWorldPath(LevelResource.ROOT);
        Path configFile = worldDir.resolve(CONFIG_NAME);
        if (!Files.isRegularFile(configFile)) {
            return List.of();
        }

        List<String> removed = new ArrayList<>();
        List<String> kept = new ArrayList<>();
        try {
            List<String> lines = Files.readAllLines(configFile, StandardCharsets.UTF_8);
            for (int index = 0; index < lines.size(); index++) {
                String raw = lines.get(index);
                // 编辑器（尤其是 Windows 记事本 / PowerShell 5.1 的 utf8）可能带 BOM。
                // 不去掉的话第一行的键名会变成 "\uFEFFsafeElytra"，被误判成未知规则删掉。
                if (index == 0 && raw.startsWith("\uFEFF")) {
                    raw = raw.substring(1);
                }
                String line = raw.strip();
                if (line.isEmpty() || line.startsWith("#")) {
                    kept.add(raw);
                    continue;
                }
                int space = line.indexOf(' ');
                String name = space < 0 ? line : line.substring(0, space);
                if (settingsManager.getCarpetRule(name) == null) {
                    removed.add(name);
                    continue;
                }
                kept.add(raw);
            }

            if (removed.isEmpty()) {
                return List.of();
            }

            Files.copy(configFile, worldDir.resolve(CONFIG_NAME + ".bak"),
                    StandardCopyOption.REPLACE_EXISTING);
            String text = String.join("\n", kept);
            if (!kept.isEmpty()) {
                text += "\n";
            }
            Files.writeString(configFile, text, StandardCharsets.UTF_8);

            FdevoCarpetAddition.LOGGER.info(
                    "[fca] pruned {} obsolete setting(s) from {}: {}",
                    removed.size(), CONFIG_NAME, String.join(", ", removed));
            return removed;
        } catch (IOException e) {
            FdevoCarpetAddition.LOGGER.warn(
                    "[fca] failed to prune {}: {}", CONFIG_NAME, e.toString());
            return List.of();
        }
    }
}
