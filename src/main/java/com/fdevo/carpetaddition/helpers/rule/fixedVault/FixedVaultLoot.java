package com.fdevo.carpetaddition.helpers.rule.fixedVault;

import com.fdevo.carpetaddition.FdevoCarpetAddition;
import com.fdevo.carpetaddition.FdevoSettings;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * 「固定宝库产出」规则的值解析。
 *
 * <p>规则值是字符串：空 = 原版随机，非空 = 那个物品 id。解析失败（打错字、没这个物品）
 * 时返回 {@link ItemStack#EMPTY}，也就是按原版处理；同时留一条警告，避免「填了但看起来没变化」
 * 却查不到原因。</p>
 */
public final class FixedVaultLoot {
    private static String cachedId = "";
    private static ItemStack cachedStack = ItemStack.EMPTY;
    private static boolean warned = false;

    private FixedVaultLoot() {
    }

    /** 当前规则指定的产出物品；空栈表示按原版随机产出。 */
    public static ItemStack stack() {
        String raw = FdevoSettings.fixedVaultLoot;

        if (raw == null) {
            return ItemStack.EMPTY;
        }

        String id = raw.trim();

        // Carpet 把字符串规则按原样存下来：`/fca fixedVaultLoot ""` 会变成两个引号字符，
        // 而不是空串。这里把这种「看起来是空」的写法也当成默认值，否则玩家一清空就变成
        // 「不认识的物品 id」。
        if (id.isEmpty() || id.equals("\"\"") || id.equals("''")) {
            return ItemStack.EMPTY;
        }

        if (id.equals(cachedId)) {
            return cachedStack;
        }

        cachedId = id;
        cachedStack = resolve(id);

        if (cachedStack.isEmpty()) {
            if (!warned) {
                warned = true;
                FdevoCarpetAddition.LOGGER.warn(
                        "fixedVaultLoot: unknown item id \"{}\", vault keeps vanilla random loot", id);
            }
        } else {
            warned = false;
        }

        return cachedStack;
    }

    /** 规则是否处于「固定产出」状态。 */
    public static boolean active() {
        return !stack().isEmpty();
    }

    /** 解锁时弹出来的奖励列表；固定产出时只有一个。 */
    public static List<ItemStack> ejectList() {
        ItemStack fixed = stack();
        return fixed.isEmpty() ? List.of() : List.of(fixed.copy());
    }

    /** 未解锁时宝库外面循环展示的预览物品。 */
    public static ItemStack displayItem() {
        ItemStack fixed = stack();
        return fixed.isEmpty() ? ItemStack.EMPTY : fixed.copy();
    }

    private static ItemStack resolve(String id) {
        Identifier identifier = id.indexOf(':') >= 0 ? Identifier.tryParse(id) : Identifier.tryParse("minecraft:" + id);

        if (identifier == null) {
            return ItemStack.EMPTY;
        }

        return BuiltInRegistries.ITEM.get(identifier)
                .map(holder -> new ItemStack(holder.value()))
                .orElse(ItemStack.EMPTY);
    }
}
