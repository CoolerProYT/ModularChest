package com.coolerpromc.modularchest.fabric.client;

import com.coolerpromc.modularchest.client.ModularChestScreen;
import com.coolerpromc.modularchest.menu.ModularChestMenu;
import com.coolerpromc.modularchest.registry.ModMenuTypes;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.Registry;

public class ModularChestClientFabric implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        Registry.register(BuiltInClientRegistries.MENU_SCREEN, ModMenuTypes.MODULAR_CHEST.id(),
                (MenuScreens.ScreenConstructor<ModularChestMenu, ModularChestScreen>) ModularChestScreen::new);
    }
}
