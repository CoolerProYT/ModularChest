package com.coolerpromc.modularchest.forge.compat.sophisticatedstorage.mixin;

import com.coolerpromc.modularchest.forge.compat.sophisticatedstorage.StorageChestGroup;
import com.coolerpromc.modularchest.forge.compat.sophisticatedstorage.StorageChestSplitter;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.level.BlockEvent;
import net.p3pp3rf1y.sophisticatedstorage.Config;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.common.CommonEventHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CommonEventHandler.class, remap = false)
public abstract class CommonEventHandlerMixin {
    @Shadow
    @Final
    private static int AVERAGE_MAX_ITEM_ENTITY_DROP_COUNT;

    @Shadow
    protected abstract void scheduleRenderUpdate(StorageBlockEntity storage, LevelAccessor level, BlockPos pos, BlockState state);

    @Inject(method = "handleTooManyDropsBreak", at = @At("HEAD"), cancellable = true)
    private void modularChest$warnAboutGroupDrops(BlockEvent.BreakEvent event, CallbackInfo ci) {
        LevelAccessor level = event.getLevel();
        BlockPos pos = event.getPos();
        if (!(level.getBlockEntity(pos) instanceof ChestBlockEntity chest) || !StorageChestGroup.isGrouped(chest)) return;
        ci.cancel();
        Player player = event.getPlayer();
        if (player.isShiftKeyDown() || level.isClientSide()) return;
        int drops = StorageChestSplitter.estimateDrops(chest, AVERAGE_MAX_ITEM_ENTITY_DROP_COUNT);
        if (drops <= Config.SERVER.tooManyItemEntityDrops.get()) return;
        event.setCanceled(true);
        player.displayClientMessage(Component.translatable("message.modularchest.sophisticatedstorage.too_many_drops", drops), true);
        scheduleRenderUpdate(chest, level, pos, event.getState());
    }
}
