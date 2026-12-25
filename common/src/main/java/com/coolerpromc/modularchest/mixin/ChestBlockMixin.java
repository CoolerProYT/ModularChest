package com.coolerpromc.modularchest.mixin;

import com.coolerpromc.modularchest.block.entity.ChestGroup;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChestBlock.class)
public abstract class ChestBlockMixin {
    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void modularChest$open(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit,
                                   CallbackInfoReturnable<InteractionResult> cir) {
        if (!state.is(Blocks.CHEST) || !(player instanceof ServerPlayer serverPlayer)) return;
        ChestBlockEntity chest = ChestGroup.at(level, pos);
        if (chest == null) return;
        ChestGroup group = ChestGroup.find(chest);
        if (group.oversized()) {
            serverPlayer.displayClientMessage(Component.translatable("message.modularchest.group_too_large", group.cap()), true);
            return;
        }
        if (group.open(serverPlayer, chest)) {
            player.awardStat(Stats.OPEN_CHEST);
            PiglinAi.angerNearbyPiglins(player, true);
        }
        cir.setReturnValue(InteractionResult.CONSUME);
    }

    @Inject(method = "onRemove", at = @At("HEAD"))
    private void modularChest$moveItems(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving, CallbackInfo ci) {
        if (!state.is(Blocks.CHEST) || newState.is(Blocks.CHEST) || level.isClientSide()) return;
        if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest) ChestGroup.redistribute(chest);
    }

    @Inject(method = "getContainer", at = @At("HEAD"), cancellable = true)
    private static void modularChest$container(ChestBlock block, BlockState state, Level level, BlockPos pos,
                                                boolean ignoreBlocked, CallbackInfoReturnable<Container> cir) {
        if (!state.is(Blocks.CHEST)) return;
        ChestBlockEntity chest = ChestGroup.at(level, pos);
        if (chest == null) return;
        ChestGroup group = ChestGroup.find(chest);
        if (group.members().size() == 1) return;
        if (!ignoreBlocked) {
            for (ChestBlockEntity member : group.members()) {
                if (ChestBlock.isChestBlockedAt(level, member.getBlockPos())) {
                    cir.setReturnValue(null);
                    return;
                }
            }
        }
        cir.setReturnValue(group);
    }
}
