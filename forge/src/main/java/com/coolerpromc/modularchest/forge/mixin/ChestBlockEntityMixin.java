package com.coolerpromc.modularchest.forge.mixin;

import com.coolerpromc.modularchest.block.entity.ChestGroup;
import com.coolerpromc.modularchest.block.entity.LiveChestContainer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.InvWrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChestBlockEntity.class)
public abstract class ChestBlockEntityMixin extends RandomizableContainerBlockEntity {
    protected ChestBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Inject(method = "createHandler", at = @At("HEAD"), cancellable = true, remap = false)
    private void modularChest$liveHandler(CallbackInfoReturnable<IItemHandlerModifiable> cir) {
        if (getBlockState().is(Blocks.CHEST)) {
            cir.setReturnValue(new InvWrapper(new LiveChestContainer((ChestBlockEntity) (Object) this)));
        }
    }

    @Override
    public AABB getRenderBoundingBox() {
        if (!getBlockState().is(Blocks.CHEST)) return super.getRenderBoundingBox();
        return ChestGroup.renderBox((ChestBlockEntity) (Object) this);
    }
}
