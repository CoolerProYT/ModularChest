package com.coolerpromc.modularchest.fabric;

import com.coolerpromc.modularchest.ModularChestCommon;
import net.fabricmc.api.ModInitializer;

public class ModularChestFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        ModularChestCommon.init();
    }
}
