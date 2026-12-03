package com.fdevo.carpetaddition.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * FCA 提供给外部（FAF 的按键、命令）的入口：用准星找投影里的容器并打开它的界面。
 *
 * <p>FAF 那边通过反射调用本类的静态方法（见 FAF 的 {@code FcaBridge}），所以这里刻意不引
 * malilib 的配置类，方法签名只用 Java 基本类型，避免两个模组互相编译期依赖。</p>
 */
public final class FcaProjectionApi {

    private FcaProjectionApi() {
    }

    /** 准星对着投影容器时打开界面；返回是否真的打开了。 */
    public static boolean openTargetedContainer() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return false;
        }
        if (!ReplaceFillerClient.isRuleEnabled()) {
            // 规则没开就什么都不做：这个按键多数时候是误按，弹提示反而烦人。
            return false;
        }
        HitResult hit = minecraft.hitResult;
        if (!(hit instanceof BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK) {
            // 没对着方块也保持安静：鼠标中键本来是「选取方块」，乱弹提示很吵。
            return false;
        }
        ProjectedContainers.View view;
        try {
            view = ProjectedContainers.find(blockHit.getBlockPos());
        } catch (NoClassDefFoundError e) {
            // 没装 Litematica 时类加载会在这里炸，给一句人话而不是崩客户端
            minecraft.player.sendSystemMessage(Component.literal("[fca] 需要装 Litematica 才能读投影里的容器"));
            return false;
        } catch (Throwable t) {
            minecraft.player.sendSystemMessage(Component.literal(
                    "[fca] 读取投影容器失败：" + t.getClass().getSimpleName() + " " + t.getMessage()));
            return false;
        }
        if (view == null) {
            // 对着的方块不是投影里的容器：同样保持安静（多半只是想选取方块）。
            return false;
        }
        minecraft.setScreenAndShow(new ProjectedContainerScreen(view));
        return true;
    }

    /** 界面上左键点了一格：把它记成「被替换物」。不产生任何物品。 */
    public static void pick(ItemStack stack) {
        Minecraft minecraft = Minecraft.getInstance();
        if (stack == null || stack.isEmpty()) {
            return;
        }
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        ReplaceFillerClient.setPendingFrom(id);
        if (minecraft.player != null) {
            minecraft.player.sendSystemMessage(Component.literal(
                    "[fca] 已选好被替换物：" + id + "（主手拿替换物，再 /fsa replace 即可）"));
        }
    }
}
