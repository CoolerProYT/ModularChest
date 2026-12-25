package com.coolerpromc.modularchest;

import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Constants {

    public static final String MODID = "modularchest";
    public static final String MOD_NAME = "ModularChest";
    public static final Logger LOG = LoggerFactory.getLogger(MOD_NAME);

    public static ResourceLocation id(String name){
        return ResourceLocation.fromNamespaceAndPath(MODID, name);
    }
}
