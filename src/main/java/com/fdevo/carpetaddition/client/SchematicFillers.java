package com.fdevo.carpetaddition.client;

import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.schematic.LitematicaSchematic;
import fi.dy.masa.litematica.schematic.placement.SchematicPlacement;
import fi.dy.masa.malilib.util.data.tag.CompoundData;
import fi.dy.masa.malilib.util.data.tag.ListData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 直接读写投影（Litematica）里的容器内容。
 *
 * <p>投影的方块实体存在 {@code LitematicaSchematic#getBlockEntityMapForRegion(region)} 里，那是个
 * 活引用（{@code Map<BlockPos, CompoundData>}），改里面的 {@code Items[]} 就等于改了内存里的投影；
 * 再调 {@code writeToFile(dir, name, true)} 落盘成 {@code .litematic}。</p>
 *
 * <p>容器物品的 NBT 形状（原版 / 投影一致）：{@code Items: [{Slot:0b, id:"minecraft:x", count:64}]}。
 * 这里只改 {@code id}，不动 {@code Slot}/{@code count}，所以替换前后数量与格子位置都保持原样。</p>
 *
 * <p>容器类型靠方块实体自己的 {@code id} 判定（{@code minecraft:hopper} 这类），不依赖方块状态表：
 * 投影里每个 block entity 的 NBT 一定带 {@code id}，而染色潜影盒的 block entity 都是
 * {@code minecraft:shulker_box}，正好与「按类型过滤」的语义一致。</p>
 */
public final class SchematicFillers {

    private SchematicFillers() {
    }

    /** 一次替换的结果。 */
    public record Result(int placements, int containers, int replaced, List<String> files) {
    }

    /** 一个容器里的填充物（用于 grab：直接拿投影里的假物品当"被替换物"）。 */
    public record Filler(String id, int total) {
    }

    /** 把物品 id 规范成 {@code minecraft:xxx}，非法返回 null。 */
    public static String normalize(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String s = raw.trim().toLowerCase(Locale.ROOT);
        Identifier id = s.contains(":") ? Identifier.tryParse(s) : Identifier.tryParse("minecraft:" + s);
        return id == null ? null : id.toString();
    }

    public static String idOf(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    public static ItemStack stackOf(String id) {
        Identifier identifier = Identifier.tryParse(id);
        if (identifier == null) {
            return ItemStack.EMPTY;
        }
        Item item = BuiltInRegistries.ITEM.getValue(identifier);
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    /**
     * 这条容器（按方块实体 id）是否落在 {@code types} 的选择范围内。
     *
     * <p>{@code types} 为空或 {@code all} 表示全都要；否则按逗号切开逐个比，命中任意一个就算。</p>
     */
    public static boolean matches(String types, String blockEntityId) {
        if (types == null || types.isBlank()) {
            return true;
        }
        String id = blockEntityId == null ? "" : blockEntityId.toLowerCase(Locale.ROOT);
        for (String raw : types.split(",")) {
            String type = raw.trim().toLowerCase(Locale.ROOT);
            switch (type) {
                case "", "all" -> {
                    return true;
                }
                case "hopper" -> {
                    if (id.equals("minecraft:hopper")) {
                        return true;
                    }
                }
                case "chest" -> {
                    if (id.equals("minecraft:chest") || id.equals("minecraft:trapped_chest")) {
                        return true;
                    }
                }
                case "shulker_box" -> {
                    if (id.endsWith("shulker_box")) {
                        return true;
                    }
                }
                case "crafter" -> {
                    if (id.equals("minecraft:crafter")) {
                        return true;
                    }
                }
                case "dropper" -> {
                    if (id.equals("minecraft:dropper")) {
                        return true;
                    }
                }
                case "dispenser" -> {
                    if (id.equals("minecraft:dispenser")) {
                        return true;
                    }
                }
                default -> {
                    // 认不出的类型词直接忽略，不因为写错一个字就整条命令失效。
                }
            }
        }
        return false;
    }

    private static List<SchematicPlacement> placements() {
        List<SchematicPlacement> list = new ArrayList<>();
        try {
            list.addAll(DataManager.getSchematicPlacementManager().getAllSchematicsPlacements());
        } catch (Throwable ignored) {
            // 投影没装/界面还没初始化时这里会抛，静默当没有投影。
        }
        list.removeIf(placement -> placement == null || placement.getSchematic() == null);
        return list;
    }

    /** 统计符合类型的容器里出现过的填充物，按出现总数从多到少。 */
    public static List<Filler> histogram(String types) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        forEachContainer(types, (placement, be, items) -> {
            for (int i = 0; i < items.size(); i++) {
                CompoundData stack = items.getCompoundAt(i);
                String id = stack.getString("id");
                if (id != null && !id.isBlank()) {
                    counts.merge(id, Math.max(1, stack.getInt("count")), Integer::sum);
                }
            }
        });
        List<Filler> list = new ArrayList<>();
        counts.forEach((id, total) -> list.add(new Filler(id, total)));
        list.sort(Comparator.comparingInt(Filler::total).reversed());
        return list;
    }

    /** 把 {@code fromId} 全部换成 {@code toId}（只动符合 {@code types} 的容器），写回文件（先留 .bak）。 */
    public static Result replace(String fromId, String toId, String types) {
        int[] counters = new int[2]; // [containers, replaced]
        List<String> written = new ArrayList<>();
        int placementCount = 0;

        for (SchematicPlacement placement : placements()) {
            LitematicaSchematic schematic = placement.getSchematic();
            int before = counters[1];
            forEachContainer(schematic, types, (region, be, items) -> {
                counters[0]++;
                for (int i = 0; i < items.size(); i++) {
                    CompoundData stack = items.getCompoundAt(i);
                    if (fromId.equals(stack.getString("id"))) {
                        stack.putString("id", toId);
                        counters[1]++;
                    }
                }
            });
            if (counters[1] == before) {
                continue; // 这个投影里没有要换的东西，别去动文件
            }
            placementCount++;
            Path file = placement.getSchematicFile();
            if (file == null) {
                continue;
            }
            String written2 = writeBack(schematic, file);
            if (written2 != null) {
                written.add(written2);
            }
        }
        return new Result(placementCount, counters[0], counters[1], written);
    }

    private static String writeBack(LitematicaSchematic schematic, Path file) {
        try {
            Path backup = file.resolveSibling(file.getFileName() + ".bak");
            Files.copy(file, backup, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            String fileName = file.getFileName().toString();
            String baseName = fileName.endsWith(".litematic")
                    ? fileName.substring(0, fileName.length() - ".litematic".length())
                    : fileName;
            boolean ok = schematic.writeToFile(file.getParent(), baseName, true);
            return ok ? fileName : null;
        } catch (IOException e) {
            return null;
        }
    }

    @FunctionalInterface
    private interface ContainerVisitor {
        void visit(String region, CompoundData blockEntity, ListData items);
    }

    private static void forEachContainer(String types, ContainerVisitor visitor) {
        for (SchematicPlacement placement : placements()) {
            forEachContainer(placement.getSchematic(), types, visitor);
        }
    }

    private static void forEachContainer(LitematicaSchematic schematic, String types, ContainerVisitor visitor) {
        for (String region : new ArrayList<>(schematic.getAreaPositions().keySet())) {
            Map<BlockPos, CompoundData> map = schematic.getBlockEntityMapForRegion(region);
            if (map == null || map.isEmpty()) {
                continue;
            }
            for (CompoundData be : map.values()) {
                if (!matches(types, be.getString("id"))) {
                    continue;
                }
                ListData items = be.getList("Items");
                if (items == null || items.size() == 0) {
                    continue;
                }
                visitor.visit(region, be, items);
            }
        }
    }
}
