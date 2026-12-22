package com.coolerpromc.modularchest.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

public record MenuOpenData(BlockPos pos, int slotCount) {

    public static final StreamCodec<RegistryFriendlyByteBuf, MenuOpenData> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public MenuOpenData decode(RegistryFriendlyByteBuf buf) {
            BlockPos pos = BlockPos.STREAM_CODEC.decode(buf);
            int slotCount = buf.readVarInt();
            return new MenuOpenData(pos, slotCount);
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buf, MenuOpenData value) {
            BlockPos.STREAM_CODEC.encode(buf, value.pos());
            buf.writeVarInt(value.slotCount());
        }
    };
}
