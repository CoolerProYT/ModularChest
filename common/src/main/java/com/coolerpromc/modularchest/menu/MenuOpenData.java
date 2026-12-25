package com.coolerpromc.modularchest.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

public record MenuOpenData(BlockPos pos, int slotCount) {

    public static MenuOpenData read(FriendlyByteBuf buf) {
        return new MenuOpenData(buf.readBlockPos(), buf.readVarInt());
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeVarInt(slotCount);
    }
}
