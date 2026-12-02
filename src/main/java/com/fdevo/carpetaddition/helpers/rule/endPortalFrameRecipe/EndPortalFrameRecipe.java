package com.fdevo.carpetaddition.helpers.rule.endPortalFrameRecipe;

import com.fdevo.carpetaddition.FdevoSettings;
import com.fdevo.carpetaddition.helpers.recipepack.RecipePacks;
import net.minecraft.server.MinecraftServer;

import java.util.Map;

/**
 * 「末地传送门框架可合成」的配方那一半：一条有序配方，按规则开关动态挂载。
 *
 * <pre>
 *   末影之眼  末影之眼  末影之眼
 *   黑曜石    下界之星  黑曜石
 *   末地石    末地石    末地石   → 1 个末地传送门框架
 * </pre>
 *
 * <p>挂载机制与「为什么不用 mod 自带数据包」见 {@link RecipePacks}。</p>
 */
public final class EndPortalFrameRecipe {

    /** 数据包目录名，也是 id 的 {@code file/<包名>} 部分。 */
    public static final String PACK_NAME = "fca_end_portal_frame";

    private EndPortalFrameRecipe() {
    }

    /** 让磁盘上的数据包与规则开关一致。 */
    public static void sync(MinecraftServer server) {
        RecipePacks.sync(server, PACK_NAME, FdevoSettings.endPortalFrameRecipe, buildFiles());
    }

    static Map<String, String> buildFiles() {
        Map<String, String> files = RecipePacks.files();
        files.put("data/fca/recipe/end_portal_frame.json", RECIPE);
        return files;
    }

    /** 原版 26.3 的有序配方 schema：{@code key} 里直接写物品 id 字符串，不用 {@code {"item": ...}}。 */
    private static final String RECIPE = """
            {
              "type": "minecraft:crafting_shaped",
              "category": "misc",
              "group": "fca_end_portal_frame",
              "pattern": [
                "EEE",
                "ONO",
                "SSS"
              ],
              "key": {
                "E": "minecraft:ender_eye",
                "O": "minecraft:obsidian",
                "N": "minecraft:nether_star",
                "S": "minecraft:end_stone"
              },
              "result": {
                "id": "minecraft:end_portal_frame"
              }
            }
            """;
}
