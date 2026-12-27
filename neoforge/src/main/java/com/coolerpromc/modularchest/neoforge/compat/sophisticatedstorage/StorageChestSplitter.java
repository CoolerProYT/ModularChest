package com.coolerpromc.modularchest.neoforge.compat.sophisticatedstorage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.p3pp3rf1y.sophisticatedcore.inventory.ContainerContents;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;
import net.p3pp3rf1y.sophisticatedcore.util.ValueIOHelper;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageWrapper;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class StorageChestSplitter {
    private StorageChestSplitter() {
    }

    public static void removeAndDropLeftovers(ChestBlockEntity chest) {
        BlockPos pos = chest.getBlockPos();
        for (ItemStack leftover : removeFromGroup(chest)) {
            while (!leftover.isEmpty()) {
                ItemStack dropped = leftover.split(leftover.getMaxStackSize());
                Containers.dropItemStack(chest.getLevel(), pos.getX(), pos.getY(), pos.getZ(), dropped);
            }
        }
    }

    public static void removeAndDeleteLeftovers(ChestBlockEntity chest) {
        removeFromGroup(chest);
    }

    private static List<ItemStack> removeFromGroup(ChestBlockEntity chest) {
        if (!(chest.getLevel() instanceof ServerLevel level) || chest.isBeingUpgraded() || !StorageChestGroup.hasLinks(chest)) return List.of();
        ChestBlockEntity root = StorageChestGroup.root(chest);
        List<ChestBlockEntity> members = StorageChestGroup.members(chest);
        int groupSize = Math.max(members.size(), StorageChestGroup.memberPositions(root).size());
        List<ChestBlockEntity> remaining = new ArrayList<>(members);
        remaining.remove(chest);
        if (remaining.isEmpty()) {
            StorageChestGroup.unlink(chest);
            return List.of();
        }

        root.closeMenusForThisBlock();
        List<List<ChestBlockEntity>> parts = connectedParts(remaining, root);
        List<ChestBlockEntity> mainPart = parts.getFirst();
        ChestBlockEntity mainRoot = mainPart.getFirst();
        List<ChestBlockEntity> membersWithNewRoot = new ArrayList<>(remaining);
        if (mainRoot == root) membersWithNewRoot.removeAll(mainPart);
        chest.removeFromController();
        membersWithNewRoot.forEach(ChestBlockEntity::removeFromController);

        StorageChestGroup.copyColors(root, chest);
        if (mainRoot != root) moveStorage(level, root, mainRoot);
        StorageChestGroup.unlink(chest);
        parts.forEach(StorageChestGroup::linkToFirst);

        int slotsPerChest = StorageChestSlots.slotCount(mainRoot) / groupSize;
        List<ItemStack> leftovers = divideItems(parts, slotsPerChest);
        for (List<ChestBlockEntity> part : parts) {
            part.getFirst().getStorageWrapper().getUpgradeHandler().refreshUpgradeWrappers();
        }
        membersWithNewRoot.forEach(ChestBlockEntity::tryToAddToController);
        StorageChestGroup.sendUpdates(remaining);
        return leftovers;
    }

    private static List<List<ChestBlockEntity>> connectedParts(List<ChestBlockEntity> chests, ChestBlockEntity root) {
        Map<BlockPos, ChestBlockEntity> unvisited = new HashMap<>();
        for (ChestBlockEntity chest : chests) unvisited.put(chest.getBlockPos(), chest);
        List<List<ChestBlockEntity>> parts = new ArrayList<>();
        for (ChestBlockEntity start : chests) {
            if (unvisited.remove(start.getBlockPos()) != null) parts.add(connectedChests(start, unvisited));
        }
        Comparator<List<ChestBlockEntity>> rootPartFirst = Comparator.comparing(part -> !part.contains(root));
        Comparator<List<ChestBlockEntity>> largestFirst = Comparator.comparing(List::size, Comparator.reverseOrder());
        parts.sort(rootPartFirst.thenComparing(largestFirst));
        return parts;
    }

    private static List<ChestBlockEntity> connectedChests(ChestBlockEntity start, Map<BlockPos, ChestBlockEntity> unvisited) {
        List<ChestBlockEntity> connected = new ArrayList<>();
        ArrayDeque<ChestBlockEntity> queue = new ArrayDeque<>();
        queue.add(start);
        while (!queue.isEmpty()) {
            ChestBlockEntity chest = queue.remove();
            connected.add(chest);
            for (Direction direction : Direction.values()) {
                ChestBlockEntity neighbor = unvisited.remove(chest.getBlockPos().relative(direction));
                if (neighbor != null) queue.add(neighbor);
            }
        }
        return connected;
    }

    private static void moveStorage(ServerLevel level, ChestBlockEntity source, ChestBlockEntity target) {
        CompoundTag storage = ValueIOHelper.collectOutputToTag(level.registryAccess(), source.getStorageWrapper()::serialize);
        target.getStorageWrapper().deserialize(ValueIOHelper.inputFromCompoundTag(level.registryAccess(), storage));
        target.syncTogglesFrom(source);
        if (source.hasCustomName()) target.setCustomName(source.getCustomName());
        clearStorage(source);
    }

    private static void clearStorage(ChestBlockEntity chest) {
        StorageWrapper wrapper = chest.getStorageWrapper();
        wrapper.replaceContents(new ContainerContents());
        wrapper.setContentsUuid(null);
        wrapper.changeSize(StorageChestSlots.slotsOfSingleChest(chest) - wrapper.getNumberOfInventorySlots(), 0);
        chest.setCustomName(null);
    }

    private static List<ItemStack> divideItems(List<List<ChestBlockEntity>> parts, int slotsPerChest) {
        ChestBlockEntity mainRoot = parts.getFirst().getFirst();
        InventoryHandler mainInventory = StorageChestSlots.inventory(mainRoot);
        int mainPartSlots = parts.getFirst().size() * slotsPerChest;
        List<ItemStack> leftovers = new ArrayList<>();

        int nextSlot = mainPartSlots;
        for (List<ChestBlockEntity> part : parts.subList(1, parts.size())) {
            int partSlots = part.size() * slotsPerChest;
            leftovers.addAll(moveSlots(mainRoot, part.getFirst(), nextSlot, partSlots));
            nextSlot += partSlots;
        }
        for (int slot = nextSlot; slot < mainInventory.size(); slot++) {
            ItemStack stack = StorageChestSlots.takeStack(mainInventory, slot);
            if (!stack.isEmpty()) leftovers.add(stack);
        }
        StorageChestSlots.deleteSettingsFromSlot(mainRoot, mainPartSlots);
        mainRoot.changeStorageSize(mainPartSlots - mainInventory.size(), 0);

        for (ItemStack leftover : leftovers) {
            for (List<ChestBlockEntity> part : parts) {
                if (!leftover.isEmpty()) StorageChestSlots.insertWithoutUpgrades(part.getFirst(), leftover);
            }
        }
        return leftovers;
    }

    private static List<ItemStack> moveSlots(ChestBlockEntity source, ChestBlockEntity target, int firstSlot, int slotCount) {
        target.changeStorageSize(slotCount - StorageChestSlots.slotCount(target), 0);
        target.syncTogglesFrom(source);
        StorageChestGroup.copyColors(source, target);

        InventoryHandler sourceInventory = StorageChestSlots.inventory(source);
        InventoryHandler targetInventory = StorageChestSlots.inventory(target);
        List<ItemStack> leftovers = new ArrayList<>();
        for (int slot = 0; slot < slotCount; slot++) {
            ItemStack stack = StorageChestSlots.takeStack(sourceInventory, firstSlot + slot);
            if (stack.isEmpty()) continue;
            int slotLimit = targetInventory.getBaseCapacity(ItemResource.of(stack));
            targetInventory.setStackInSlot(slot, stack.split(slotLimit));
            if (!stack.isEmpty()) leftovers.add(stack);
        }
        StorageChestSlots.copySettings(source, target, firstSlot, -firstSlot);
        StorageChestSlots.deleteSettingsFromSlot(target, slotCount);
        return leftovers;
    }

    public static int estimateDrops(ChestBlockEntity chest, int averageDropSize) {
        ChestBlockEntity root = StorageChestGroup.root(chest);
        List<ChestBlockEntity> remaining = new ArrayList<>(StorageChestGroup.members(chest));
        InventoryHandler inventory = StorageChestSlots.inventory(root);
        int slotsPerChest = inventory.size() / remaining.size();
        remaining.remove(chest);
        if (remaining.isEmpty()) return 0;
        int mainPartSlots = connectedParts(remaining, root).getFirst().size() * slotsPerChest;
        int remainingSlots = remaining.size() * slotsPerChest;

        int emptySlots = 0;
        for (int slot = 0; slot < mainPartSlots; slot++) {
            if (inventory.getInternalStack(slot).isEmpty()) emptySlots++;
        }

        int drops = 0;
        for (int slot = mainPartSlots; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getInternalStack(slot);
            boolean movesToOtherPart = slot < remainingSlots;
            int leftoverCount = movesToOtherPart ? stack.getCount() - stack.getMaxStackSize() : stack.getCount();
            if (leftoverCount <= 0) continue;
            if (emptySlots > 0) {
                emptySlots--;
            } else {
                drops += Math.ceilDiv(leftoverCount, Math.min(stack.getMaxStackSize(), averageDropSize));
            }
        }
        return drops;
    }
}
