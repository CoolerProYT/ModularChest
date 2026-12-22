package com.coolerpromc.modularchest.mixin;

import com.coolerpromc.modularchest.block.entity.ChestGroup;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockItem.class)
public abstract class ChestPlacementMixin {
    @Inject(method = "place", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;setPlacedBy(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)V"))
    private void modularChest$placed(BlockPlaceContext context, CallbackInfoReturnable<InteractionResult> cir) {
        if (!context.getItemInHand().is(Items.CHEST) || context.getLevel().isClientSide()) return;
        ChestGroup.placed(context.getLevel(), context.getClickedPos(), context.getClickedFace().getOpposite(), context.isSecondaryUseActive());
    }
}
