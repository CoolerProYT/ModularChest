package com.coolerpromc.modularchest.forge.compat.sophisticatedstorage.mixin;

import com.coolerpromc.modularchest.forge.compat.sophisticatedstorage.StorageChestGroup;
import net.minecraft.world.entity.player.Player;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.common.gui.StorageContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(StorageContainerMenu.class)
public abstract class StorageContainerMenuMixin {
    @Unique
    private static final double MODULAR_CHEST_RANGE_BUFFER = 4;

    @Shadow(remap = false)
    public abstract StorageBlockEntity getStorageBlockEntity();

    @Inject(method = "stillValid", at = @At("RETURN"), cancellable = true)
    private void modularChest$isAnyChestInRange(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue()) return;
        if (!(getStorageBlockEntity() instanceof ChestBlockEntity storage)) return;
        ChestBlockEntity chest = StorageChestGroup.at(player.level(), storage.getBlockPos());
        if (chest != null && StorageChestGroup.isAnyChestInRange(chest, player, MODULAR_CHEST_RANGE_BUFFER)) cir.setReturnValue(true);
    }
}
