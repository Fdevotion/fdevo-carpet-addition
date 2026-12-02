package com.fdevo.carpetaddition.helpers.recipepack;

import com.fdevo.carpetaddition.FdevoCarpetAddition;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * 「按规则开关挂载/卸载世界级数据包」的公共实现。
 *
 * <p>为什么不把配方写进 mod 自带的数据包：Fabric 的 mod 数据永远是激活的，写进去就永远看得见，
 * 做不到「未启用规则时不显示该配方」。26.3 的 {@code RecipeManager} 也没有运行期加配方的公开入口
 * （只有 {@code finalizeRecipeLoading}），所以走原版最正统的那条路——把配方当成一个
 * <b>世界级数据包</b>放进 {@code <世界目录>/datapacks/}，要显示就建、要隐藏就删，再用
 * {@code PackRepository#reload} + {@code MinecraftServer#reloadResources} 让原版重新加载。
 * 这样配方书、JEI、{@code /recipe give} 看到的是同一份数据。</p>
 *
 * <p>每个包自带一个版本戳 {@code fca-pack.stamp}（模组名 + 版本）：模组升级后配方可能增减，
 * 光看「包在不在」会留着上一版的孤儿配方，所以版本对不上就整包重建。重建前先删干净，
 * 避免新版本比旧版本少几个文件时留下残骸。</p>
 */
public final class RecipePacks {

    private static final Logger LOGGER = LoggerFactory.getLogger("fdevo-carpet-addition");
    private static final String STAMP_FILE = "fca-pack.stamp";
    /** 26.3 的 {@code version.json → pack_version.data_major}。 */
    private static final int DATA_PACK_FORMAT = 121;

    private RecipePacks() {
    }

    /** 建一个空的「相对路径 → 文件内容」表，顺序稳定，便于排查。 */
    public static Map<String, String> files() {
        return new LinkedHashMap<>();
    }

    /**
     * 让磁盘上的数据包与规则开关一致；只在状态真的变化（或模组版本变了）时才触发资源重载。
     *
     * @param packName 数据包目录名，也是 id 的 {@code file/<包名>} 部分
     * @param wanted   规则当前是否为开
     * @param files    包内文件表（路径用 {@code /} 分隔，条目数用于日志）
     */
    public static void sync(MinecraftServer server, String packName, boolean wanted, Map<String, String> files) {
        Path packDir = server.getWorldPath(LevelResource.ROOT)
                .resolve("datapacks")
                .resolve(packName);
        boolean present = Files.isDirectory(packDir);
        boolean stale = present && wanted && isStale(packDir);
        if (wanted == present && !stale) {
            return;
        }
        try {
            if (wanted) {
                deletePack(packDir);
                writePack(packDir, files);
            } else {
                deletePack(packDir);
            }
        } catch (IOException error) {
            LOGGER.warn("[fca] could not {} the data pack {} at {}", wanted ? "write" : "remove", packName, packDir, error);
            return;
        }
        reload(server, packName, wanted);
        LOGGER.info("[fca] data pack {} {} ({} file(s))", packName, wanted ? "enabled" : "disabled", files.size());
    }

    private static void writePack(Path packDir, Map<String, String> files) throws IOException {
        Files.createDirectories(packDir);
        Files.writeString(packDir.resolve("pack.mcmeta"), packMeta(packDir.getFileName().toString()), StandardCharsets.UTF_8);
        Files.writeString(packDir.resolve(STAMP_FILE), stamp(), StandardCharsets.UTF_8);
        for (Map.Entry<String, String> entry : files.entrySet()) {
            Path target = packDir.resolve(entry.getKey());
            Files.createDirectories(target.getParent());
            Files.writeString(target, entry.getValue(), StandardCharsets.UTF_8);
        }
    }

    /**
     * 26.x 的包元数据：只写 {@code pack_format} 会被判「声明支持比 81 更新的版本，却缺 min_format/max_format」
     * 并走 fallback 解析（能读，但每次开服刷一条 WARN）。三个字段都写，且都取同一个精确值，不做跨版本投机。
     */
    private static String packMeta(String description) {
        return """
                {
                  "pack": {
                    "description": "%s",
                    "pack_format": %d,
                    "min_format": %d,
                    "max_format": %d
                  }
                }
                """.formatted(description, DATA_PACK_FORMAT, DATA_PACK_FORMAT, DATA_PACK_FORMAT);
    }

    private static String stamp() {
        return FdevoCarpetAddition.MOD_ID + " " + FdevoCarpetAddition.version();
    }

    private static boolean isStale(Path packDir) {
        Path stamp = packDir.resolve(STAMP_FILE);
        if (!Files.isRegularFile(stamp)) {
            return true;
        }
        try {
            return !stamp().equals(Files.readString(stamp, StandardCharsets.UTF_8).strip());
        } catch (IOException error) {
            return true;
        }
    }

    private static void deletePack(Path packDir) throws IOException {
        if (!Files.isDirectory(packDir)) {
            return;
        }
        try (Stream<Path> paths = Files.walk(packDir)) {
            List<Path> doomed = paths.sorted(Comparator.reverseOrder()).toList();
            for (Path path : doomed) {
                Files.deleteIfExists(path);
            }
        }
    }

    private static void reload(MinecraftServer server, String packName, boolean enable) {
        String packId = "file/" + packName;
        PackRepository repository = server.getPackRepository();
        repository.reload();
        List<String> selected = new ArrayList<>(repository.getSelectedIds());
        if (enable) {
            if (!selected.contains(packId)) {
                selected.add(packId);
            }
        } else {
            selected.remove(packId);
        }
        repository.setSelected(selected);
        server.reloadResources(selected);
    }
}
