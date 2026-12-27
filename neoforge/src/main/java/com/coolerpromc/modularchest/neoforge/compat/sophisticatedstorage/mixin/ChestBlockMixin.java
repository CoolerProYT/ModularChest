package com.coolerpromc.modularchest.neoforge.compat.sophisticatedstorage.mixin;

import com.coolerpromc.modularchest.neoforge.compat.sophisticatedstorage.StorageChestGroup;
import com.coolerpromc.modularchest.neoforge.compat.sophisticatedstorage.StorageChestSplitter;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlock;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.WoodStorageBlockBase;
import net.p3pp3rf1y.sophisticatedstorage.block.WoodStorageBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.item.ChestBlockItem;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Supplier;

@Mixin(ChestBlock.class)
public abstract class ChestBlockMixin extends WoodStorageBlockBase {
    protected ChestBlockMixin(Properties properties, Supplier<Integer> inventorySlots, Supplier<Integer> upgradeSlots) {
        super(properties, inventorySlots, upgradeSlots);
    }

    @ModifyReturnValue(method = "getStateForPlacement(Lnet/minecraft/world/item/context/BlockPlaceContext;)Lnet/minecraft/world/level/block/state/BlockState;", at = @At("RETURN"))
    private @Nullable BlockState modularChest$placeAsSingleChest(@Nullable BlockState state, BlockPlaceContext context) {
        if (state == null || state.getValue(ChestBlock.TYPE) == ChestType.SINGLE) return state;
        ItemStack stack = context.getItemInHand();
        if (ChestBlockItem.isDoubleChest(stack) || StorageBlockEntity.hasLinkedStorageEndpoint(stack)) return state;
        BlockPos otherHalfPos = context.getClickedPos().relative(ChestBlock.getConnectedDirection(state));
        ChestBlockEntity otherHalf = StorageChestGroup.at(context.getLevel(), otherHalfPos);
        if (otherHalf == null || otherHalf.isLinkedStorage()) return state;
        return state.setValue(ChestBlock.TYPE, ChestType.SINGLE);
    }

    @Inject(method = "updateShape", at = @At("HEAD"), cancellable = true)
    private void modularChest$keepSingleShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos,
                                              BlockPos neighborPos, CallbackInfoReturnable<BlockState> cir) {
        if (!(level.getBlockEntity(pos) instanceof ChestBlockEntity chest) || !StorageChestGroup.hasLinks(chest)) return;
        if (state.getValue(ChestBlock.WATERLOGGED)) level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        cir.setReturnValue(state);
    }

    @Inject(method = "onNeighborChange", at = @At("HEAD"), cancellable = true)
    private void modularChest$ignoreOwnGroup(BlockState state, LevelReader level, BlockPos pos, BlockPos neighborPos, CallbackInfo ci) {
        if (!(level.getBlockEntity(pos) instanceof ChestBlockEntity chest) || !StorageChestGroup.hasLinks(chest)) return;
        if (!(level.getBlockEntity(neighborPos) instanceof ChestBlockEntity neighbor)) return;
        if (chest.getMainPos().equals(neighbor.getMainPos())) ci.cancel();
    }

    @Inject(method = "useWithoutItem", at = @At("HEAD"), cancellable = true)
    private void modularChest$keepBlockedGroupClosed(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit,
                                                     CallbackInfoReturnable<InteractionResult> cir) {
        ChestBlockEntity chest = StorageChestGroup.at(level, pos);
        if (chest == null || !StorageChestGroup.hasLinks(chest)) return;
        if (StorageChestGroup.isAnyChestBlocked(chest)) cir.setReturnValue(InteractionResult.PASS);
    }

    @Inject(method = "playerWillDestroy", at = @At("HEAD"))
    private void modularChest$removeBeforeBreaking(Level level, BlockPos pos, BlockState state, Player player,
                                                   CallbackInfoReturnable<BlockState> cir) {
        ChestBlockEntity chest = StorageChestGroup.at(level, pos);
        if (chest != null) StorageChestSplitter.removeAndDropLeftovers(chest);
    }

    @Inject(method = "onRemove", at = @At("HEAD"))
    private void modularChest$removeFromGroup(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston, CallbackInfo ci) {
        if (state.is(newState.getBlock())) return;
        ChestBlockEntity chest = StorageChestGroup.at(level, pos);
        if (chest != null) StorageChestSplitter.removeAndDropLeftovers(chest);
    }

    @Override
    public void onBlockExploded(BlockState state, Level level, BlockPos pos, Explosion explosion) {
        ChestBlockEntity chest = StorageChestGroup.at(level, pos);
        if (chest != null) StorageChestSplitter.removeAndDropLeftovers(chest);
        super.onBlockExploded(state, level, pos, explosion);
    }

    @Inject(method = "packStorage", at = @At("HEAD"), cancellable = true)
    private void modularChest$refusePackingGroups(Player player, InteractionHand hand, WoodStorageBlockEntity storage, ItemStack stack,
                                                  CallbackInfo ci) {
        if (!(storage instanceof ChestBlockEntity chest) || !StorageChestGroup.isGrouped(chest)) return;
        player.displayClientMessage(Component.translatable("message.modularchest.sophisticatedstorage.no_packing"), true);
        ci.cancel();
    }
}
