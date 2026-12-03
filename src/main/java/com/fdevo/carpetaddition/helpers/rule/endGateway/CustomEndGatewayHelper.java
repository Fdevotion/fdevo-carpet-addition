package com.fdevo.carpetaddition.helpers.rule.endGateway;

import com.fdevo.carpetaddition.FdevoCarpetAddition;
import com.fdevo.carpetaddition.FdevoSettings;
import java.util.Locale;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.TheEndGatewayBlockEntity;
import net.minecraft.world.phys.BlockHitResult;

/**
 * 龙蛋折跃门：把龙蛋用铁砧改成任意名字、按末地传送门那套 12 格基岩摆法摆好，
 * 拿打火石右键它就变成一扇折跃门。
 *
 * <p>配对：新建门时找「同维度里最近的一扇同名、还没配对的折跃门」，找到就双向连上
 * （{@code exit_portal} 互指），找不到就先空着等下一扇同名门。所以两枚都叫 {@code ALPHA}
 * 的龙蛋开出来的门互传，{@code ALPHA} 和 {@code BETA} 之间不会连——名字就是频道。</p>
 *
 * <p>生成条件和原版一样：必须摆出 12 格基岩环（复用
 * {@link EndGatewayHelper#hasVanillaBedrockRing(Level, BlockPos)}），随便往地上一放点不着。
 * 条件不满足时会在动作栏提示原因（维度不对 / 基岩环不完整），不再「点了没反应」。</p>
 *
 * <p>颜色由名字算出来（{@link EggGatewayStore#colorFor(String)}），同名两扇门同色。
 * 服务端把名字和颜色写进方块实体 update tag（{@code TheEndGatewayBlockEntityMixin}），
 * 客户端 {@code TheEndGatewayRendererMixin} 用它在门生成/传送冷却时给光柱染色，
 * {@link EggGatewayBeam} 在同样两个瞬间补一层同色粉尘。</p>
 *
 * <p>为什么名字要单独记：龙蛋没有方块实体，摆下去之后名字就丢了，
 * 所以在 {@code Block#setPlacedBy} 里把「位置 → 名字」写进 {@link EggGatewayStore}。</p>
 */
public final class CustomEndGatewayHelper {

    private CustomEndGatewayHelper() {
    }

    public static void register() {
        UseBlockCallback.EVENT.register(CustomEndGatewayHelper::onUseBlock);
    }

    public static boolean enabled() {
        return FdevoSettings.customEndGateway;
    }

    private static InteractionResult onUseBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        if (!enabled() || hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        ItemStack tool = player.getMainHandItem();
        if (tool.getItem() != Items.FLINT_AND_STEEL) {
            return InteractionResult.PASS;
        }
        // 站姿下射线常常先打到环上的基岩，所以「点到基岩环」也算点到中间那颗龙蛋。
        BlockPos pos = EndGatewayHelper.resolveEgg(level, hit.getBlockPos());
        if (pos == null) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            // 服务端才拿得到名字档案，客户端交给原版表现，转换结果靠方块同步。
            return InteractionResult.PASS;
        }

        ServerLevel serverLevel = (ServerLevel) level;
        EggGatewayStore store = EggGatewayStore.get(serverLevel);
        String dimension = serverLevel.dimension().identifier().toString();
        String name = store.eggName(dimension, pos);
        if (name == null) {
            // 不是改名过的龙蛋：交给 fdevoEndGateway（基岩环摆法）或原版。
            return InteractionResult.PASS;
        }
        if (!dimensionAllowed(serverLevel)) {
            // 维度限制：默认只允许在末地开门；提示一下免得玩家以为规则坏了。
            // 这里「吃掉」这次右键，否则会落到原版龙蛋的右键传送，蛋自己跑掉。
            hint(player, Component.translatable(
                    "carpet.rule.customEndGateway.hint.dimension", FdevoSettings.customEndGatewayDimension));
            return InteractionResult.SUCCESS_SERVER;
        }
        if (!EndGatewayHelper.hasVanillaBedrockRing(level, pos)) {
            // 改过名但没摆基岩环：和原版一样点不着，提示摆法（同样吃掉右键，不让蛋乱跑）。
            hint(player, Component.translatable(
                    "carpet.rule.customEndGateway.hint.ring"));
            return InteractionResult.SUCCESS_SERVER;
        }

        int color = EggGatewayStore.colorFor(name);
        store.removeEgg(dimension, pos);
        serverLevel.setBlock(pos, Blocks.END_GATEWAY.defaultBlockState(), 3);

        BlockPos partnerPos = null;
        if (serverLevel.getBlockEntity(pos) instanceof TheEndGatewayBlockEntity gateway) {
            partnerPos = store.findUnpairedPartner(dimension, pos, name)
                    .map(EggGatewayStore.GatewayEntry::pos)
                    .orElse(null);
            if (partnerPos != null) {
                // 另一半可能在没加载的区块里，先把区块读出来再写出口。
                serverLevel.getChunkAt(partnerPos);
                if (serverLevel.getBlockEntity(partnerPos) instanceof TheEndGatewayBlockEntity partner) {
                    gateway.setExitPosition(partnerPos, false);
                    partner.setExitPosition(pos, false);
                    store.putGateway(dimension, partnerPos,
                            store.gateway(dimension, partnerPos)
                                    .map(EggGatewayStore.GatewayEntry::name)
                                    .orElse(name),
                            store.gateway(dimension, partnerPos)
                                    .map(EggGatewayStore.GatewayEntry::color)
                                    .orElse(color),
                            pos);
                } else {
                    partnerPos = null;
                }
            }
            store.putGateway(dimension, pos, name, color, partnerPos);
        }

        tool.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
        // 音高跟名字走：同一个名字永远同一个音，手感上能听出是不是同一个频道。
        float pitch = 1.0F + (Math.floorMod(name.hashCode(), 5) - 2) * 0.15F;
        serverLevel.playSound(null, pos, SoundEvents.END_GATEWAY_SPAWN, SoundSource.BLOCKS, 1.0F, pitch);
        FdevoCarpetAddition.LOGGER.info("[fca] dragon egg gateway '{}' created at {} ({}), partner={}",
                name, pos, dimension, partnerPos == null ? "none" : partnerPos.toShortString());

        return InteractionResult.SUCCESS_SERVER;
    }

    /** 在动作栏给玩家一句提示（26.3 里 {@code Player} 只有一个参数的 sendSystemMessage，动作栏要用 ServerPlayer 的重载）。 */
    private static void hint(Player player, Component message) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.sendSystemMessage(message, true);
        }
    }

    /** 规则 {@code customEndGatewayDimension} 的维度开关；只限制「能不能点成折跃门」。 */
    public static boolean dimensionAllowed(ServerLevel level) {
        String setting = FdevoSettings.customEndGatewayDimension;
        if (setting == null) {
            return true;
        }
        return switch (setting.toLowerCase(Locale.ROOT)) {
            case "end" -> level.dimension() == Level.END;
            case "nether" -> level.dimension() == Level.NETHER;
            case "overworld" -> level.dimension() == Level.OVERWORLD;
            default -> true;
        };
    }

    /** {@code Block#setPlacedBy} 里调用：记下这个位置摆的是哪个名字的龙蛋。 */
    public static void rememberEgg(Level level, BlockPos pos, ItemStack stack) {
        if (!enabled() || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        String name = EggGatewayStore.nameOf(stack);
        if (name == null) {
            return;
        }
        EggGatewayStore.get(serverLevel)
                .putEgg(serverLevel.dimension().identifier().toString(), pos, name);
    }

    /** 方块被挖掉时清掉档案，避免位置被别的方块占了还留一条旧记录。 */
    public static void forgetBlock(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        EggGatewayStore store = EggGatewayStore.get(serverLevel);
        String dimension = serverLevel.dimension().identifier().toString();
        store.removeEgg(dimension, pos);
        store.removeGateway(dimension, pos);
    }
}
