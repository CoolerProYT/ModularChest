package com.coolerpromc.modularchest.neoforge;

import com.coolerpromc.modularchest.Constants;
import com.coolerpromc.modularchest.ModularChestCommon;
import com.coolerpromc.modularchest.neoforge.platform.NeoForgeRegistryHelper;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(Constants.MODID)
public class ModularChestNeoForge {

    public ModularChestNeoForge(IEventBus eventBus) {
        ModularChestCommon.init();
        NeoForgeRegistryHelper.register(eventBus);
    }
}
