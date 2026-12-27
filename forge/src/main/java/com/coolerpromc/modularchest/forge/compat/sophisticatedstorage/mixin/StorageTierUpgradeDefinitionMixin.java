package com.coolerpromc.modularchest.forge.compat.sophisticatedstorage.mixin;

import com.coolerpromc.modularchest.forge.compat.sophisticatedstorage.StorageChestGroup;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(targets = "net.p3pp3rf1y.sophisticatedstorage.item.StorageTierUpgradeItem$StorageTierUpgradeDefinition", remap = false)
public abstract class StorageTierUpgradeDefinitionMixin {
    @ModifyVariable(method = "upgradeStorageBlock", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int modularChest$keepGroupSlots(int newInventorySize, BlockPos pos, Level level, StorageBlockEntity storage, BlockState newState) {
        if (!(storage instanceof ChestBlockEntity chest)) return newInventorySize;
        return StorageChestGroup.slotsAfterTierUpgrade(chest, newInventorySize);
    }
}
