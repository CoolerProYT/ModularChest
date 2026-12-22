package com.coolerpromc.modularchest.menu;

import net.minecraft.world.Container;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class OffsetContainer implements Container {

    private static final int VISIBLE_SLOTS = ModularChestMenu.VISIBLE_ROWS * ModularChestMenu.COLS;

    private final Container backing;
    private int rowOffset = 0;

    public OffsetContainer(Container backing) {
        this.backing = backing;
    }

    public void setRowOffset(int rowOffset) {
        this.rowOffset = rowOffset;
    }

    public int getRowOffset() {
        return rowOffset;
    }

    public Container getBacking() {
        return backing;
    }

    private int actual(int viewSlot) {
        return viewSlot + rowOffset * ModularChestMenu.COLS;
    }

    @Override
    public int getContainerSize() {
        return VISIBLE_SLOTS;
    }

    @Override
    public boolean isEmpty() {
        for (int i = 0; i < VISIBLE_SLOTS; i++) {
            if (!getItem(i).isEmpty()) return false;
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        int a = actual(slot);
        return a < backing.getContainerSize() ? backing.getItem(a) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        int a = actual(slot);
        return a < backing.getContainerSize() ? backing.removeItem(a, amount) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        int a = actual(slot);
        return a < backing.getContainerSize() ? backing.removeItemNoUpdate(a) : ItemStack.EMPTY;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        int a = actual(slot);
        if (a < backing.getContainerSize()) {
            backing.setItem(a, stack);
        }
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        int a = actual(slot);
        return a < backing.getContainerSize() && backing.canPlaceItem(a, stack);
    }

    @Override
    public int getMaxStackSize() {
        return backing.getMaxStackSize();
    }

    @Override
    public void setChanged() {
        backing.setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return backing.stillValid(player);
    }

    @Override
    public void startOpen(ContainerUser player) {
        backing.startOpen(player);
    }

    @Override
    public void stopOpen(ContainerUser player) {
        backing.stopOpen(player);
    }

    @Override
    public void clearContent() {
        for (int i = 0; i < VISIBLE_SLOTS; i++) {
            setItem(i, ItemStack.EMPTY);
        }
    }
}
