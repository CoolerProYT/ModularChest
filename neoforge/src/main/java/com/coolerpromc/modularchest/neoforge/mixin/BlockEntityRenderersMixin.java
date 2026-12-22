package com.coolerpromc.modularchest.neoforge.mixin;

import com.coolerpromc.modularchest.neoforge.client.NeoForgeModularChestRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.blockentity.state.ChestRenderState;
import net.minecraft.core.WritableRegistry;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(BlockEntityRenderers.class)
public abstract class BlockEntityRenderersMixin {
    @ModifyVariable(method = "register", at = @At("HEAD"), argsOnly = true)
    private static BlockEntityRendererProvider<?, ?> modularChest$replaceChestRenderer(
            BlockEntityRendererProvider<?, ?> renderer, WritableRegistry<BlockEntityRendererProvider<?, ?>> registry, BlockEntityType<?> type) {
        if (type != BlockEntityTypes.CHEST) return renderer;
        return (BlockEntityRendererProvider<ChestBlockEntity, ChestRenderState>) NeoForgeModularChestRenderer::new;
    }
}
