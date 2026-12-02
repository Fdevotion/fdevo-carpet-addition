package com.fdevo.carpetaddition.helpers.rule.barrierRecipe;

import com.fdevo.carpetaddition.FdevoSettings;
import com.fdevo.carpetaddition.helpers.recipepack.RecipePacks;
import net.minecraft.server.MinecraftServer;

import java.util.Map;

/**
 * 「屏障方块可合成」的配方那一半：一条有序配方，按规则开关动态挂载。
 *
 * <pre>
 *   红玻璃  红玻璃  红玻璃
 *   红玻璃   基岩    红玻璃
 *   红玻璃  红玻璃  红玻璃   → 1 个屏障方块
 * </pre>
 *
 * <p>屏障在原版只能靠创造模式拿，做地图/建筑分区时经常要临时补几块；给一条「红色染色玻璃
 * 围一圈、中间一块基岩」的配方，原料都要真去挖/烧，不算白送。用染色玻璃是为了不和普通玻璃
 * 那堆常用配方混在一起。挂载机制见 {@link RecipePacks}。</p>
 */
public final class BarrierRecipe {

    /** 数据包目录名，也是 id 的 {@code file/<包名>} 部分。 */
    public static final String PACK_NAME = "fca_barrier";

    private BarrierRecipe() {
    }

    /** 让磁盘上的数据包与规则开关一致。 */
    public static void sync(MinecraftServer server) {
        RecipePacks.sync(server, PACK_NAME, FdevoSettings.barrierRecipe, buildFiles());
    }

    static Map<String, String> buildFiles() {
        Map<String, String> files = RecipePacks.files();
        files.put("data/fca/recipe/barrier.json", RECIPE);
        return files;
    }

    /** 原版 26.3 的有序配方 schema：{@code key} 里直接写物品 id 字符串。 */
    private static final String RECIPE = """
            {
              "type": "minecraft:crafting_shaped",
              "category": "misc",
              "group": "fca_barrier",
              "pattern": [
                "GGG",
                "GBG",
                "GGG"
              ],
              "key": {
                "G": "minecraft:red_stained_glass",
                "B": "minecraft:bedrock"
              },
              "result": {
                "id": "minecraft:barrier"
              }
            }
            """;
}
