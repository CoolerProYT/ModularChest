package com.coolerpromc.modularchest.forge.compat.sophisticatedstorage.mixin;

import com.coolerpromc.modularchest.forge.compat.sophisticatedstorage.StorageChestGroup;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.common.gui.StorageSettingsContainerMenu;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(StorageSettingsContainerMenu.class)
public abstract class StorageSettingsContainerMenuMixin {
    @Unique
    private static final double MODULAR_CHEST_RANGE_BUFFER = 4;

    @Shadow(remap = false)
    @Final
    private BlockPos pos;

    @Inject(method = "stillValid", at = @At("RETURN"), cancellable = true)
    private void modularChest$isAnyChestInRange(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue()) return;
        ChestBlockEntity chest = StorageChestGroup.at(player.level(), pos);
        if (chest != null && StorageChestGroup.isAnyChestInRange(chest, player, MODULAR_CHEST_RANGE_BUFFER)) cir.setReturnValue(true);
    }
}
