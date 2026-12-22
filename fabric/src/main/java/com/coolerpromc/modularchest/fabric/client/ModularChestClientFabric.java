package com.coolerpromc.modularchest.fabric.client;

import com.coolerpromc.modularchest.client.ModularChestRenderer;
import com.coolerpromc.modularchest.client.ModularChestScreen;
import com.coolerpromc.modularchest.registry.ModMenuTypes;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.world.level.block.entity.BlockEntityTypes;

public class ModularChestClientFabric implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        BlockEntityRenderers.register(BlockEntityTypes.CHEST, ModularChestRenderer::new);
        MenuScreens.register(ModMenuTypes.MODULAR_CHEST.get(), ModularChestScreen::new);
    }
}
