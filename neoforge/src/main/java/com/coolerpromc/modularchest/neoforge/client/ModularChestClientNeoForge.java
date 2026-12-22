package com.coolerpromc.modularchest.neoforge.client;

import com.coolerpromc.modularchest.Constants;
import com.coolerpromc.modularchest.client.ModularChestScreen;
import com.coolerpromc.modularchest.menu.ModularChestMenu;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

import static com.coolerpromc.modularchest.Constants.MODID;

@EventBusSubscriber(modid = MODID, value = Dist.CLIENT)
public class ModularChestClientNeoForge {
    @SubscribeEvent
    public static void onRegister(RegisterEvent event) {
        event.register(ClientRegistries.MENU_SCREEN, Constants.id("modular_chest"),
                () -> (MenuScreens.ScreenConstructor<ModularChestMenu, ModularChestScreen>) ModularChestScreen::new);
    }
}
