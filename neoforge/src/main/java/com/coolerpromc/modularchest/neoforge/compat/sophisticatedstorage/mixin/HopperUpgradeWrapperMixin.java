package com.coolerpromc.modularchest.neoforge.compat.sophisticatedstorage.mixin;

import com.coolerpromc.modularchest.neoforge.compat.sophisticatedstorage.StorageChestGroup;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockBase;
import net.p3pp3rf1y.sophisticatedstorage.upgrades.hopper.HopperUpgradeWrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Mixin(HopperUpgradeWrapper.class)
public abstract class HopperUpgradeWrapperMixin {
    @WrapOperation(method = {"getItemHandlerHolder(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/server/level/ServerLevel;)Lnet/p3pp3rf1y/sophisticatedstorage/upgrades/hopper/HopperUpgradeWrapper$ItemHandlerHolder;", "runOnAutomationEntityItemHandlers"}, at = @At(value = "INVOKE",
            target = "Lnet/p3pp3rf1y/sophisticatedstorage/block/StorageBlockBase;getNeighborPos(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Ljava/util/List;"))
    private List<BlockPos> modularChest$findGroupNeighbors(StorageBlockBase block, BlockState state, BlockPos pos, Direction side,
                                                           Operation<List<BlockPos>> original, @Local(argsOnly = true) Level level) {
        ChestBlockEntity chest = StorageChestGroup.at(level, pos);
        if (chest == null || !StorageChestGroup.isGrouped(chest)) return original.call(block, state, pos, side);
        return StorageChestGroup.neighborPositions(StorageChestGroup.root(chest), side);
    }
}
