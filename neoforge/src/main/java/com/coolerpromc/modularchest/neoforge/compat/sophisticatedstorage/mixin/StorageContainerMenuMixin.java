package com.coolerpromc.modularchest.neoforge.compat.sophisticatedstorage.mixin;

import com.coolerpromc.modularchest.neoforge.compat.sophisticatedstorage.StorageChestGroup;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.common.gui.StorageContainerMenu;
import net.p3pp3rf1y.sophisticatedstorage.common.gui.StorageSettingsContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({StorageContainerMenu.class, StorageSettingsContainerMenu.class})
public abstract class StorageContainerMenuMixin {
    @WrapOperation(method = "stillValid", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;isWithinBlockInteractionRange(Lnet/minecraft/core/BlockPos;D)Z"))
    private boolean modularChest$isAnyChestInRange(Player player, BlockPos pos, double buffer, Operation<Boolean> original) {
        if (original.call(player, pos, buffer)) return true;
        ChestBlockEntity chest = StorageChestGroup.at(player.level(), pos);
        return chest != null && StorageChestGroup.isAnyChestInRange(chest, player, buffer);
    }
}
