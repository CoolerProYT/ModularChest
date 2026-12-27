package com.coolerpromc.modularchest.forge.compat.sophisticatedstorage.mixin;

import com.coolerpromc.modularchest.forge.compat.sophisticatedstorage.StorageChestGroup;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.client.gui.StorageTranslationHelper;
import net.p3pp3rf1y.sophisticatedstorage.item.StorageTierUpgradeItem;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.function.Consumer;

@Mixin(value = StorageTierUpgradeItem.class, remap = false)
public abstract class StorageTierUpgradeItemMixin {
    @Inject(method = "tryUpgradeStorage(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/block/state/BlockState;Lnet/p3pp3rf1y/sophisticatedstorage/item/StorageTierUpgradeItem$TierUpgradeDefinition;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/network/chat/Component;Ljava/util/function/Consumer;)Lnet/minecraft/world/InteractionResult;",
            at = @At("HEAD"), cancellable = true)
    private void modularChest$upgradeGroup(ItemStack stack, BlockPos pos, Level level, BlockState state, @Coerce Object definition,
                                           BlockEntity blockEntity, @Nullable Player player, Component upgradeName,
                                           Consumer<Component> failureConsumer, CallbackInfoReturnable<InteractionResult> cir) {
        if (!(blockEntity instanceof ChestBlockEntity chest) || !StorageChestGroup.isGrouped(chest)) return;
        if (player == null) {
            cir.setReturnValue(InteractionResult.PASS);
            return;
        }
        List<ChestBlockEntity> members = StorageChestGroup.members(chest);
        if (members.get(0).isOpen()) {
            failureConsumer.accept(StorageTranslationHelper.INSTANCE.translStatusMessage("tier_upgrade_open_storage"));
            cir.setReturnValue(InteractionResult.PASS);
            return;
        }
        if (stack.getCount() < members.size()) {
            String messageKey = StorageTranslationHelper.INSTANCE.translGui("status.too_low_tier_upgrade_count");
            failureConsumer.accept(Component.translatable(messageKey, members.size(), upgradeName));
            cir.setReturnValue(InteractionResult.FAIL);
            return;
        }
        BlockPos rootPos = members.get(0).getBlockPos();
        TierUpgradeDefinitionInvoker tierUpgrade = (TierUpgradeDefinitionInvoker) definition;
        for (ChestBlockEntity member : members) {
            tierUpgrade.modularChest$upgradeStorage(player, member.getBlockPos(), level, member.getBlockState(), member);
        }
        ChestBlockEntity upgradedRoot = StorageChestGroup.at(level, rootPos);
        if (upgradedRoot != null) StorageChestGroup.sendUpdates(StorageChestGroup.members(upgradedRoot));
        if (!player.getAbilities().instabuild) stack.shrink(members.size());
        cir.setReturnValue(InteractionResult.SUCCESS);
    }
}
