package com.coolerpromc.modularchest.menu;

import com.coolerpromc.modularchest.registry.ModMenuTypes;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class ModularChestMenu extends AbstractContainerMenu {

    public static final int VISIBLE_ROWS = 6;
    public static final int COLS = 9;
    public static final int VISIBLE_SLOTS = VISIBLE_ROWS * COLS;

    public static final int BUTTON_SCROLL_UP = 0;
    public static final int BUTTON_SCROLL_DOWN = 1;

    private final Container actualContainer;
    private final OffsetContainer viewContainer;
    private final int totalSlots;

    private int rowOffset = 0;

    public ModularChestMenu(int windowId, Inventory playerInventory, int slotCount) {
        this(windowId, playerInventory, new SimpleContainer(VISIBLE_SLOTS), slotCount);
    }

    public ModularChestMenu(int windowId, Inventory playerInventory, Container container) {
        this(windowId, playerInventory, container, container.getContainerSize());
    }

    private ModularChestMenu(int windowId, Inventory playerInventory, Container container, int totalSlots) {
        super(ModMenuTypes.MODULAR_CHEST.get(), windowId);
        this.actualContainer = container;
        this.viewContainer = new OffsetContainer(container);
        this.totalSlots = totalSlots;
        container.startOpen(playerInventory.player);

        for (int i = 0; i < VISIBLE_SLOTS; i++) {
            int row = i / COLS;
            int col = i % COLS;
            addSlot(new Slot(viewContainer, i, 8 + col * 18, 18 + row * 18) {
                @Override
                public boolean isActive() {
                    return getContainerSlot() < totalSlots;
                }

                @Override
                public boolean mayPlace(ItemStack stack) {
                    return isActive() && container.canPlaceItem(getContainerSlot(), stack);
                }
            });
        }

        int inventoryY = 31 + getVisibleRows() * 18;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < COLS; col++) {
                addSlot(new Slot(playerInventory, col + (row + 1) * COLS, 8 + col * 18, inventoryY + row * 18));
            }
        }
        for (int col = 0; col < COLS; col++) {
            addSlot(new Slot(playerInventory, col, 8 + col * 18, inventoryY + 58));
        }

        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return rowOffset;
            }

            @Override
            public void set(int value) {
                rowOffset = value;
            }
        });
    }

    public int getRowOffset() {
        return rowOffset;
    }

    public int getTotalRows() {
        return totalSlots / COLS;
    }

    public int getVisibleRows() {
        return Math.min(getTotalRows(), VISIBLE_ROWS);
    }

    public int getMaxOffset() {
        return Math.max(0, getTotalRows() - VISIBLE_ROWS);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == BUTTON_SCROLL_UP) {
            if (rowOffset <= 0) return false;
            rowOffset--;
        } else if (id == BUTTON_SCROLL_DOWN) {
            if (rowOffset >= getMaxOffset()) return false;
            rowOffset++;
        } else if (id >= 2) {
            rowOffset = Math.max(0, Math.min(id - 2, getMaxOffset()));
        } else {
            return false;
        }
        viewContainer.setRowOffset(rowOffset);
        return true;
    }

    private boolean moveToChest(ItemStack stack) {
        int count = stack.getCount();
        moveItemStackTo(stack, 0, Math.min(totalSlots, VISIBLE_SLOTS), false);
        if (stack.isEmpty() || actualContainer.getContainerSize() <= VISIBLE_SLOTS) return stack.getCount() < count;

        int first = rowOffset * COLS;
        int empty = -1;
        for (int i = 0; i < totalSlots && !stack.isEmpty(); i++) {
            if (i >= first && i < first + VISIBLE_SLOTS) continue;
            ItemStack target = actualContainer.getItem(i);
            if (target.isEmpty()) {
                if (empty == -1 && actualContainer.canPlaceItem(i, stack)) empty = i;
            } else if (ItemStack.isSameItemSameComponents(stack, target)) {
                new Slot(actualContainer, i, 0, 0).safeInsert(stack);
            }
        }
        if (!stack.isEmpty() && empty >= 0) {
            new Slot(actualContainer, empty, 0, 0).safeInsert(stack);
        }
        return stack.getCount() < count;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.isActive() || !slot.hasItem()) return ItemStack.EMPTY;

        ItemStack stack = slot.getItem();
        ItemStack result = stack.copy();
        if (index < VISIBLE_SLOTS) {
            if (!moveItemStackTo(stack, VISIBLE_SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveToChest(stack)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return result;
    }

    @Override
    public boolean stillValid(Player player) {
        return actualContainer.stillValid(player) && actualContainer.getContainerSize() == totalSlots;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        actualContainer.stopOpen(player);
    }

    public Container getContainer() {
        return actualContainer;
    }
}
