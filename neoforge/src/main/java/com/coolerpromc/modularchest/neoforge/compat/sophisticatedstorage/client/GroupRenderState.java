package com.coolerpromc.modularchest.neoforge.compat.sophisticatedstorage.client;

import com.coolerpromc.modularchest.client.ModularChestRenderer;
import com.coolerpromc.modularchest.neoforge.compat.sophisticatedstorage.StorageChestGroup;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LevelRenderer;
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
    private static @Nullable GroupRenderState current;

    public final Direction facing;
    public final Map<BlockPos, Integer> lightByOffset;
    public final Map<BlockPos, Integer> breakingByOffset;
    public final Vector3f latchOffset;
    public final int latchLight;
    private final PoseStack rootPose = new PoseStack();

    private GroupRenderState(Direction facing, Map<BlockPos, Integer> lightByOffset, Map<BlockPos, Integer> breakingByOffset, PoseStack poseStack) {
        Vec3 latchOffsetFacingSouth = ModularChestRenderer.mainLatchOffset(lightByOffset.keySet());
        this.facing = facing;
        this.lightByOffset = lightByOffset;
        this.breakingByOffset = breakingByOffset;
        this.latchOffset = latchOffsetFacingSouth.toVector3f().rotateY((float) Math.toRadians(-facing.toYRot()));
        this.latchLight = lightByOffset.getOrDefault(BlockPos.containing(latchOffsetFacingSouth), 0);
        rootPose.last().pose().set(poseStack.last().pose());
        rootPose.last().normal().set(poseStack.last().normal());
    }

    public static GroupRenderState of(List<ChestBlockEntity> members, PoseStack poseStack) {
        ChestBlockEntity root = members.getFirst();
        Direction facing = commonFacing(members);
        Rotation rotation = ModularChestRenderer.rotationToSouth(facing);
        Map<BlockPos, Integer> lightByOffset = new HashMap<>();
        Map<BlockPos, Integer> breakingByOffset = new HashMap<>();
        for (ChestBlockEntity member : members) {
            BlockPos pos = member.getBlockPos();
            BlockPos offset = pos.subtract(root.getBlockPos());
            lightByOffset.put(offset.rotate(rotation), LevelRenderer.getLightColor(root.getLevel(), pos));
            int breakProgress = ModularChestRenderer.breakProgress(pos);
            if (breakProgress >= 0) breakingByOffset.put(offset, breakProgress);
        }
        return new GroupRenderState(facing, Map.copyOf(lightByOffset), breakingByOffset, poseStack);
    }

    public static @Nullable GroupRenderState current() {
        return current;
    }

    public static void setCurrent(@Nullable GroupRenderState group) {
        current = group;
    }

    public static boolean isHidden(ChestBlockEntity chest) {
        return StorageChestGroup.hasLinks(chest) && StorageChestGroup.root(chest) != chest;
    }

    public void render(VertexConsumer vertexConsumer, float lidAngle, int color, ModularChestRenderer.Part part) {
        ModularChestRenderer.renderGroup(rootPose, vertexConsumer, lightByOffset, facing, lidAngle, color, part);
    }

    public void renderCracks(float lidAngle) {
        ModularChestRenderer.renderGroupCracks(rootPose, lightByOffset, breakingByOffset, facing, lidAngle);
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
}
