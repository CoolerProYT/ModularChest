package com.coolerpromc.modularchest.neoforge.compat.sophisticatedstorage.mixin.client;

import com.coolerpromc.modularchest.neoforge.compat.sophisticatedstorage.client.GroupRenderState;
import net.p3pp3rf1y.sophisticatedstorage.client.render.ChestRenderer;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ChestRenderer.ChestRenderState.class)
public abstract class ChestRenderStateMixin implements GroupRenderState.Holder {
    @Unique
    private @Nullable GroupRenderState modularChest$group;

    @Override
    public @Nullable GroupRenderState modularChest$getGroup() {
        return modularChest$group;
    }

    @Override
    public void modularChest$setGroup(@Nullable GroupRenderState group) {
        modularChest$group = group;
    }
}
