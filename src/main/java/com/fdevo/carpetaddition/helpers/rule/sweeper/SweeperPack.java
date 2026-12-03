package com.fdevo.carpetaddition.helpers.rule.sweeper;

import com.fdevo.carpetaddition.FdevoCarpetAddition;
import com.fdevo.carpetaddition.FdevoSettings;
import com.fdevo.carpetaddition.helpers.recipepack.RecipePacks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 扫地机数据包（{@code sweeper_dp}）的挂载器。
 *
 * <p>扫地机的行为完全交给数据包：定时清理、Boss 血条倒计时、聊天提示、抬头下蹲开菜单、
 * 每个玩家的静音标签、矿车/船白名单，都是 {@code sweeper_dp} 里的函数在做。这里只做三件事：</p>
 * <ol>
 *   <li>规则打开 → 把 jar 里带的这份数据包写进 {@code <世界>/datapacks/fca_sweeper/} 并让原版重载；</li>
 *   <li>重载完成后调 {@code sweeper:start} 启动循环（间隔、提示开关全部用数据包自己的设置，
 *       游戏内抬头下蹲开菜单就能改，不再暴露成 mod 规则）；</li>
 *   <li>规则关掉 → 先停掉 1 秒循环与血条，再把包删掉，保证「关」是真的关。</li>
 * </ol>
 *
 * <p>为什么不用 mod 自带的数据包常驻：Fabric 的 mod 数据永远激活，做不到「规则关掉就彻底不跑」。
 * 走世界级数据包 + {@link RecipePacks} 那套「建/删 + 重载」的流程，和配方类规则一致。</p>
 */
public final class SweeperPack {

    /** 世界数据包目录名，也是包 id 的 {@code file/<名字>} 部分。 */
    public static final String PACK_NAME = "fca_sweeper";

    /** 数据包自己的记分板目标，关规则时一起清掉，保证下次安装是干净的。 */
    private static final List<String> OBJECTIVES = List.of(
            "sweeper.interval", "sweeper.countdown", "sweeper.state", "sweeper.killed",
            "sweeper.trigger", "sweeper.pitch");

    private static final String BOSSBAR = "sweeper:countdown";

    /** 关掉规则时自己播的聊天提示（数据包的 stop 函数此时可能已经不可见）。 */
    private static final String OFF_MESSAGE = "[{\"text\":\"[扫地机] \",\"color\":\"gold\"},{\"text\":\"已关闭\",\"color\":\"red\"}]";

    /** jar 内 {@code /sweeper_datapack/} 下的条目（相对路径用 {@code /}）。 */
    private static final List<String> FILES = List.of(
            "data/minecraft/tags/function/load.json",
            "data/minecraft/tags/function/tick.json",
            "data/sweeper/function/boot.mcfunction",
            "data/sweeper/function/gesture_check.mcfunction",
            "data/sweeper/function/gesture_trigger.mcfunction",
            "data/sweeper/function/load.mcfunction",
            "data/sweeper/function/loop.mcfunction",
            "data/sweeper/function/menu.mcfunction",
            "data/sweeper/function/on_trigger.mcfunction",
            "data/sweeper/function/reset_timer.mcfunction",
            "data/sweeper/function/resume.mcfunction",
            "data/sweeper/function/start.mcfunction",
            "data/sweeper/function/stop.mcfunction",
            "data/sweeper/function/sweep.mcfunction",
            "data/sweeper/function/tick.mcfunction",
            "data/sweeper/function/toggle.mcfunction",
            "data/sweeper/function/interval/10s.mcfunction",
            "data/sweeper/function/interval/1min.mcfunction",
            "data/sweeper/function/interval/2min.mcfunction",
            "data/sweeper/function/interval/30s.mcfunction",
            "data/sweeper/function/interval/3min.mcfunction",
            "data/sweeper/function/interval/4min.mcfunction",
            "data/sweeper/function/interval/5min.mcfunction",
            "data/sweeper/predicate/is_sneaking.json",
            "data/sweeper/predicate/whitelist.json");

    private SweeperPack() {
    }

    /** 让磁盘上的数据包与规则状态一致（幂等，可以反复调）。 */
    public static void sync(MinecraftServer server) {
        if (server == null) {
            return;
        }
        if (FdevoSettings.fdevoSweeper) {
            RecipePacks.sync(server, PACK_NAME, true, files());
            // 数据包的 load 是在这次资源重载里跑的（它会按上次保存的开关恢复）；
            // 紧接着我们把开关压回「待机」：每次进入世界都不自动开扫地机。
            // 要开：抬头看天 + 下蹲打开面板点 [开启]，或 /fca sweeper on。
            server.execute(() -> {
                if (server.isRunning() && FdevoSettings.fdevoSweeper) {
                    run(server, "function sweeper:boot");
                }
            });
            return;
        }
        // 关：包不在就没必要发一堆「Unknown objective / No bossbar」的命令，直接收工。
        if (!isInstalled(server)) {
            return;
        }
        // 先用我们自己的命令停下循环（不依赖数据包的 stop 函数——重载途中它可能已经不可见），
        // 再抹掉记分板与血条，最后才删包。
        run(server, "scoreboard players set #state sweeper.state 0");
        run(server, "schedule clear sweeper:loop");
        run(server, "bossbar set " + BOSSBAR + " visible false");
        run(server, "tellraw @a " + OFF_MESSAGE);
        cleanUp(server);
        RecipePacks.sync(server, PACK_NAME, false, files());
    }

    /**
     * 规则被玩家打开时用：装好数据包之后**立刻启动**扫地机。
     *
     * <p>和 {@link #sync} 的区别只在这一步——进世界时是待机（{@code sweeper:boot}），
     * 玩家主动打开规则（{@code /fca sweeper on}）就该直接开工，不然还得再点一次菜单。</p>
     */
    public static void syncAndStart(MinecraftServer server) {
        if (server == null) {
            return;
        }
        if (!FdevoSettings.fdevoSweeper) {
            sync(server);
            return;
        }
        RecipePacks.sync(server, PACK_NAME, true, files());
        server.execute(() -> {
            if (server.isRunning() && FdevoSettings.fdevoSweeper) {
                run(server, "function sweeper:start");
            }
        });
    }

    /** {@code /fca sweeper now}：直接调数据包的清理函数，返回是否执行成功。 */
    public static boolean sweepNow(MinecraftServer server) {
        if (server == null || !isInstalled(server)) {
            return false;
        }
        run(server, "function sweeper:sweep");
        return true;
    }

    /** 数据包是否已经落在世界目录里（规则关的时候为 false）。 */
    public static boolean isInstalled(MinecraftServer server) {
        return Files.isDirectory(packDir(server));
    }

    /** 关规则时顺手把数据包留下的记分板与血条抹掉，下次安装才不会撞「已经存在」。 */
    private static void cleanUp(MinecraftServer server) {
        run(server, "bossbar remove " + BOSSBAR);
        for (String objective : OBJECTIVES) {
            run(server, "scoreboard objectives remove " + objective);
        }
    }

    private static void run(MinecraftServer server, String command) {
        try {
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command);
        } catch (RuntimeException error) {
            FdevoCarpetAddition.LOGGER.warn("[fca] sweeper command failed: {}", command, error);
        }
    }

    private static Path packDir(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("datapacks").resolve(PACK_NAME);
    }

    /** 把 jar 里的数据包读成「相对路径 → 内容」表，交给 {@link RecipePacks} 落盘。 */
    private static Map<String, String> files() {
        Map<String, String> files = new LinkedHashMap<>();
        for (String path : FILES) {
            String content = read(path);
            if (content == null) {
                FdevoCarpetAddition.LOGGER.warn("[fca] sweeper data pack is missing {}", path);
                continue;
            }
            files.put(path, content);
        }
        return files;
    }

    private static String read(String path) {
        try (InputStream stream = SweeperPack.class.getResourceAsStream("/sweeper_datapack/" + path)) {
            if (stream == null) {
                return null;
            }
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException error) {
            return null;
        }
    }
}
