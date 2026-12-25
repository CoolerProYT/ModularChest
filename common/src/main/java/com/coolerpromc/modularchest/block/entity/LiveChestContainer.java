package com.coolerpromc.modularchest.block.entity;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

public final class LiveChestContainer implements Container {
    private final ChestBlockEntity chest;
    private ChestGroup group;

    public LiveChestContainer(ChestBlockEntity chest) {
        this.chest = chest;
    }

    private ChestGroup group() {
        if (group == null || !group.isCurrent()) group = ChestGroup.find(chest);
        return group;
    }

    private boolean has(int slot) {
        return slot >= 0 && slot < getContainerSize();
    }

    @Override
    public int getContainerSize() {
        return chest.isRemoved() ? 0 : group().getContainerSize();
    }

    @Override
    public boolean isEmpty() {
        return chest.isRemoved() || group().isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return has(slot) ? group().getItem(slot) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        return has(slot) ? group().removeItem(slot, count) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return has(slot) ? group().removeItemNoUpdate(slot) : ItemStack.EMPTY;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (has(slot)) group().setItem(slot, stack);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return has(slot) && group().canPlaceItem(slot, stack);
    }

    @Override
    public void setChanged() {
        if (!chest.isRemoved()) group().setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return !chest.isRemoved() && group().stillValid(player);
    }

    @Override
    public void clearContent() {
        if (!chest.isRemoved()) group().clearContent();
    }
}
