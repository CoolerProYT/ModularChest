package com.coolerpromc.modularchest.neoforge.compat.sophisticatedstorage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.p3pp3rf1y.sophisticatedcore.util.WorldHelper;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlock;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageWrapper;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class StorageChestGroup {
    private StorageChestGroup() {
    }

    public static @Nullable ChestBlockEntity at(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof ChestBlockEntity chest ? chest : null;
    }

    public static boolean hasLinks(ChestBlockEntity chest) {
        StorageChestLinks links = StorageChestLinks.of(chest);
        return links.modularChest$getRootOffset() != null || !links.modularChest$getMemberOffsets().isEmpty();
    }

    public static boolean isGrouped(ChestBlockEntity chest) {
        return hasLinks(chest) && members(chest).size() > 1;
    }

    public static @Nullable BlockPos rootPos(ChestBlockEntity chest) {
        BlockPos rootOffset = StorageChestLinks.of(chest).modularChest$getRootOffset();
        Level level = chest.getLevel();
        if (rootOffset == null || level == null) return null;
        BlockPos rootPos = chest.getBlockPos().offset(rootOffset);
        if (!level.isLoaded(rootPos)) return level.isClientSide() ? null : rootPos;
        ChestBlockEntity root = at(level, rootPos);
        if (root == null) return null;
        BlockPos offsetFromRoot = rootOffset.multiply(-1);
        return StorageChestLinks.of(root).modularChest$getMemberOffsets().contains(offsetFromRoot) ? rootPos : null;
    }

    public static ChestBlockEntity root(ChestBlockEntity chest) {
        BlockPos rootPos = rootPos(chest);
        if (rootPos == null) return chest;
        ChestBlockEntity root = at(chest.getLevel(), rootPos);
        return root == null ? chest : root;
    }

    public static List<ChestBlockEntity> members(ChestBlockEntity chest) {
        ChestBlockEntity root = root(chest);
        Level level = root.getLevel();
        List<ChestBlockEntity> members = new ArrayList<>();
        members.add(root);
        if (level == null) return members;
        for (BlockPos pos : memberPositions(root)) {
            if (pos.equals(root.getBlockPos())) continue;
            if (level.isClientSide() && !level.isLoaded(pos)) continue;
            ChestBlockEntity member = at(level, pos);
            if (member != null && pointsTo(member, root)) members.add(member);
        }
        return members;
    }

    private static boolean pointsTo(ChestBlockEntity member, ChestBlockEntity root) {
        BlockPos rootOffset = StorageChestLinks.of(member).modularChest$getRootOffset();
        return rootOffset != null && member.getBlockPos().offset(rootOffset).equals(root.getBlockPos());
    }

    public static Set<BlockPos> memberPositions(ChestBlockEntity root) {
        Set<BlockPos> positions = new LinkedHashSet<>();
        for (BlockPos offset : StorageChestLinks.of(root).modularChest$getMemberOffsets()) {
            positions.add(root.getBlockPos().offset(offset));
        }
        return positions;
    }

    public static List<BlockPos> neighborPositions(ChestBlockEntity root, Direction side) {
        Set<BlockPos> memberPositions = memberPositions(root);
        List<BlockPos> neighbors = new ArrayList<>();
        for (BlockPos pos : memberPositions) {
            BlockPos neighbor = pos.relative(side);
            if (!memberPositions.contains(neighbor)) neighbors.add(neighbor);
        }
        return neighbors;
    }

    public static boolean isAnyChestBlocked(ChestBlockEntity chest) {
        for (ChestBlockEntity member : members(chest)) {
            if (ChestBlock.isChestBlockedAt(member.getLevel(), member.getBlockPos())) return true;
        }
        return false;
    }

    public static boolean isAnyChestInRange(ChestBlockEntity root, Player player, double buffer) {
        for (BlockPos pos : memberPositions(root)) {
            if (player.isWithinBlockInteractionRange(pos, buffer)) return true;
        }
        return false;
    }

    public static int slotsAfterTierUpgrade(ChestBlockEntity chest, int slotsPerChest) {
        int memberCount = StorageChestLinks.of(chest).modularChest$getMemberOffsets().size();
        return slotsPerChest * Math.max(1, memberCount);
    }

    public static void updateMembersFromRoot(ChestBlockEntity root) {
        Level level = root.getLevel();
        if (level == null || level.isClientSide()) return;
        for (BlockPos pos : memberPositions(root)) {
            if (pos.equals(root.getBlockPos()) || !level.isLoaded(pos)) continue;
            ChestBlockEntity member = at(level, pos);
            if (member == null || !root.getBlockPos().equals(rootPos(member))) continue;
            level.updateNeighbourForOutputSignal(pos, member.getBlockState().getBlock());
            copyColors(root, member);
        }
    }

    static void copyColors(ChestBlockEntity source, ChestBlockEntity target) {
        StorageWrapper sourceWrapper = source.getStorageWrapper();
        StorageWrapper targetWrapper = target.getStorageWrapper();
        int mainColor = sourceWrapper.getMainColor();
        int accentColor = sourceWrapper.getAccentColor();
        if (targetWrapper.getMainColor() == mainColor && targetWrapper.getAccentColor() == accentColor) return;
        targetWrapper.setColors(mainColor, accentColor);
    }

    static void linkToFirst(List<ChestBlockEntity> members) {
        ChestBlockEntity root = members.getFirst();
        if (members.size() == 1) {
            unlink(root);
            return;
        }
        Set<BlockPos> memberOffsets = new LinkedHashSet<>();
        for (ChestBlockEntity member : members) {
            BlockPos offsetFromRoot = member.getBlockPos().subtract(root.getBlockPos());
            memberOffsets.add(offsetFromRoot);
            if (member != root) StorageChestLinks.of(member).modularChest$setLinks(offsetFromRoot.multiply(-1), Set.of());
        }
        StorageChestLinks.of(root).modularChest$setLinks(null, memberOffsets);
    }

    static void unlink(ChestBlockEntity chest) {
        StorageChestLinks.of(chest).modularChest$setLinks(null, Set.of());
    }

    public static void sendUpdates(List<ChestBlockEntity> members) {
        for (ChestBlockEntity member : members) {
            member.invalidateCapabilities();
            member.setChanged();
            member.setUpdateBlockRender();
            WorldHelper.notifyBlockUpdate(member);
        }
    }
}
