package com.coolerpromc.modularchest;

import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Constants {

    public static final String MODID = "modularchest";
    public static final String MOD_NAME = "ModularChest";
    public static final Logger LOG = LoggerFactory.getLogger(MOD_NAME);

    public static Identifier id(String name){
        return Identifier.fromNamespaceAndPath(MODID, name);
    }
}
