package com.coolerpromc.modularchest.neoforge.compat.sophisticatedstorage.mixin;

import com.coolerpromc.modularchest.neoforge.compat.sophisticatedstorage.StorageChestGroup;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.common.gui.StorageSettingsContainerMenu;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(StorageSettingsContainerMenu.class)
public abstract class StorageSettingsContainerMenuMixin {
    @Unique
    private static final double MODULAR_CHEST_RANGE_BUFFER = 4;

    @Shadow
    @Final
    private BlockPos pos;

    @ModifyReturnValue(method = "stillValid", at = @At("RETURN"))
    private boolean modularChest$isAnyChestInRange(boolean valid, Player player) {
        if (valid) return true;
        ChestBlockEntity chest = StorageChestGroup.at(player.level(), pos);
        return chest != null && StorageChestGroup.isAnyChestInRange(chest, player, MODULAR_CHEST_RANGE_BUFFER);
    }
}
