package com.fdevo.carpetaddition.client;

import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.schematic.LitematicaSchematic;
import fi.dy.masa.litematica.schematic.placement.SchematicPlacement;
import fi.dy.masa.litematica.schematic.placement.SubRegionPlacement;
import fi.dy.masa.litematica.selection.Box;
import fi.dy.masa.malilib.util.data.tag.CompoundData;
import fi.dy.masa.malilib.util.data.tag.ListData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 找出「准星指着的那个方块，在已加载的投影里对应的是哪个容器」，并把它的物品换成一串 {@link ItemStack}。
 *
 * <p>投影的容器只是存档里的数据：{@code LitematicaSchematic#getBlockEntityMapForRegion(region)}
 * 给出「方块坐标 → 方块实体 NBT」，容器内容在 NBT 的 {@code Items} 列表里。这里做两件事：</p>
 * <ol>
 *   <li>把投影里的方块坐标换算成世界坐标，找出和准星目标重合的那一个；</li>
 *   <li>按方块实体 id 推出格子布局（箱子 3×9、漏斗 1×5、发射器 3×3…）。</li>
 * </ol>
 *
 * <p><b>旋转 / 镜像</b>：投影摆放可以带旋转（0/90/180/270）和镜像（左右 / 前后）。这里不去复刻
 * Litematica 内部的变换约定，而是拿「区域在世界里的包围盒尺寸」做校验，把 4 种旋转 × 3 种镜像
 * 逐个试一遍：只有「尺寸对得上（90°/270° 时 XZ 互换）」并且「能把某个容器坐标恰好映射到准星目标」
 * 的那个变换才会被采用。所以斜着放大、镜像摆放的投影也能正确打开对应的容器。</p>
 *
 * <p>优先级：先试摆放自身的旋转/镜像，再试其余组合。若区域是正方形（旋转后尺寸仍然一致），
 * 一般会先命中摆放自己的那个变换。</p>
 */
public final class ProjectedContainers {

    private ProjectedContainers() {
    }

    /** 一个投影容器：布局 + 内容 + 它是哪个投影的哪个区域。 */
    public record View(String placementName, String region, String blockEntityId,
                       int rows, int cols, List<ItemStack> items) {

        public String title() {
            return shortId(blockEntityId) + " · " + placementName;
        }

        private static String shortId(String id) {
            String s = id == null ? "" : id;
            if (s.startsWith("minecraft:")) {
                s = s.substring("minecraft:".length());
            }
            return s.replace('_', ' ');
        }
    }

    /** 一个候选变换：先镜像、再旋转（和原版 BlockPos 的变换顺序一致）。 */
    private record Transform(Mirror mirror, Rotation rotation) {
    }

    private static final Mirror[] MIRRORS = {Mirror.NONE, Mirror.LEFT_RIGHT, Mirror.FRONT_BACK};
    private static final Rotation[] ROTATIONS = {Rotation.NONE, Rotation.CLOCKWISE_90,
            Rotation.CLOCKWISE_180, Rotation.COUNTERCLOCKWISE_90};

    /** 准星指着的方块是不是投影里的容器；是就返回它的内容，不是返回 null。 */
    public static View find(BlockPos worldPos) {
        for (SchematicPlacement placement : placements()) {
            View view = findInPlacement(placement, worldPos);
            if (view != null) {
                return view;
            }
        }
        return null;
    }

    private static View findInPlacement(SchematicPlacement placement, BlockPos worldPos) {
        LitematicaSchematic schematic = placement.getSchematic();
        if (schematic == null) {
            return null;
        }
        Map<String, Box> boxes;
        try {
            boxes = placement.getSubRegionBoxes(SubRegionPlacement.RequiredEnabled.ANY);
        } catch (Throwable ignored) {
            return null;
        }
        if (boxes == null || boxes.isEmpty()) {
            return null;
        }
        // 第一遍：只处理「准星落在它世界包围盒里」的区域，快且准
        View view = searchRegions(placement, schematic, boxes, worldPos, true);
        if (view != null) {
            return view;
        }
        // 第二遍：万一某个 Litematica 版本在带旋转的摆放上返回的是没变换过的框，就退化成
        // 「只靠坐标映射找」——容器数量很少，全试一遍也不贵
        return searchRegions(placement, schematic, boxes, worldPos, false);
    }

    private static View searchRegions(SchematicPlacement placement, LitematicaSchematic schematic,
                                      Map<String, Box> boxes, BlockPos worldPos, boolean requireBoxHit) {
        for (Map.Entry<String, Box> entry : boxes.entrySet()) {
            String region = entry.getKey();
            Box box = entry.getValue();
            if (box == null || box.getPos1() == null || box.getPos2() == null) {
                continue;
            }
            int minX = Math.min(box.getPos1().getX(), box.getPos2().getX());
            int minY = Math.min(box.getPos1().getY(), box.getPos2().getY());
            int minZ = Math.min(box.getPos1().getZ(), box.getPos2().getZ());
            int maxX = Math.max(box.getPos1().getX(), box.getPos2().getX());
            int maxY = Math.max(box.getPos1().getY(), box.getPos2().getY());
            int maxZ = Math.max(box.getPos1().getZ(), box.getPos2().getZ());
            if (requireBoxHit && (worldPos.getX() < minX || worldPos.getX() > maxX
                    || worldPos.getY() < minY || worldPos.getY() > maxY
                    || worldPos.getZ() < minZ || worldPos.getZ() > maxZ)) {
                continue;
            }

            Map<BlockPos, CompoundData> blockEntities = schematic.getBlockEntityMapForRegion(region);
            if (blockEntities == null || blockEntities.isEmpty()) {
                continue;
            }
            Vec3i schematicSize = areaSizeOrNull(schematic, region);
            int boxX = maxX - minX + 1;
            int boxY = maxY - minY + 1;
            int boxZ = maxZ - minZ + 1;
            Vec3i size = schematicSize != null ? schematicSize : new Vec3i(boxX, boxY, boxZ);
            BlockPos regionOrigin = schematic.getAreaPositions().getOrDefault(region, BlockPos.ZERO);
            // 第一遍用世界包围盒的最小角当锚点；第二遍（说明包围盒不可信）退化成「摆放原点 + 区域在投影里的偏移」
            BlockPos boxMin = requireBoxHit
                    ? new BlockPos(minX, minY, minZ)
                    : originOf(placement).offset(regionOrigin);

            for (Transform transform : candidateTransforms(placement)) {
                Vec3i candidateSize = size;
                if (schematicSize == null) {
                    // 取不到投影里的真实尺寸时，按候选旋转换算世界包围盒尺寸，至少能自洽
                    candidateSize = (transform.rotation() == Rotation.CLOCKWISE_90
                            || transform.rotation() == Rotation.COUNTERCLOCKWISE_90)
                            ? new Vec3i(boxZ, boxY, boxX) : new Vec3i(boxX, boxY, boxZ);
                } else if (!fits(schematicSize, boxX, boxY, boxZ, transform.rotation())) {
                    continue;
                }
                for (Map.Entry<BlockPos, CompoundData> be : blockEntities.entrySet()) {
                    BlockPos local = toLocalOffset(be.getKey(), regionOrigin, candidateSize);
                    if (local == null) {
                        continue;
                    }
                    BlockPos world = boxMin.offset(transform(local, candidateSize, transform));
                    if (!world.equals(worldPos)) {
                        continue;
                    }
                    View view = toView(placement, region, be.getValue());
                    if (view != null) {
                        return view;
                    }
                }
            }
        }
        return null;
    }

    /** 区域在投影里的真实尺寸；老版本投影或区域名对不上时返回 null（交给调用方兜底）。 */
    private static Vec3i areaSizeOrNull(LitematicaSchematic schematic, String region) {
        try {
            Vec3i size = schematic.getAreaSizeAsVec3i(region);
            if (size != null && size.getX() > 0 && size.getY() > 0 && size.getZ() > 0) {
                return size;
            }
        } catch (Throwable ignored) {
            // 老版本投影或者区域名对不上，返回 null
        }
        return null;
    }

    /** 先把摆放自己的变换排在前面，再补上其余组合（去重靠 equals）。 */
    private static List<Transform> candidateTransforms(SchematicPlacement placement) {
        List<Transform> list = new ArrayList<>(12);
        Mirror ownMirror = safeMirror(placement);
        Rotation ownRotation = safeRotation(placement);
        list.add(new Transform(ownMirror, ownRotation));
        for (Mirror mirror : MIRRORS) {
            for (Rotation rotation : ROTATIONS) {
                Transform candidate = new Transform(mirror, rotation);
                if (!list.contains(candidate)) {
                    list.add(candidate);
                }
            }
        }
        return list;
    }

    /** 摆放原点；老版本取不到就退回 0,0,0（只为兜底，正常摆放都不会走到）。 */
    private static BlockPos originOf(SchematicPlacement placement) {
        try {
            BlockPos origin = placement.getOrigin();
            return origin == null ? BlockPos.ZERO : origin;
        } catch (Throwable ignored) {
            return BlockPos.ZERO;
        }
    }

    private static Mirror safeMirror(SchematicPlacement placement) {        try {
            Mirror mirror = placement.getMirror();
            return mirror == null ? Mirror.NONE : mirror;
        } catch (Throwable ignored) {
            return Mirror.NONE;
        }
    }

    private static Rotation safeRotation(SchematicPlacement placement) {
        try {
            Rotation rotation = placement.getRotation();
            return rotation == null ? Rotation.NONE : rotation;
        } catch (Throwable ignored) {
            return Rotation.NONE;
        }
    }

    /** 旋转 90°/270° 时世界包围盒的 X/Z 会和投影里的尺寸互换，对不上说明这个变换不可能正确。 */
    private static boolean fits(Vec3i size, int boxX, int boxY, int boxZ, Rotation rotation) {
        boolean swapped = rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90;
        int expectX = swapped ? size.getZ() : size.getX();
        int expectZ = swapped ? size.getX() : size.getZ();
        return boxX == expectX && boxY == size.getY() && boxZ == expectZ;
    }

    /** 方块实体的键可能是「区域局部坐标(0..size-1)」，也可能是「投影绝对坐标」，统一成局部偏移。 */
    private static BlockPos toLocalOffset(BlockPos key, BlockPos regionOrigin, Vec3i size) {
        if (key == null) {
            return null;
        }
        boolean inside = key.getX() >= 0 && key.getX() < size.getX()
                && key.getY() >= 0 && key.getY() < size.getY()
                && key.getZ() >= 0 && key.getZ() < size.getZ();
        return inside ? key : key.subtract(regionOrigin);
    }

    /**
     * 把投影里的局部坐标按给定变换映射成「相对世界包围盒最小角的偏移」。
     *
     * <p>顺序和原版一致：先镜像、再绕 Y 轴旋转。90°/270° 的公式里尺寸也跟着换，
     * 保证映射结果始终落在 {@code [0, 对应轴尺寸)} 里。</p>
     */
    private static BlockPos transform(BlockPos local, Vec3i size, Transform transform) {
        int x = local.getX();
        int y = local.getY();
        int z = local.getZ();
        int sx = size.getX();
        int sz = size.getZ();

        if (transform.mirror() == Mirror.LEFT_RIGHT) {
            x = sx - 1 - x;
        } else if (transform.mirror() == Mirror.FRONT_BACK) {
            z = sz - 1 - z;
        }

        return switch (transform.rotation()) {
            case NONE -> new BlockPos(x, y, z);
            case CLOCKWISE_90 -> new BlockPos(sz - 1 - z, y, x);
            case CLOCKWISE_180 -> new BlockPos(sx - 1 - x, y, sz - 1 - z);
            case COUNTERCLOCKWISE_90 -> new BlockPos(z, y, sx - 1 - x);
        };
    }

    private static View toView(SchematicPlacement placement, String region, CompoundData be) {
        String id = be.getString("id");
        ListData items = be.getList("Items");
        if (id == null || items == null || items.size() == 0) {
            return null;
        }
        List<ItemStack> stacks = new ArrayList<>(items.size());
        for (int i = 0; i < items.size(); i++) {
            CompoundData entry = items.getCompoundAt(i);
            if (entry == null) {
                continue;
            }
            String itemId = entry.getString("id");
            if (itemId == null || itemId.isBlank()) {
                continue;
            }
            Identifier identifier = Identifier.tryParse(itemId);
            if (identifier == null) {
                continue;
            }
            Item item = BuiltInRegistries.ITEM.getValue(identifier);
            if (item == null) {
                continue;
            }
            int count = Math.max(1, entry.getInt("count"));
            stacks.add(new ItemStack(item, count));
        }
        if (stacks.isEmpty()) {
            return null;
        }
        int[] layout = layoutOf(id, stacks.size());
        return new View(placement.getName(), region, id, layout[0], layout[1], stacks);
    }

    /** 按容器类型给出行列，认不出就按槽位数量凑。 */
    private static int[] layoutOf(String blockEntityId, int slotCount) {
        String id = blockEntityId.toLowerCase(Locale.ROOT);
        if (id.endsWith("shulker_box")) {
            return new int[] {3, 9};
        }
        return switch (id) {
            case "minecraft:hopper" -> new int[] {1, 5};
            case "minecraft:dispenser", "minecraft:dropper", "minecraft:crafter" -> new int[] {3, 3};
            case "minecraft:chest", "minecraft:trapped_chest", "minecraft:barrel" -> new int[] {3, 9};
            default -> {
                if (slotCount <= 5) {
                    yield new int[] {1, 5};
                }
                if (slotCount <= 9) {
                    yield new int[] {3, 3};
                }
                if (slotCount <= 27) {
                    yield new int[] {3, 9};
                }
                yield new int[] {6, 9};
            }
        };
    }

    private static List<SchematicPlacement> placements() {
        List<SchematicPlacement> list = new ArrayList<>();
        try {
            list.addAll(DataManager.getSchematicPlacementManager().getAllSchematicsPlacements());
        } catch (Throwable ignored) {
            // 投影没装或者还在加载时，静默当作没有投影。
        }
        list.removeIf(placement -> placement == null || placement.getSchematic() == null);
        return list;
    }
}
