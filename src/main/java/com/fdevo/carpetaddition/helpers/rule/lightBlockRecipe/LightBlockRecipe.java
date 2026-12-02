package com.fdevo.carpetaddition.helpers.rule.lightBlockRecipe;

import com.fdevo.carpetaddition.FdevoSettings;
import com.fdevo.carpetaddition.helpers.recipepack.RecipePacks;
import net.minecraft.server.MinecraftServer;

import java.util.Map;

/**
 * 「光源方块可合成」的配方那一半：一条无序配方，按规则开关动态挂载。
 *
 * <p>原料是六种发光方块**各一个**——荧石、菌光体、海晶灯，加上青蛙吃岩浆怪掉的那三种蛙明灯
 * （赭黄 / 珠光 / 青翠）。六种都要到手才算凑齐，所以这条配方不是「拿一块荧石换光源方块」，
 * 而是「集齐六种照明装饰」。挂载机制见 {@link RecipePacks}。</p>
 */
public final class LightBlockRecipe {

    /** 数据包目录名，也是 id 的 {@code file/<包名>} 部分。 */
    public static final String PACK_NAME = "fca_light_block";

    private LightBlockRecipe() {
    }

    /** 让磁盘上的数据包与规则开关一致。 */
    public static void sync(MinecraftServer server) {
        RecipePacks.sync(server, PACK_NAME, FdevoSettings.lightBlockRecipe, buildFiles());
    }

    static Map<String, String> buildFiles() {
        Map<String, String> files = RecipePacks.files();
        files.put("data/fca/recipe/light.json", RECIPE);
        return files;
    }

    /** 无序配方：六种发光方块各一个 → 1 个光源方块。 */
    private static final String RECIPE = """
            {
              "type": "minecraft:crafting_shapeless",
              "category": "misc",
              "group": "fca_light_block",
              "ingredients": [
                "minecraft:glowstone",
                "minecraft:shroomlight",
                "minecraft:sea_lantern",
                "minecraft:ochre_froglight",
                "minecraft:verdant_froglight",
                "minecraft:pearlescent_froglight"
              ],
              "result": {
                "id": "minecraft:light"
              }
            }
            """;
}
