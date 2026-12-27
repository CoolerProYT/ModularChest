package com.coolerpromc.modularchest.neoforge.compat.sophisticatedstorage.client;

import com.coolerpromc.modularchest.client.ModularChestRenderer;
import com.coolerpromc.modularchest.neoforge.compat.sophisticatedstorage.StorageChestGroup;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.Vec3;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlock;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class GroupRenderState {
    public static final GroupRenderState HIDDEN = new GroupRenderState(Direction.SOUTH, Map.of(), Map.of(), Vec3.ZERO);

    public final Direction facing;
    public final Map<BlockPos, Integer> lightByOffset;
    public final Map<BlockPos, ModelFeatureRenderer.CrumblingOverlay> breakingByOffset;
    public final Vector3f latchOffset;
    public final int latchLight;
    public PoseStack rootPose = new PoseStack();

    private GroupRenderState(Direction facing, Map<BlockPos, Integer> lightByOffset,
                             Map<BlockPos, ModelFeatureRenderer.CrumblingOverlay> breakingByOffset, Vec3 latchOffsetFacingSouth) {
        this.facing = facing;
        this.lightByOffset = lightByOffset;
        this.breakingByOffset = breakingByOffset;
        this.latchOffset = latchOffsetFacingSouth.toVector3f().rotateY((float) Math.toRadians(-facing.toYRot()));
        this.latchLight = lightByOffset.getOrDefault(BlockPos.containing(latchOffsetFacingSouth), 0);
    }

    public static @Nullable GroupRenderState of(ChestBlockEntity chest, Vec3 cameraPosition) {
        if (chest.getLevel() == null || !StorageChestGroup.hasLinks(chest)) return null;
        if (StorageChestGroup.root(chest) != chest) return HIDDEN;
        List<ChestBlockEntity> members = StorageChestGroup.members(chest);
        if (members.size() == 1) return null;

        Direction facing = commonFacing(members);
        Rotation rotation = ModularChestRenderer.rotationToSouth(facing);
        Map<BlockPos, Integer> lightByOffset = new HashMap<>();
        Map<BlockPos, ModelFeatureRenderer.CrumblingOverlay> breakingByOffset = new HashMap<>();
        for (ChestBlockEntity member : members) {
            BlockPos pos = member.getBlockPos();
            BlockPos offset = pos.subtract(chest.getBlockPos()).rotate(rotation);
            lightByOffset.put(offset, LevelRenderer.getLightCoords(chest.getLevel(), pos));
            ModelFeatureRenderer.CrumblingOverlay breaking = ModularChestRenderer.breakProgress(pos, cameraPosition);
            if (breaking != null) breakingByOffset.put(offset, breaking);
        }
        Vec3 latchOffset = ModularChestRenderer.mainLatchOffset(lightByOffset.keySet());
        return new GroupRenderState(facing, Map.copyOf(lightByOffset), breakingByOffset, latchOffset);
    }

    private static Direction commonFacing(List<ChestBlockEntity> members) {
        int[] counts = new int[4];
        for (ChestBlockEntity member : members) {
            counts[member.getBlockState().getValue(ChestBlock.FACING).get2DDataValue()]++;
        }
        Direction best = members.getFirst().getBlockState().getValue(ChestBlock.FACING);
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            if (counts[direction.get2DDataValue()] > counts[best.get2DDataValue()]) best = direction;
        }
        return best;
    }

    public interface Holder {
        @Nullable GroupRenderState modularChest$getGroup();

        void modularChest$setGroup(@Nullable GroupRenderState group);

        static Holder of(Object renderState) {
            return (Holder) renderState;
        }
    }
}
