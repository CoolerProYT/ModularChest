package com.coolerpromc.modularchest;

import com.coolerpromc.modularchest.config.ModConfig;
import com.coolerpromc.modularchest.registry.ModMenuTypes;

public class ModularChestCommon {

    public static void init() {
        ModConfig.init();
        ModMenuTypes.init();
    }
}
