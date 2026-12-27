package com.coolerpromc.modularchest.neoforge.compat.sophisticatedstorage;

import com.coolerpromc.modularchest.config.ModConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;
import net.p3pp3rf1y.sophisticatedcore.util.InventoryHelper;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlock;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageWrapper;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class StorageChestMerger {
    private static final int MAX_MENU_SLOTS = 32000;

    private StorageChestMerger() {
    }

    public static void placed(ServerLevel level, BlockPos pos, Direction clickedSide, boolean sneaking, @Nullable Player player) {
        ChestBlockEntity chest = StorageChestGroup.at(level, pos);
        if (chest == null || isDoubleChest(chest)) return;
        Component failureMessage = null;
        for (Direction direction : Direction.values()) {
            if (sneaking && direction != clickedSide) continue;
            BlockPos neighborPos = pos.relative(direction);
            if (!level.isLoaded(neighborPos)) continue;
            ChestBlockEntity neighbor = StorageChestGroup.at(level, neighborPos);
            if (neighbor == null || !canJoin(chest, neighbor)) continue;
            Component message = join(level, chest.getMainChestBlockEntity(), neighbor.getMainChestBlockEntity());
            if (message != null) failureMessage = message;
        }
        if (failureMessage != null && player != null) player.displayClientMessage(failureMessage, true);
    }

    private static boolean canJoin(ChestBlockEntity chest, ChestBlockEntity neighbor) {
        ChestBlockEntity chestRoot = chest.getMainChestBlockEntity();
        ChestBlockEntity neighborRoot = neighbor.getMainChestBlockEntity();
        if (chestRoot == null || neighborRoot == null || chestRoot == neighborRoot) return false;
        if (isUnavailable(chestRoot) || isUnavailable(neighborRoot)) return false;
        return chest.getBlockState().is(neighbor.getBlockState().getBlock()) && hasSameLook(chestRoot, neighborRoot);
    }

    private static boolean isUnavailable(ChestBlockEntity root) {
        return root.isPacked() || root.isLinkedStorage() || root.isBeingUpgraded();
    }

    private static boolean hasSameLook(ChestBlockEntity firstRoot, ChestBlockEntity secondRoot) {
        StorageWrapper firstWrapper = firstRoot.getStorageWrapper();
        StorageWrapper secondWrapper = secondRoot.getStorageWrapper();
        return firstRoot.getWoodType().equals(secondRoot.getWoodType())
                && firstWrapper.getMainColor() == secondWrapper.getMainColor()
                && firstWrapper.getAccentColor() == secondWrapper.getAccentColor();
    }

    private static @Nullable Component join(ServerLevel level, ChestBlockEntity placedRoot, ChestBlockEntity neighborRoot) {
        boolean placedHasUpgrades = hasUpgrades(placedRoot);
        boolean neighborHasUpgrades = hasUpgrades(neighborRoot);
        if (placedHasUpgrades && neighborHasUpgrades) {
            return Component.translatable("message.modularchest.sophisticatedstorage.both_have_upgrades");
        }

        int placedSize = groupSize(placedRoot);
        int neighborSize = groupSize(neighborRoot);
        int totalSlots = StorageChestSlots.slotCount(placedRoot) + StorageChestSlots.slotCount(neighborRoot);
        if (placedSize + neighborSize > ModConfig.maxGroupSize() || totalSlots > MAX_MENU_SLOTS) {
            return Component.translatable("message.modularchest.sophisticatedstorage.group_full", ModConfig.maxGroupSize());
        }

        convertDoubleChest(level, placedRoot);
        convertDoubleChest(level, neighborRoot);
        boolean placedIsLarger = placedSize > neighborSize;
        if (placedHasUpgrades || placedIsLarger && !neighborHasUpgrades) {
            merge(placedRoot, neighborRoot);
        } else {
            merge(neighborRoot, placedRoot);
        }
        return null;
    }

    private static boolean hasUpgrades(ChestBlockEntity root) {
        return !InventoryHelper.isEmpty(root.getStorageWrapper().getUpgradeHandler());
    }

    private static boolean isDoubleChest(ChestBlockEntity chest) {
        return chest.getBlockState().getValue(ChestBlock.TYPE) != ChestType.SINGLE;
    }

    private static int groupSize(ChestBlockEntity root) {
        if (isDoubleChest(root)) return 2;
        return Math.max(1, StorageChestLinks.of(root).modularChest$getMemberOffsets().size());
    }

    private static void convertDoubleChest(ServerLevel level, ChestBlockEntity mainChest) {
        if (!isDoubleChest(mainChest)) return;
        mainChest.closeMenusForThisBlock();
        List<ChestBlockEntity> members = new ArrayList<>();
        members.add(mainChest);
        BlockPos otherPos = mainChest.getBlockPos().relative(ChestBlock.getConnectedDirection(mainChest.getBlockState()));
        ChestBlockEntity otherChest = StorageChestGroup.at(level, otherPos);
        boolean hasOtherHalf = otherChest != null && otherChest.getMainPos().equals(mainChest.getBlockPos());
        if (hasOtherHalf) {
            otherChest.removeFromController();
            members.add(otherChest);
        }

        StorageChestGroup.linkToFirst(members);
        for (ChestBlockEntity member : members) {
            BlockState singleState = member.getBlockState().setValue(ChestBlock.TYPE, ChestType.SINGLE);
            level.setBlock(member.getBlockPos(), singleState, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        if (hasOtherHalf) otherChest.tryToAddToController();
        StorageChestGroup.sendUpdates(members);
    }

    private static void merge(ChestBlockEntity root, ChestBlockEntity addedRoot) {
        root.closeMenusForThisBlock();
        addedRoot.closeMenusForThisBlock();
        List<ChestBlockEntity> addedMembers = StorageChestGroup.members(addedRoot);
        List<ChestBlockEntity> allMembers = new ArrayList<>(StorageChestGroup.members(root));
        allMembers.addAll(addedMembers);
        for (ChestBlockEntity member : addedMembers) {
            member.removeFromController();
            member.setNotLinked();
        }

        moveInventory(addedRoot, root);
        StorageChestGroup.linkToFirst(allMembers);
        shrinkToSingleChest(addedRoot);
        root.getStorageWrapper().getUpgradeHandler().refreshUpgradeWrappers();
        for (ChestBlockEntity member : addedMembers) member.tryToAddToController();
        StorageChestGroup.sendUpdates(allMembers);
    }

    private static void moveInventory(ChestBlockEntity source, ChestBlockEntity target) {
        InventoryHandler sourceInventory = StorageChestSlots.inventory(source);
        int firstNewSlot = StorageChestSlots.slotCount(target);
        target.changeStorageSize(sourceInventory.getSlots(), 0);
        InventoryHandler targetInventory = StorageChestSlots.inventory(target);
        for (int slot = 0; slot < sourceInventory.getSlots(); slot++) {
            ItemStack stack = StorageChestSlots.takeStack(sourceInventory, slot);
            if (!stack.isEmpty()) targetInventory.setStackInSlot(firstNewSlot + slot, stack);
        }
        StorageChestSlots.copySettings(source, target, 0, firstNewSlot);
        StorageChestSlots.deleteSettingsFromSlot(source, 0);
    }

    private static void shrinkToSingleChest(ChestBlockEntity chest) {
        int extraSlots = StorageChestSlots.slotCount(chest) - StorageChestSlots.slotsOfSingleChest(chest);
        if (extraSlots > 0) chest.getStorageWrapper().changeSize(-extraSlots, 0);
    }
}
