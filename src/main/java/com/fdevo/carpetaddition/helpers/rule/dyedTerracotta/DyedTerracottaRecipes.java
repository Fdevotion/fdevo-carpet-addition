package com.fdevo.carpetaddition.helpers.rule.dyedTerracotta;

import com.fdevo.carpetaddition.FdevoSettings;
import com.fdevo.carpetaddition.helpers.recipepack.RecipePacks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.DyeColor;

import java.util.Map;

/**
 * 「染料陶瓦」的合成那一半：32 条无序配方，按规则开关动态挂载。
 *
 * <p>挂载机制与「为什么不用 mod 自带数据包」见 {@link RecipePacks}。这里只负责生成包内容：</p>
 * <ul>
 *   <li>16 条 {@code fca:dyed_terracotta_<颜色>}：1 陶瓦 + 1 染料 → 1 个该颜色陶瓦；</li>
 *   <li>16 条 {@code fca:recolor_terracotta_<颜色>}：8 个染色陶瓦 + 1 染料 → 8 个该颜色陶瓦。
 *       左侧原料是标签 {@code #fca:dyed_terracotta}（16 种染色陶瓦），所以 8 个格子可以混色，
 *       而且是 16 条配方而不是 16×15 条。</li>
 * </ul>
 *
 * <p>原版那条「8 陶瓦 + 1 染料 → 8 彩色陶瓦」的九宫格配方不动：一次染一块时走这条规则，
 * 量大多染时走原版。</p>
 */
public final class DyedTerracottaRecipes {

    /** 数据包目录名，也是 id 的 {@code file/<包名>} 部分。 */
    public static final String PACK_NAME = "fca_dyed_terracotta";

    private DyedTerracottaRecipes() {
    }

    /** 让磁盘上的数据包与规则开关一致。 */
    public static void sync(MinecraftServer server) {
        RecipePacks.sync(server, PACK_NAME, FdevoSettings.dyedTerracotta, buildFiles());
    }

    /** 包内容：32 条配方 + 1 个标签。单独拆出来，方便排查生成结果。 */
    static Map<String, String> buildFiles() {
        Map<String, String> files = RecipePacks.files();
        files.put("data/fca/tags/item/dyed_terracotta.json", DYED_TAG);
        for (DyeColor color : DyeColor.values()) {
            String name = color.getSerializedName();
            files.put("data/fca/recipe/dyed_terracotta_" + name + ".json", plainRecipe(name));
            files.put("data/fca/recipe/recolor_terracotta_" + name + ".json", recolorRecipe(name));
        }
        return files;
    }

    /** 普通陶瓦 + 染料 → 该颜色的陶瓦。 */
    private static String plainRecipe(String colorName) {
        return """
                {
                  "type": "minecraft:crafting_shapeless",
                  "category": "building",
                  "group": "fca_dyed_terracotta",
                  "ingredients": [
                    "minecraft:terracotta",
                    "minecraft:%s_dye"
                  ],
                  "result": {
                    "id": "minecraft:%s_terracotta"
                  }
                }
                """.formatted(colorName, colorName);
    }

    /**
     * 8 个染色陶瓦 + 1 染料 → 8 个目标颜色的陶瓦（整组改色）。
     *
     * <p>8 个陶瓦 + 1 个染料正好铺满 3×3，和原版「8 陶瓦 + 1 染料 → 8 彩色陶瓦」的手感一致。</p>
     */
    private static String recolorRecipe(String colorName) {
        return """
                {
                  "type": "minecraft:crafting_shapeless",
                  "category": "building",
                  "group": "fca_recolor_terracotta",
                  "ingredients": [
                    "#fca:dyed_terracotta",
                    "#fca:dyed_terracotta",
                    "#fca:dyed_terracotta",
                    "#fca:dyed_terracotta",
                    "#fca:dyed_terracotta",
                    "#fca:dyed_terracotta",
                    "#fca:dyed_terracotta",
                    "#fca:dyed_terracotta",
                    "minecraft:%s_dye"
                  ],
                  "result": {
                    "id": "minecraft:%s_terracotta",
                    "count": 8
                  }
                }
                """.formatted(colorName, colorName);
    }

    /** 16 种染色陶瓦的标签，改色配方用它当左侧原料。 */
    private static final String DYED_TAG = """
            {
              "values": [
                "minecraft:white_terracotta",
                "minecraft:orange_terracotta",
                "minecraft:magenta_terracotta",
                "minecraft:light_blue_terracotta",
                "minecraft:yellow_terracotta",
                "minecraft:lime_terracotta",
                "minecraft:pink_terracotta",
                "minecraft:gray_terracotta",
                "minecraft:light_gray_terracotta",
                "minecraft:cyan_terracotta",
                "minecraft:purple_terracotta",
                "minecraft:blue_terracotta",
                "minecraft:brown_terracotta",
                "minecraft:green_terracotta",
                "minecraft:red_terracotta",
                "minecraft:black_terracotta"
              ]
            }
            """;
}
