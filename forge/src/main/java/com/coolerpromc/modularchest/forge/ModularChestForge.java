package com.coolerpromc.modularchest.forge;

import com.coolerpromc.modularchest.Constants;
import com.coolerpromc.modularchest.ModularChestCommon;
import com.coolerpromc.modularchest.forge.platform.ForgeRegistryHelper;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(Constants.MODID)
public class ModularChestForge {

    public ModularChestForge() {
        ModularChestCommon.init();
        ForgeRegistryHelper.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
