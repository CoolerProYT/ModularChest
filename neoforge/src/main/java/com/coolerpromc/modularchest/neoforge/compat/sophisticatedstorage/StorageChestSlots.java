package com.coolerpromc.modularchest.neoforge.compat.sophisticatedstorage;

import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.inventory.IInventoryPartHandler;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;
import net.p3pp3rf1y.sophisticatedcore.settings.ISettingsCategory;
import net.p3pp3rf1y.sophisticatedcore.settings.SettingsHandler;
import net.p3pp3rf1y.sophisticatedcore.settings.memory.MemorySettingsCategory;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeHandler;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlock;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;

import java.util.List;

public final class StorageChestSlots {
    private StorageChestSlots() {
    }

    static InventoryHandler inventory(ChestBlockEntity chest) {
        return chest.getStorageWrapper().getInventoryHandler();
    }

    static int slotCount(ChestBlockEntity chest) {
        return inventory(chest).getSlots();
    }

    static int slotsOfSingleChest(ChestBlockEntity chest) {
        return ((ChestBlock) chest.getBlockState().getBlock()).getNumberOfInventorySlots();
    }

    static ItemStack takeStack(InventoryHandler inventory, int slot) {
        ItemStack stack = inventory.getSlotStack(slot).copy();
        if (!stack.isEmpty()) inventory.setStackInSlot(slot, ItemStack.EMPTY);
        return stack;
    }

    public static void clearShareOfChest(ChestBlockEntity chest) {
        List<ChestBlockEntity> members = StorageChestGroup.members(chest);
        ChestBlockEntity root = members.getFirst();
        InventoryHandler inventory = inventory(root);
        int slotsPerChest = inventory.getSlots() / members.size();
        int firstSlot = members.indexOf(chest) * slotsPerChest;
        for (int slot = firstSlot; slot < firstSlot + slotsPerChest; slot++) takeStack(inventory, slot);
        if (chest == root) clearUpgrades(root);
    }

    private static void clearUpgrades(ChestBlockEntity root) {
        UpgradeHandler upgrades = root.getStorageWrapper().getUpgradeHandler();
        for (int slot = 0; slot < upgrades.getSlots(); slot++) upgrades.setStackInSlot(slot, ItemStack.EMPTY);
    }

    static void insertWithoutUpgrades(ChestBlockEntity root, ItemStack stack) {
        InventoryHandler inventory = inventory(root);
        for (int slot = 0; slot < inventory.getSlots() && !stack.isEmpty(); slot++) {
            if (!inventory.getSlotStack(slot).isEmpty()) addToSlot(inventory, slot, stack);
        }

        MemorySettingsCategory memory = root.getStorageWrapper().getSettingsHandler().getTypeCategory(MemorySettingsCategory.class);
        for (int slot = 0; slot < inventory.getSlots() && !stack.isEmpty(); slot++) {
            if (!inventory.getSlotStack(slot).isEmpty()) continue;
            if (root.isLocked() && !memory.isSlotSelected(slot)) continue;
            addToSlot(inventory, slot, stack);
        }
    }

    private static void addToSlot(InventoryHandler inventory, int slot, ItemStack stack) {
        ItemStack stored = inventory.getSlotStack(slot);
        if (!stored.isEmpty() && !ItemStack.isSameItemSameComponents(stored, stack)) return;
        if (isCompressionSlot(inventory, slot) || !inventory.isItemValid(slot, stack)) return;
        int freeSpace = inventory.getStackLimit(slot, stack) - stored.getCount();
        int movedCount = Math.min(stack.getCount(), freeSpace);
        if (movedCount <= 0) return;
        inventory.setStackInSlot(slot, stack.copyWithCount(stored.getCount() + movedCount));
        stack.shrink(movedCount);
    }

    private static boolean isCompressionSlot(InventoryHandler inventory, int slot) {
        return !(inventory.getInventoryPartitioner().getPartBySlot(slot) instanceof IInventoryPartHandler.Default);
    }

    static void copySettings(ChestBlockEntity source, ChestBlockEntity target, int firstSlot, int slotOffset) {
        SettingsHandler targetSettings = target.getStorageWrapper().getSettingsHandler();
        for (ISettingsCategory<?> category : source.getStorageWrapper().getSettingsHandler().getSettingsCategories().values()) {
            copyCategory(category, targetSettings, firstSlot, slotOffset);
        }
    }

    @SuppressWarnings("unchecked")
    private static <T extends ISettingsCategory<T>> void copyCategory(ISettingsCategory<?> category, SettingsHandler targetSettings,
                                                                         int firstSlot, int slotOffset) {
        T sourceCategory = (T) category;
        T targetCategory = targetSettings.getTypeCategory((Class<T>) sourceCategory.getClass());
        sourceCategory.copyTo(targetCategory, firstSlot, slotOffset);
    }

    static void deleteSettingsFromSlot(ChestBlockEntity chest, int firstSlot) {
        for (ISettingsCategory<?> category : chest.getStorageWrapper().getSettingsHandler().getSettingsCategories().values()) {
            category.deleteSlotSettingsFrom(firstSlot);
        }
    }
}
