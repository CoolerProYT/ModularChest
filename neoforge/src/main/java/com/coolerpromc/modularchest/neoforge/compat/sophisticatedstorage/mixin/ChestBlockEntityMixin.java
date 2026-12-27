package com.coolerpromc.modularchest.neoforge.compat.sophisticatedstorage.mixin;

import com.coolerpromc.modularchest.neoforge.compat.sophisticatedstorage.StorageChestGroup;
import com.coolerpromc.modularchest.neoforge.compat.sophisticatedstorage.StorageChestLinks;
import com.coolerpromc.modularchest.neoforge.compat.sophisticatedstorage.StorageChestSplitter;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlock;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.WoodStorageBlockEntity;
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
    @Unique
    private boolean modularChest$chunkUnloading;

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
    protected void saveSynchronizedData(ValueOutput output) {
        super.saveSynchronizedData(output);
        if (modularChest$rootOffset != null) output.store(MODULAR_CHEST_ROOT, BlockPos.CODEC, modularChest$rootOffset);
        if (modularChest$memberOffsets.isEmpty()) return;
        output.store(MODULAR_CHEST_MEMBERS, BlockPos.CODEC.listOf(), List.copyOf(modularChest$memberOffsets));
    }

    @Override
    public void loadSynchronizedData(ValueInput input) {
        modularChest$rootOffset = input.read(MODULAR_CHEST_ROOT, BlockPos.CODEC).orElse(null);
        modularChest$memberOffsets = new LinkedHashSet<>(input.read(MODULAR_CHEST_MEMBERS, BlockPos.CODEC.listOf()).orElse(List.of()));
        super.loadSynchronizedData(input);
    }

    @Inject(method = "getMainPos", at = @At("HEAD"), cancellable = true)
    private void modularChest$getMainPos(CallbackInfoReturnable<BlockPos> cir) {
        if (modularChest$rootOffset == null) return;
        BlockPos rootPos = StorageChestGroup.rootPos(modularChest$self());
        if (rootPos != null) cir.setReturnValue(rootPos);
    }

    @Inject(method = "dropSecondPartContents", at = @At("HEAD"), cancellable = true)
    private void modularChest$keepContents(ChestBlock block, BlockPos dropPosition, CallbackInfo ci) {
        if (StorageChestGroup.hasLinks(modularChest$self())) ci.cancel();
    }

    @Inject(method = "preRemoveSideEffects", at = @At("HEAD"))
    private void modularChest$removeFromGroup(BlockPos pos, BlockState state, CallbackInfo ci) {
        StorageChestSplitter.removeAndDropLeftovers(modularChest$self());
    }

    @Override
    public void onChunkUnloaded() {
        modularChest$chunkUnloading = true;
        super.onChunkUnloaded();
    }

    @Override
    public void setRemoved() {
        if (modularChest$wasReplacedByCommand()) StorageChestSplitter.removeAndDeleteLeftovers(modularChest$self());
        super.setRemoved();
    }

    @Unique
    private boolean modularChest$wasReplacedByCommand() {
        if (modularChest$chunkUnloading || !(level instanceof ServerLevel)) return false;
        if (!StorageChestGroup.hasLinks(modularChest$self())) return false;
        return !level.getBlockState(worldPosition).is(getBlockState().getBlock());
    }

    @Inject(method = "setChanged", at = @At("TAIL"))
    private void modularChest$updateMembers(CallbackInfo ci) {
        if (!modularChest$memberOffsets.isEmpty()) StorageChestGroup.updateMembersFromRoot(modularChest$self());
    }

    @Inject(method = "toggleLock", at = @At("HEAD"), cancellable = true)
    private void modularChest$toggleLock(CallbackInfo ci) {
        ChestBlockEntity root = StorageChestGroup.root(modularChest$self());
        if (root == modularChest$self()) return;
        root.toggleLock();
        ci.cancel();
    }

    @Inject(method = "toggleLockVisibility", at = @At("HEAD"), cancellable = true)
    private void modularChest$toggleLockVisibility(CallbackInfo ci) {
        ChestBlockEntity root = StorageChestGroup.root(modularChest$self());
        if (root == modularChest$self()) return;
        root.toggleLockVisibility();
        ci.cancel();
    }

    @Inject(method = "toggleTierVisiblity", at = @At("HEAD"), cancellable = true)
    private void modularChest$toggleTierVisiblity(CallbackInfo ci) {
        ChestBlockEntity root = StorageChestGroup.root(modularChest$self());
        if (root == modularChest$self()) return;
        root.toggleTierVisiblity();
        ci.cancel();
    }

    @Inject(method = "toggleUpgradesVisiblity", at = @At("HEAD"), cancellable = true)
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
            if (!player.isSpectator() && getOpenersCounter().isOwnContainer(player)) return true;
        }
        return false;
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
