package com.coolerpromc.modularchest.neoforge;

import com.coolerpromc.modularchest.Constants;
import com.coolerpromc.modularchest.ModularChestCommon;
import com.coolerpromc.modularchest.neoforge.platform.NeoForgeRegistryHelper;
import com.coolerpromc.modularchest.block.entity.LiveChestContainer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import net.neoforged.fml.common.Mod;

@Mod(Constants.MODID)
public class ModularChestNeoForge {

    public ModularChestNeoForge(IEventBus eventBus) {
        ModularChestCommon.init();
        NeoForgeRegistryHelper.register(eventBus);
        eventBus.addListener(EventPriority.HIGH, ModularChestNeoForge::registerCapabilities);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlock(Capabilities.ItemHandler.BLOCK, (level, pos, state, blockEntity, side) ->
                blockEntity instanceof ChestBlockEntity chest ? new InvWrapper(new LiveChestContainer(chest)) : null, Blocks.CHEST);
    }
}
