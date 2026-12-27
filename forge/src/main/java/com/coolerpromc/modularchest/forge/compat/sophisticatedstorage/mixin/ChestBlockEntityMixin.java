package com.coolerpromc.modularchest.forge.compat.sophisticatedstorage.mixin;

import com.coolerpromc.modularchest.forge.compat.sophisticatedstorage.StorageChestGroup;
import com.coolerpromc.modularchest.forge.compat.sophisticatedstorage.StorageChestLinks;
import com.coolerpromc.modularchest.forge.compat.sophisticatedstorage.StorageChestSlots;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlock;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.WoodStorageBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.common.gui.StorageContainerMenu;
import net.p3pp3rf1y.sophisticatedstorage.common.gui.StorageSettingsContainerMenu;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Mixin(ChestBlockEntity.class)
public abstract class ChestBlockEntityMixin extends WoodStorageBlockEntity implements StorageChestLinks {
    @Unique
    private static final String MODULAR_CHEST_ROOT = "modularchest:root";
    @Unique
    private static final String MODULAR_CHEST_MEMBERS = "modularchest:members";
    @Unique
    private static final int MODULAR_CHEST_LID_CHECK_DELAY = 5;
    @Unique
    private @Nullable BlockPos modularChest$rootOffset;
    @Unique
    private Set<BlockPos> modularChest$memberOffsets = Set.of();

    protected ChestBlockEntityMixin(BlockPos pos, BlockState state, BlockEntityType<? extends StorageBlockEntity> type) {
        super(pos, state, type);
    }

    @Unique
    private ChestBlockEntity modularChest$self() {
        return (ChestBlockEntity) (Object) this;
    }

    @Override
    public @Nullable BlockPos modularChest$getRootOffset() {
        return modularChest$rootOffset;
    }

    @Override
    public Set<BlockPos> modularChest$getMemberOffsets() {
        return modularChest$memberOffsets;
    }

    @Override
    public void modularChest$setLinks(@Nullable BlockPos rootOffset, Set<BlockPos> memberOffsets) {
        modularChest$rootOffset = rootOffset;
        modularChest$memberOffsets = memberOffsets;
    }

    @Override
    protected void saveSynchronizedData(CompoundTag tag) {
        super.saveSynchronizedData(tag);
        if (modularChest$rootOffset != null) {
            BlockPos.CODEC.encodeStart(NbtOps.INSTANCE, modularChest$rootOffset).result().ifPresent(root -> tag.put(MODULAR_CHEST_ROOT, root));
        }
        if (modularChest$memberOffsets.isEmpty()) return;
        BlockPos.CODEC.listOf().encodeStart(NbtOps.INSTANCE, List.copyOf(modularChest$memberOffsets))
                .result().ifPresent(members -> tag.put(MODULAR_CHEST_MEMBERS, members));
    }

    @Override
    public void loadSynchronizedData(CompoundTag tag) {
        modularChest$rootOffset = BlockPos.CODEC.parse(NbtOps.INSTANCE, tag.get(MODULAR_CHEST_ROOT)).result().orElse(null);
        List<BlockPos> members = BlockPos.CODEC.listOf().parse(NbtOps.INSTANCE, tag.get(MODULAR_CHEST_MEMBERS)).result().orElse(List.of());
        modularChest$memberOffsets = new LinkedHashSet<>(members);
        super.loadSynchronizedData(tag);
    }

    @Override
    protected boolean canRefreshUpgrades() {
        return super.canRefreshUpgrades() && level.getBlockState(worldPosition).is(getBlockState().getBlock());
    }

    @Override
    public AABB getRenderBoundingBox() {
        AABB box = new AABB(worldPosition);
        for (BlockPos pos : StorageChestGroup.memberPositions(modularChest$self())) {
            box = box.minmax(new AABB(pos));
        }
        return box.inflate(1);
    }

    @Override
    public void clearContent() {
        if (StorageChestGroup.isGrouped(modularChest$self())) {
            StorageChestSlots.clearShareOfChest(modularChest$self());
        } else {
            super.clearContent();
        }
    }

    @Inject(method = "getMainPos", at = @At("HEAD"), cancellable = true, remap = false)
    private void modularChest$getMainPos(CallbackInfoReturnable<BlockPos> cir) {
        if (modularChest$rootOffset == null) return;
        BlockPos rootPos = StorageChestGroup.rootPos(modularChest$self());
        if (rootPos != null) cir.setReturnValue(rootPos);
    }

    @Inject(method = "dropSecondPartContents", at = @At("HEAD"), cancellable = true, remap = false)
    private void modularChest$keepContents(ChestBlock block, BlockPos dropPosition, CallbackInfo ci) {
        if (StorageChestGroup.hasLinks(modularChest$self())) ci.cancel();
    }

    @Inject(method = "setChanged", at = @At("TAIL"))
    private void modularChest$updateMembers(CallbackInfo ci) {
        if (!modularChest$memberOffsets.isEmpty()) StorageChestGroup.updateMembersFromRoot(modularChest$self());
    }

    @Inject(method = "toggleLock", at = @At("HEAD"), cancellable = true, remap = false)
    private void modularChest$toggleLock(CallbackInfo ci) {
        ChestBlockEntity root = StorageChestGroup.root(modularChest$self());
        if (root == modularChest$self()) return;
        root.toggleLock();
        ci.cancel();
    }

    @Inject(method = "toggleLockVisibility", at = @At("HEAD"), cancellable = true, remap = false)
    private void modularChest$toggleLockVisibility(CallbackInfo ci) {
        ChestBlockEntity root = StorageChestGroup.root(modularChest$self());
        if (root == modularChest$self()) return;
        root.toggleLockVisibility();
        ci.cancel();
    }

    @Inject(method = "toggleTierVisiblity", at = @At("HEAD"), cancellable = true, remap = false)
    private void modularChest$toggleTierVisiblity(CallbackInfo ci) {
        ChestBlockEntity root = StorageChestGroup.root(modularChest$self());
        if (root == modularChest$self()) return;
        root.toggleTierVisiblity();
        ci.cancel();
    }

    @Inject(method = "toggleUpgradesVisiblity", at = @At("HEAD"), cancellable = true, remap = false)
    private void modularChest$toggleUpgradesVisiblity(CallbackInfo ci) {
        ChestBlockEntity root = StorageChestGroup.root(modularChest$self());
        if (root == modularChest$self()) return;
        root.toggleUpgradesVisiblity();
        ci.cancel();
    }

    @Override
    public void recheckOpen() {
        if (modularChest$isGroupMenuOpen()) {
            level.scheduleTick(worldPosition, getBlockState().getBlock(), MODULAR_CHEST_LID_CHECK_DELAY);
        } else {
            super.recheckOpen();
        }
    }

    @Unique
    private boolean modularChest$isGroupMenuOpen() {
        if (level == null || modularChest$memberOffsets.isEmpty()) return false;
        for (Player player : level.players()) {
            if (!player.isSpectator() && modularChest$hasGroupMenuOpen(player)) return true;
        }
        return false;
    }

    @Unique
    private boolean modularChest$hasGroupMenuOpen(Player player) {
        if (player.containerMenu instanceof StorageContainerMenu menu) return menu.getStorageBlockEntity() == modularChest$self();
        return player.containerMenu instanceof StorageSettingsContainerMenu menu && menu.getBlockPosition().equals(worldPosition);
    }

    @Override
    public boolean isLinkedStorageCandidate() {
        return !StorageChestGroup.hasLinks(modularChest$self()) && super.isLinkedStorageCandidate();
    }

    @Override
    public Component getLinkedStorageLinkFailureMessage() {
        if (!StorageChestGroup.hasLinks(modularChest$self())) return super.getLinkedStorageLinkFailureMessage();
        return Component.translatable("message.modularchest.sophisticatedstorage.no_linking");
    }
}
