package com.coolerpromc.modularchest.forge.compat.sophisticatedstorage.mixin;

import com.coolerpromc.modularchest.forge.compat.sophisticatedstorage.StorageChestGroup;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockBase;
import net.p3pp3rf1y.sophisticatedstorage.upgrades.hopper.HopperUpgradeWrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;

@Mixin(value = HopperUpgradeWrapper.class, remap = false)
public abstract class HopperUpgradeWrapperMixin {
    @Redirect(method = {"getEntityContainer", "getWorldlyContainers", "updateCacheOnSide"}, at = @At(value = "INVOKE",
            target = "Lnet/p3pp3rf1y/sophisticatedstorage/block/StorageBlockBase;getNeighborPos(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Ljava/util/List;"))
    private List<BlockPos> modularChest$findGroupNeighbors(StorageBlockBase block, BlockState state, BlockPos pos, Direction side, Level level) {
        ChestBlockEntity chest = StorageChestGroup.at(level, pos);
        if (chest == null || !StorageChestGroup.isGrouped(chest)) return block.getNeighborPos(state, pos, side);
        return StorageChestGroup.neighborPositions(StorageChestGroup.root(chest), side);
    }
}
