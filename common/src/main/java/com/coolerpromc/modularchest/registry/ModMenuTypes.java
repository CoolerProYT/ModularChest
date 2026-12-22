package com.coolerpromc.modularchest.registry;

import com.coolerpromc.modularchest.menu.MenuOpenData;
import com.coolerpromc.modularchest.menu.ModularChestMenu;
import com.coolerpromc.modularchest.platform.util.RegistryHandler;
import com.coolerpromc.modularchest.platform.Services;
import net.minecraft.world.inventory.MenuType;

public class ModMenuTypes {

    public static final RegistryHandler<MenuType<?>, MenuType<ModularChestMenu>> MODULAR_CHEST = Services.REGISTRY.registerMenuType(
            "modular_chest",
            (windowId, inventory, data) -> new ModularChestMenu(windowId, inventory, data.slotCount()),
            MenuOpenData.STREAM_CODEC
    );

    public static void init() {}
}
