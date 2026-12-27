package com.coolerpromc.modularchest.neoforge.compat.sophisticatedstorage.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(targets = "net.p3pp3rf1y.sophisticatedstorage.item.StorageTierUpgradeItem$TierUpgradeDefinition")
public interface TierUpgradeDefinitionInvoker {
    @Invoker("upgradeStorage")
    boolean modularChest$upgradeStorage(@Nullable Player player, BlockPos pos, Level level, BlockState state, BlockEntity blockEntity);
}
