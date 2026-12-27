package com.coolerpromc.modularchest.neoforge.compat.sophisticatedstorage;

import net.minecraft.core.BlockPos;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;
import org.jspecify.annotations.Nullable;

import java.util.Set;

public interface StorageChestLinks {
    @Nullable BlockPos modularChest$getRootOffset();

    Set<BlockPos> modularChest$getMemberOffsets();

    void modularChest$setLinks(@Nullable BlockPos rootOffset, Set<BlockPos> memberOffsets);

    static StorageChestLinks of(ChestBlockEntity chest) {
        return (StorageChestLinks) chest;
    }
}
