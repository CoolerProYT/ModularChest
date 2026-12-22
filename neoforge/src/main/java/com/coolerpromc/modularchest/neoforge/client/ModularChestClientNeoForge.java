package com.coolerpromc.modularchest.neoforge.client;

import com.coolerpromc.modularchest.client.ModularChestScreen;
import com.coolerpromc.modularchest.registry.ModMenuTypes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.minecraft.world.level.block.entity.BlockEntityTypes;

import static com.coolerpromc.modularchest.Constants.MODID;

@EventBusSubscriber(modid = MODID, value = Dist.CLIENT)
public class ModularChestClientNeoForge {
    @SubscribeEvent
    public static void onEntityRenderersRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(BlockEntityTypes.CHEST, NeoForgeModularChestRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterMenuScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenuTypes.MODULAR_CHEST.get(), ModularChestScreen::new);
    }
}
