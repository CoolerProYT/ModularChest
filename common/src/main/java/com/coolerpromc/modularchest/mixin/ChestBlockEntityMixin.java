package com.coolerpromc.modularchest.mixin;

import com.coolerpromc.modularchest.block.entity.ChestGroup;
import com.coolerpromc.modularchest.block.entity.ChestLinks;
import com.coolerpromc.modularchest.menu.ModularChestMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChestBlockEntity.class)
public abstract class ChestBlockEntityMixin extends RandomizableContainerBlockEntity implements ChestLinks {
    @Unique
    private static final String MODULAR_CHEST_MASK = "modularchest:separated";
    @Unique
    private int modularChest$mask;
    @Unique
    private ChestGroup modularChest$group;

    protected ChestBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public ChestGroup modularChest$getGroup() {
        return modularChest$group;
    }

    @Override
    public void modularChest$setGroup(ChestGroup group) {
        modularChest$group = group;
    }

    @Override
    public int modularChest$getMask() {
        return modularChest$mask;
    }

    @Override
    public void modularChest$setMask(int mask) {
        if (modularChest$mask == mask) return;
        modularChest$mask = mask;
        ChestGroup.invalidate(level);
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void modularChest$save(ValueOutput output, CallbackInfo ci) {
        if (modularChest$mask != 0) output.putInt(MODULAR_CHEST_MASK, modularChest$mask);
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void modularChest$load(ValueInput input, CallbackInfo ci) {
        int mask = input.getIntOr(MODULAR_CHEST_MASK, 0);
        if (mask != modularChest$mask) {
            modularChest$mask = mask;
            ChestGroup.invalidate(level);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        if (getBlockState().is(Blocks.CHEST)) tag.putInt(MODULAR_CHEST_MASK, modularChest$mask);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        if (!getBlockState().is(Blocks.CHEST)) return super.getUpdatePacket();
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        if (getBlockState().is(Blocks.CHEST)) ChestGroup.invalidate(level);
    }

    @Override
    public void setBlockState(BlockState state) {
        // The left/right type decides which chest of a pair comes first, so a cached group is stale after it changes.
        if (state != getBlockState() && state.is(Blocks.CHEST)) ChestGroup.invalidate(level);
        super.setBlockState(state);
    }

    @Override
    public void setRemoved() {
        if (getBlockState().is(Blocks.CHEST)) ChestGroup.invalidate(level);
        modularChest$group = null;
        super.setRemoved();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (state.is(Blocks.CHEST) && level instanceof ServerLevel) {
            ChestGroup.redistribute((ChestBlockEntity) (Object) this);
        }
        super.preRemoveSideEffects(pos, state);
    }

    @Inject(method = "recheckOpen", at = @At("HEAD"), cancellable = true)
    private void modularChest$recheck(CallbackInfo ci) {
        if (!getBlockState().is(Blocks.CHEST) || !(level instanceof ServerLevel server)) return;
        for (var player : server.players()) {
            if (player.containerMenu instanceof ModularChestMenu menu && menu.getContainer() instanceof ChestGroup group && group.root() == (Object) this && !player.isSpectator()) {
                ci.cancel();
                return;
            }
        }
    }
}
