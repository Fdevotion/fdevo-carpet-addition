package com.fdevo.carpetaddition.helpers.rule.endGateway;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * 「龙蛋折跃门」的持久化档案：哪个位置摆的是哪个名字的龙蛋、已经生成的折跃门叫什么名字、
 * 显示什么颜色、有没有和同名的那扇门互相配对。
 *
 * <p>为什么名字要单独存：龙蛋是普通方块，没有方块实体，摆下去之后名字就丢了；
 * 折跃门的方块实体又只有 {@code exitPortal}/{@code age} 这些原版字段，塞不进自定义标记。
 * 所以把「位置 → 名字」这张表放进世界存档（{@code data/fdevo/egg_gateways.dat}），
 * 服务端重启后光柱颜色和配对关系都还在。</p>
 *
 * <p>名字是任意的（铁砧改成什么就是什么），配对规则是「同维度里未配对的同名门两两配对」；
 * 颜色由名字算出来（{@link #colorFor(String)}），所以同名两扇门永远是同一个颜色，
 * 不同名字一般也会不一样，不需要另外配置。</p>
 *
 * <p>键统一用「维度id@x,y,z」字符串，因为同一个世界可能在不同维度各摆门。
 * 数据量很小（每个门一条记录），列表 form 存盘，读的时候建索引，查询都是 O(1)。</p>
 */
public final class EggGatewayStore extends SavedData {

    /**
     * 名字字段。旧存档里存的是 {@code kind}（{@code "MAX"} / {@code "MIN"}），
     * 读到老数据时直接当名字用，免得升级后红蓝门突然失去配对。
     */
    private static final MapCodec<String> NAME_FIELD = Codec.mapPair(
                    Codec.STRING.optionalFieldOf("name", ""),
                    Codec.STRING.optionalFieldOf("kind", ""))
            .xmap(pair -> pair.getFirst().isEmpty() ? pair.getSecond() : pair.getFirst(),
                    name -> Pair.of(name, ""));

    /** 摆好的、还没被点火变成折跃门的龙蛋。 */
    public record EggEntry(String dimension, BlockPos pos, String name) {

        public static final Codec<EggEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("dimension").forGetter(EggEntry::dimension),
                BlockPos.CODEC.fieldOf("pos").forGetter(EggEntry::pos),
                NAME_FIELD.forGetter(EggEntry::name)
        ).apply(instance, EggEntry::new));
    }

    /** 已经生成的折跃门；{@code exit} 为空表示还没找到同名的那一半。 */
    public record GatewayEntry(String dimension, BlockPos pos, String name, int color, Optional<BlockPos> exit) {

        public static final Codec<GatewayEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("dimension").forGetter(GatewayEntry::dimension),
                BlockPos.CODEC.fieldOf("pos").forGetter(GatewayEntry::pos),
                NAME_FIELD.forGetter(GatewayEntry::name),
                Codec.INT.optionalFieldOf("color", 0).forGetter(GatewayEntry::color),
                BlockPos.CODEC.optionalFieldOf("exit").forGetter(GatewayEntry::exit)
        ).apply(instance, GatewayEntry::new));

        public GatewayEntry {
            // 老存档里没有 color：按名字补算一个，保证同名同色。
            if (color == 0 && !name.isEmpty()) {
                color = EggGatewayStore.colorFor(name);
            }
        }

        public boolean paired() {
            return exit.isPresent();
        }
    }

    public static final Codec<EggGatewayStore> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            EggEntry.CODEC.listOf().fieldOf("eggs").forGetter(EggGatewayStore::eggs),
            GatewayEntry.CODEC.listOf().fieldOf("gateways").forGetter(EggGatewayStore::gateways)
    ).apply(instance, EggGatewayStore::new));

    public static final SavedDataType<EggGatewayStore> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath("fdevo", "egg_gateways"),
            EggGatewayStore::new,
            CODEC,
            DataFixTypes.LEVEL);

    private final List<EggEntry> eggs = new ArrayList<>();
    private final List<GatewayEntry> gateways = new ArrayList<>();
    private final Map<String, EggEntry> eggsByPos = new HashMap<>();
    private final Map<String, GatewayEntry> gatewaysByPos = new HashMap<>();

    public EggGatewayStore() {
    }

    public EggGatewayStore(List<EggEntry> eggs, List<GatewayEntry> gateways) {
        this.eggs.addAll(eggs);
        this.gateways.addAll(gateways);
        rebuildIndex();
    }

    /** 存档统一放主世界，避免下界/末地各自一份。 */
    public static EggGatewayStore get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    /** 物品有非空自定义名就返回它（去首尾空白），否则返回 null。 */
    public static String nameOf(ItemStack stack) {
        var customName = stack.get(DataComponents.CUSTOM_NAME);
        if (customName == null) {
            return null;
        }
        String text = customName.getString().trim();
        return text.isEmpty() ? null : text;
    }

    /** 名字 → 固定颜色（ARGB）：同名永远同色，不同名字基本不会撞。 */
    public static int colorFor(String name) {
        float hue = Math.floorMod(name.hashCode(), 360) / 360.0F;
        return 0xFF000000 | hsbToRgb(hue, 0.72F, 1.0F);
    }

    private static int hsbToRgb(float hue, float saturation, float brightness) {
        float h = hue * 6.0F;
        int sector = (int) Math.floor(h);
        float f = h - sector;
        float p = brightness * (1.0F - saturation);
        float q = brightness * (1.0F - saturation * f);
        float t = brightness * (1.0F - saturation * (1.0F - f));
        float r;
        float g;
        float b;
        switch (Math.floorMod(sector, 6)) {
            case 0 -> {
                r = brightness;
                g = t;
                b = p;
            }
            case 1 -> {
                r = q;
                g = brightness;
                b = p;
            }
            case 2 -> {
                r = p;
                g = brightness;
                b = t;
            }
            case 3 -> {
                r = p;
                g = q;
                b = brightness;
            }
            case 4 -> {
                r = t;
                g = p;
                b = brightness;
            }
            default -> {
                r = brightness;
                g = p;
                b = q;
            }
        }
        return ((int) (r * 255.0F) << 16) | ((int) (g * 255.0F) << 8) | (int) (b * 255.0F);
    }

    private static String key(String dimension, BlockPos pos) {
        return dimension + "@" + pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    private void rebuildIndex() {
        eggsByPos.clear();
        gatewaysByPos.clear();
        for (EggEntry entry : eggs) {
            eggsByPos.put(key(entry.dimension(), entry.pos()), entry);
        }
        for (GatewayEntry entry : gateways) {
            gatewaysByPos.put(key(entry.dimension(), entry.pos()), entry);
        }
    }

    private List<EggEntry> eggs() {
        return eggs;
    }

    private List<GatewayEntry> gateways() {
        return gateways;
    }

    public void putEgg(String dimension, BlockPos pos, String name) {
        removeEgg(dimension, pos);
        EggEntry entry = new EggEntry(dimension, pos, name);
        eggs.add(entry);
        eggsByPos.put(key(dimension, pos), entry);
        setDirty();
    }

    public String eggName(String dimension, BlockPos pos) {
        EggEntry entry = eggsByPos.get(key(dimension, pos));
        return entry == null ? null : entry.name();
    }

    public void removeEgg(String dimension, BlockPos pos) {
        EggEntry removed = eggsByPos.remove(key(dimension, pos));
        if (removed != null) {
            eggs.remove(removed);
            setDirty();
        }
    }

    public Optional<GatewayEntry> gateway(String dimension, BlockPos pos) {
        return Optional.ofNullable(gatewaysByPos.get(key(dimension, pos)));
    }

    public void putGateway(String dimension, BlockPos pos, String name, int color, BlockPos exit) {
        removeGateway(dimension, pos);
        GatewayEntry entry = new GatewayEntry(dimension, pos, name, color, Optional.ofNullable(exit));
        gateways.add(entry);
        gatewaysByPos.put(key(dimension, pos), entry);
        setDirty();
    }

    public void removeGateway(String dimension, BlockPos pos) {
        GatewayEntry removed = gatewaysByPos.remove(key(dimension, pos));
        if (removed != null) {
            gateways.remove(removed);
            setDirty();
        }
    }

    /** 找同维度里最近的一扇「同名、还没配对」的折跃门，用来和新建的门互相连上。 */
    public Optional<GatewayEntry> findUnpairedPartner(String dimension, BlockPos pos, String name) {
        GatewayEntry best = null;
        double bestDistance = Double.MAX_VALUE;
        for (GatewayEntry entry : gateways) {
            if (entry.paired() || !entry.dimension().equals(dimension) || !entry.name().equals(name)) {
                continue;
            }
            double dx = pos.getX() - entry.pos().getX();
            double dy = pos.getY() - entry.pos().getY();
            double dz = pos.getZ() - entry.pos().getZ();
            double distance = dx * dx + dy * dy + dz * dz;
            if (distance < bestDistance) {
                bestDistance = distance;
                best = entry;
            }
        }
        return Optional.ofNullable(best);
    }
}
