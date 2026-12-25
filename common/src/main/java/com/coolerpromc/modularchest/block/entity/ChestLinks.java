package com.coolerpromc.modularchest.block.entity;

import net.minecraft.world.level.block.entity.ChestBlockEntity;

public interface ChestLinks {
    int modularChest$getMask();

    void modularChest$setMask(int mask);

    ChestGroup modularChest$getGroup();

    void modularChest$setGroup(ChestGroup group);

    boolean modularChest$hasLootTable();

    static ChestLinks of(ChestBlockEntity chest) {
        return (ChestLinks) chest;
    }
}
