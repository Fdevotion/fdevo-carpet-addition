package com.fdevo.carpetaddition.helpers.rule.observerZone;

import com.fdevo.carpetaddition.FdevoCarpetAddition;
import com.mojang.serialization.Codec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * 世界级存档数据：只存<b>一个</b>区域（再选一次就覆盖）。
 *
 * <p>用 {@code Codec.STRING} 直接序列化成一行文本，是因为这东西的内容只有「一个区域或者没有」，
 * 为它写 RecordCodecBuilder 的收益为零；字符串格式见 {@link ObserverZoneRegion#encode()}。</p>
 *
 * <p>放在主世界的 {@code SavedDataStorage} 里（{@code server.overworld().getDataStorage()}），
 * 而不是每个维度各存一份——区域本身带维度字段，换维度再选会整体替换。</p>
 */
public class ObserverZoneData extends SavedData {

    public static final Codec<ObserverZoneData> CODEC =
            Codec.STRING.xmap(ObserverZoneData::decode, ObserverZoneData::encode);

    public static final SavedDataType<ObserverZoneData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(FdevoCarpetAddition.MOD_ID, "observer_zone"),
            ObserverZoneData::new,
            CODEC,
            DataFixTypes.LEVEL);

    private ObserverZoneRegion region;

    public static ObserverZoneData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public ObserverZoneRegion region() {
        return region;
    }

    /** 覆盖区域；{@code null} 表示清除。 */
    public void setRegion(ObserverZoneRegion region) {
        this.region = region;
        setDirty();
    }

    private static ObserverZoneData decode(String text) {
        ObserverZoneData data = new ObserverZoneData();
        data.region = ObserverZoneRegion.decode(text);
        return data;
    }

    private String encode() {
        return region == null ? "" : region.encode();
    }
}
