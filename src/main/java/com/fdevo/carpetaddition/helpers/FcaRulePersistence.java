package com.fdevo.carpetaddition.helpers;

import com.fdevo.carpetaddition.FdevoCarpetAddition;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * 把规则值写进配置文件，让「改一次就一直有效」。
 *
 * <p>为什么需要这个：{@code /fca <规则> <值>} 和 {@code /carpet <规则> <值>} 都只改内存里的值，
 * 重进世界就回到默认。Carpet 自己的 {@code /carpet setDefault} 在老版本里改的是「默认值」，
 * 在 26.3 里则会往世界的 {@code carpet.conf} 里落一行，很容易让人以为没生效（规则仍然显示
 * 「modified value」）。所以 {@code /fca} 这边干脆自己写盘，语义明确：</p>
 *
 * <ul>
 *   <li>{@link #persistWorld} —— 写 {@code <世界目录>/carpet.conf}，只对当前世界生效，
 *       重进世界、重启服务器都保留；</li>
 *   <li>{@link #persistDefault} —— 写 {@code config/carpet/default_carpet.conf}，
 *       给「没有自己 carpet.conf 的世界」当默认值。</li>
 * </ul>
 *
 * <p>写盘格式和 Carpet 完全一致：一行一条 {@code 规则名 值}，{@code #} 开头是注释。
 * 已存在的同名行会被替换（而不是再追加一行），避免同一个规则出现两个值。</p>
 */
public final class FcaRulePersistence {

    /** Carpet 主管理器的世界配置文件名。 */
    private static final String CARPET_CONFIG = "carpet.conf";
    /** 全局默认配置目录（相对 config 目录）。 */
    private static final String DEFAULT_CONFIG_DIR = "carpet";
    /** 全局默认配置文件名。 */
    private static final String DEFAULT_CONFIG = "default_carpet.conf";
    /** 新建默认配置文件时写在开头的说明（与 Carpet 自己的措辞一致）。 */
    private static final String DEFAULT_HEADER =
            "# 这里写的是「世界没有自己的 carpet.conf 时」使用的默认值；"
                    + "世界一旦有自己的 carpet.conf，本文件就被完全忽略。";

    private FcaRulePersistence() {
    }

    /**
     * 把 {@code 规则名 值} 写进当前世界的 {@code carpet.conf}。
     *
     * @return 写成功返回 true；IO 出错返回 false（调用方只提示，不打断命令）
     */
    public static boolean persistWorld(MinecraftServer server, String rule, String value) {
        if (server == null) {
            return false;
        }
        Path conf = server.getWorldPath(LevelResource.ROOT).resolve(CARPET_CONFIG);
        return write(conf, rule, value, null);
    }

    /**
     * 把 {@code 规则名 值} 写进全局默认配置，供没有自己 {@code carpet.conf} 的世界使用。
     *
     * @return 写成功返回 true
     */
    public static boolean persistDefault(String rule, String value) {
        Path dir = FabricLoader.getInstance().getConfigDir().resolve(DEFAULT_CONFIG_DIR);
        return write(dir.resolve(DEFAULT_CONFIG), rule, value, DEFAULT_HEADER);
    }

    /**
     * 写入或替换一行配置。
     *
     * @param file   目标文件
     * @param rule   规则名（写在行首）
     * @param value  值
     * @param header 文件不存在时先写这一行（可空）
     */
    private static boolean write(Path file, String rule, String value, String header) {
        try {
            Path parent = file.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }

            List<String> lines = Files.isRegularFile(file)
                    ? new ArrayList<>(Files.readAllLines(file, StandardCharsets.UTF_8))
                    : new ArrayList<>();

            // 早先用 PowerShell 写过的配置首行可能带 BOM，Carpet 会把 BOM 当成规则名的一部分，
            // 日志里就是 "Carpet Mod Setting ﻿# is not a valid rule - ignoring..."。读进来先剥掉。
            if (!lines.isEmpty() && lines.get(0).startsWith("\uFEFF")) {
                lines.set(0, lines.get(0).substring(1));
            }

            // 旧的同名行先摘掉（Carpet 允许大小写不一致，这里也按忽略大小写比）。
            lines.removeIf(line -> ruleNameOf(line).equalsIgnoreCase(rule));
            lines.add(rule + " " + value);

            if (header != null) {
                boolean hasHeader = lines.stream()
                        .anyMatch(line -> line.startsWith("#") && line.contains("default"));
                if (!hasHeader) {
                    lines.add(0, header);
                }
            }

            Files.write(file, lines, StandardCharsets.UTF_8);
            return true;
        } catch (IOException e) {
            FdevoCarpetAddition.LOGGER.warn(
                    "[fca] failed to persist '{} = {}' into {}: {}",
                    rule, value, file, e.toString());
            return false;
        }
    }

    /** 取一行配置的规则名；注释行/空行返回空串。 */
    private static String ruleNameOf(String rawLine) {
        String line = rawLine.strip();
        if (line.startsWith("\uFEFF")) {
            line = line.substring(1).strip();
        }
        if (line.isEmpty() || line.startsWith("#")) {
            return "";
        }
        int space = line.indexOf(' ');
        return space < 0 ? line : line.substring(0, space).strip();
    }
}
