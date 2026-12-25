package com.coolerpromc.modularchest.block.entity;

import com.coolerpromc.modularchest.config.ModConfig;
import com.coolerpromc.modularchest.menu.MenuOpenData;
import com.coolerpromc.modularchest.menu.ModularChestMenu;
import com.coolerpromc.modularchest.mixin.BaseContainerBlockEntityAccessor;
import com.coolerpromc.modularchest.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.LockCode;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicLong;

public final class ChestGroup implements Container {
    private static final int SLOTS = 27;
    private static final WeakHashMap<Level, AtomicLong> REVISIONS = new WeakHashMap<>();
    private final List<ChestBlockEntity> members;
    private final AtomicLong revisions;
    private final long revision;
    private final int cap;
    private final boolean oversized;

    private ChestGroup(List<ChestBlockEntity> members, AtomicLong revisions, long revision, int cap, boolean oversized) {
        this.members = List.copyOf(members);
        this.revisions = revisions;
        this.revision = revision;
        this.cap = cap;
        this.oversized = oversized;
    }

    public static void invalidate(Level level) {
        if (level != null) revisions(level).incrementAndGet();
    }

    private static synchronized AtomicLong revisions(Level level) {
        return REVISIONS.computeIfAbsent(level, key -> new AtomicLong());
    }

    public boolean isCurrent() {
        return revision == revisions.get() && cap == ModConfig.maxGroupSize();
    }

    public static ChestBlockEntity at(Level level, BlockPos pos) {
        if (!level.hasChunkAt(pos) || !level.getBlockState(pos).is(Blocks.CHEST)) return null;
        return level.getBlockEntity(pos) instanceof ChestBlockEntity chest ? chest : null;
    }

    public static ChestGroup find(ChestBlockEntity start) {
        Level level = start.getLevel();
        ChestGroup cached = ChestLinks.of(start).modularChest$getGroup();
        if (cached != null && cached.isCurrent()) return cached;
        AtomicLong revisions = revisions(level);
        long version = revisions.get();
        int cap = ModConfig.maxGroupSize();

        List<ChestBlockEntity> members = new ArrayList<>();
        Set<BlockPos> visited = new HashSet<>();
        ArrayDeque<ChestBlockEntity> queue = new ArrayDeque<>();
        visited.add(start.getBlockPos());
        queue.add(start);
        while (!queue.isEmpty()) {
            ChestBlockEntity chest = queue.remove();
            members.add(chest);
            if (members.size() > cap) {
                ChestGroup alone = new ChestGroup(List.of(start), revisions, version, cap, true);
                ChestLinks.of(start).modularChest$setGroup(alone);
                return alone;
            }
            int mask = ChestLinks.of(chest).modularChest$getMask();
            for (Direction direction : Direction.values()) {
                if ((mask & bit(direction)) != 0) continue;
                BlockPos next = chest.getBlockPos().relative(direction);
                if (visited.contains(next)) continue;
                ChestBlockEntity neighbor = at(level, next);
                if (neighbor == null || (ChestLinks.of(neighbor).modularChest$getMask() & bit(direction.getOpposite())) != 0) continue;
                visited.add(next);
                queue.add(neighbor);
            }
        }

        members.sort(Comparator.comparing(ChestBlockEntity::getBlockPos));
        if (members.size() == 2 && members.getFirst().getBlockState().getValue(ChestBlock.TYPE) == ChestType.LEFT) {
            members = members.reversed();
        }
        ChestGroup group = new ChestGroup(members, revisions, version, cap, false);
        for (ChestBlockEntity member : members) {
            ChestLinks.of(member).modularChest$setGroup(group);
        }
        return group;
    }

    private static int bit(Direction direction) {
        return 1 << direction.get3DDataValue();
    }

    public static void placed(Level level, BlockPos pos, Direction clickedSide, boolean sneaking) {
        ChestBlockEntity chest = at(level, pos);
        if (chest == null) return;
        int mask = 0;
        for (Direction direction : Direction.values()) {
            ChestBlockEntity neighbor = at(level, pos.relative(direction));
            if (neighbor == null) continue;
            ChestLinks links = ChestLinks.of(neighbor);
            links.modularChest$setMask(links.modularChest$getMask() & ~bit(direction.getOpposite()));
            if (sneaking && direction != clickedSide) mask |= bit(direction);
        }
        ChestLinks.of(chest).modularChest$setMask(mask);
    }

    public boolean oversized() {
        return oversized;
    }

    public int cap() {
        return cap;
    }

    public List<ChestBlockEntity> members() {
        return members;
    }

    public ChestBlockEntity root() {
        return members.getFirst();
    }

    public boolean open(ServerPlayer player, ChestBlockEntity clicked) {
        for (ChestBlockEntity chest : members) {
            if (ChestBlock.isChestBlockedAt(player.level(), chest.getBlockPos())) return false;
            if (!chest.canOpen(player)) return false;
        }
        for (ChestBlockEntity chest : members) chest.unpackLootTable(player);
        Component title = clicked.getDisplayName();
        if (members.size() > 1 && !clicked.hasCustomName()) {
            title = members.stream().filter(ChestBlockEntity::hasCustomName).findFirst()
                    .map(ChestBlockEntity::getDisplayName).orElse(Component.translatable("container.chestDouble"));
        }
        SimpleMenuProvider provider = new SimpleMenuProvider((id, inventory, user) -> new ModularChestMenu(id, inventory, this), title);
        Services.PLATFORM.openMenu(player, provider, MenuOpenData.STREAM_CODEC, new MenuOpenData(clicked.getBlockPos(), getContainerSize()));
        return true;
    }

    private static boolean isLocked(ChestBlockEntity chest) {
        return !((BaseContainerBlockEntityAccessor) chest).modularChest$getLockKey().equals(LockCode.NO_LOCK);
    }

    public static void redistribute(ChestBlockEntity removed) {
        if (removed.getLootTable() != null || isLocked(removed) || removed.isEmpty()) return;
        ChestGroup group = find(removed);
        if (group.oversized()) return;
        for (int i = 0; i < SLOTS; i++) {
            ItemStack stack = removed.getItem(i);
            if (stack.isEmpty()) continue;
            Slot empty = null;
            for (ChestBlockEntity chest : group.members) {
                if (chest == removed || chest.getLootTable() != null || isLocked(chest) || chest.isRemoved()) continue;
                for (int j = 0; j < SLOTS; j++) {
                    ItemStack target = chest.getItem(j);
                    if (target.isEmpty()) {
                        if (empty == null) empty = new Slot(chest, j, 0, 0);
                    } else if (ItemStack.isSameItemSameComponents(stack, target)) {
                        new Slot(chest, j, 0, 0).safeInsert(stack);
                        if (stack.isEmpty()) break;
                    }
                }
                if (stack.isEmpty()) break;
            }
            if (!stack.isEmpty() && empty != null) empty.safeInsert(stack);
        }
    }

    @Override
    public int getContainerSize() {
        return members.size() * SLOTS;
    }

    @Override
    public boolean isEmpty() {
        return members.stream().allMatch(ChestBlockEntity::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return members.get(slot / SLOTS).getItem(slot % SLOTS);
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        return members.get(slot / SLOTS).removeItem(slot % SLOTS, count);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return members.get(slot / SLOTS).removeItemNoUpdate(slot % SLOTS);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        members.get(slot / SLOTS).setItem(slot % SLOTS, stack);
    }

    @Override
    public void setChanged() {
        for (ChestBlockEntity chest : members) chest.setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        if (root().isRemoved() || root().getLevel() != player.level()) return false;
        if (!isCurrent() && !members.equals(find(root()).members)) return false;
        for (ChestBlockEntity chest : members) {
            if (chest.stillValid(player)) return true;
        }
        return false;
    }

    @Override
    public void startOpen(Player user) {
        root().startOpen(user);
    }

    @Override
    public void stopOpen(Player user) {
        root().stopOpen(user);
    }

    @Override
    public void clearContent() {
        for (ChestBlockEntity chest : members) chest.clearContent();
    }
}
