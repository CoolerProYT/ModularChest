package com.coolerpromc.modularchest.forge.compat.sophisticatedstorage.mixin;

import com.coolerpromc.modularchest.forge.compat.sophisticatedstorage.StorageChestGroup;
import net.minecraft.core.BlockPos;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.StoragePositionGroups;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Comparator;
import java.util.List;

@Mixin(value = StoragePositionGroups.class, remap = false)
public abstract class StoragePositionGroupsMixin {
    @Inject(method = "getChestGroup", at = @At("HEAD"), cancellable = true)
    private static void modularChest$getWholeGroup(ChestBlockEntity chest, CallbackInfoReturnable<StoragePositionGroups.StoragePositionGroup> cir) {
        if (chest.getLevel() == null || !StorageChestGroup.hasLinks(chest)) return;
        List<ChestBlockEntity> members = StorageChestGroup.members(chest);
        BlockPos rootPos = members.get(0).getBlockPos();
        List<BlockPos> sortedPositions = members.stream()
                .map(ChestBlockEntity::getBlockPos)
                .sorted(Comparator.comparingLong(BlockPos::asLong))
                .toList();
        cir.setReturnValue(new StoragePositionGroups.StoragePositionGroup(rootPos, sortedPositions));
    }
}
