package com.coolerpromc.modularchest.neoforge.client;

import net.minecraft.world.level.block.entity.ChestBlockEntity;
import com.coolerpromc.modularchest.client.ModularChestRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.AABB;

public class NeoForgeModularChestRenderer extends ModularChestRenderer {
    public NeoForgeModularChestRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public AABB getRenderBoundingBox(ChestBlockEntity be) {
        return computeFormationBox(be);
    }
}
