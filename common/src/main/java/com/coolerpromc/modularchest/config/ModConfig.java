package com.coolerpromc.modularchest.config;

import com.coolerpromc.coolerconfig.config.ConfigBuilder;
import com.coolerpromc.coolerconfig.config.ConfigFormat;
import com.coolerpromc.coolerconfig.config.ConfigSide;
import com.coolerpromc.coolerconfig.config.ConfigSpec;
import com.coolerpromc.coolerconfig.config.ConfigValue;
import com.coolerpromc.modularchest.Constants;

public class ModConfig {
    public static ConfigSpec CONFIG;

    public static ConfigValue<Integer> MAX_GROUP_SIZE;

    public static void init() {
        ConfigBuilder builder = ConfigSpec.builder(Constants.MODID, ConfigFormat.JSON5).side(ConfigSide.COMMON)
                .comment("Modular Chest settings.");

        MAX_GROUP_SIZE = builder.defineInt("maxGroupSize", 64, 2, 4096,
                "The most chests that can connect into one group. A larger set of connected chests stops acting as a group: "
                        + "each chest opens, renders and works with hoppers and comparators like a vanilla chest until the set is made smaller. "
                        + "Big groups cost server time on every hopper and comparator update. "
                        + "Servers and clients should use the same value, because the client uses it to draw the merged chest model.");

        CONFIG = builder.build();
    }

    public static int maxGroupSize() {
        return MAX_GROUP_SIZE == null ? 64 : MAX_GROUP_SIZE.get();
    }
}
