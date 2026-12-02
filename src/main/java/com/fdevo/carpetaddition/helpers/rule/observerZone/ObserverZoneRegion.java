package com.fdevo.carpetaddition.helpers.rule.observerZone;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * 一个轴对齐的立方体区域，记在一个维度里。
 *
 * <p>构造时就把两个对角点规范化成 min / max，后面的 {@link #contains} 只做三次比较，
 * 因为它会被侦测器的每一次信号查询、每一次邻居更新调到——不能在里面排序或分配对象。</p>
 */
public record ObserverZoneRegion(ResourceKey<Level> dimension, BlockPos min, BlockPos max) {

    public static ObserverZoneRegion fromCorners(ResourceKey<Level> dimension, BlockPos a, BlockPos b) {
        return new ObserverZoneRegion(
                dimension,
                new BlockPos(
                        Math.min(a.getX(), b.getX()),
                        Math.min(a.getY(), b.getY()),
                        Math.min(a.getZ(), b.getZ())),
                new BlockPos(
                        Math.max(a.getX(), b.getX()),
                        Math.max(a.getY(), b.getY()),
                        Math.max(a.getZ(), b.getZ())));
    }

    public boolean contains(ResourceKey<Level> otherDimension, BlockPos pos) {
        if (!dimension.equals(otherDimension)) {
            return false;
        }
        return pos.getX() >= min.getX() && pos.getX() <= max.getX()
                && pos.getY() >= min.getY() && pos.getY() <= max.getY()
                && pos.getZ() >= min.getZ() && pos.getZ() <= max.getZ();
    }

    /** 体积（方块数）。大区域不要拿去遍历，只在判断「要不要刷新」时用。 */
    public long volume() {
        return (long) (max.getX() - min.getX() + 1)
                * (max.getY() - min.getY() + 1)
                * (max.getZ() - min.getZ() + 1);
    }

    /** 存档里的一行文本：{@code 维度|minX,minY,minZ|maxX,maxY,maxZ}。 */
    public String encode() {
        return dimension.identifier()
                + "|" + min.getX() + "," + min.getY() + "," + min.getZ()
                + "|" + max.getX() + "," + max.getY() + "," + max.getZ();
    }

    public static ObserverZoneRegion decode(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String[] parts = text.split("\\|");
        if (parts.length != 3) {
            return null;
        }
        try {
            net.minecraft.resources.Identifier id = net.minecraft.resources.Identifier.parse(parts[0]);
            ResourceKey<Level> dimension =
                    ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, id);
            return new ObserverZoneRegion(dimension, parsePos(parts[1]), parsePos(parts[2]));
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static BlockPos parsePos(String text) {
        String[] xyz = text.split(",");
        if (xyz.length != 3) {
            throw new IllegalArgumentException("bad position: " + text);
        }
        return new BlockPos(
                Integer.parseInt(xyz[0].trim()),
                Integer.parseInt(xyz[1].trim()),
                Integer.parseInt(xyz[2].trim()));
    }
}
