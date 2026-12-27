package com.coolerpromc.modularchest.forge.compat.sophisticatedstorage.mixin.client;

import com.coolerpromc.modularchest.forge.compat.sophisticatedstorage.StorageChestGroup;
import com.coolerpromc.modularchest.forge.compat.sophisticatedstorage.client.GroupRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.client.render.ChestRenderer;
import net.p3pp3rf1y.sophisticatedstorage.client.render.StorageRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChestRenderer.class)
public abstract class ChestRendererMixin extends StorageRenderer<ChestBlockEntity> {
    @Unique
    private static final String RENDER = "render(Lnet/p3pp3rf1y/sophisticatedstorage/block/ChestBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IIZ)V";

    @Shadow(remap = false)
    public abstract void render(ChestBlockEntity chest, float partialTick, PoseStack poseStack, MultiBufferSource buffers,
                                int packedLight, int packedOverlay, boolean forceClosed);

    @Inject(method = RENDER, at = @At("HEAD"), cancellable = true, remap = false)
    private void modularChest$renderGroup(ChestBlockEntity chest, float partialTick, PoseStack poseStack, MultiBufferSource buffers,
                                          int packedLight, int packedOverlay, boolean forceClosed, CallbackInfo ci) {
        if (GroupRenderState.current() != null) return;
        if (GroupRenderState.isHidden(chest)) {
            ci.cancel();
            return;
        }
        if (chest.getLevel() == null || !StorageChestGroup.isGrouped(chest)) return;

        GroupRenderState group = GroupRenderState.of(StorageChestGroup.members(chest), poseStack);
        boolean rootIsBreaking = group.breakingByOffset.containsKey(BlockPos.ZERO);
        MultiBufferSource chestBuffers = rootIsBreaking ? Minecraft.getInstance().renderBuffers().bufferSource() : buffers;
        poseStack.pushPose();
        poseStack.translate(group.latchOffset.x(), group.latchOffset.y(), group.latchOffset.z());
        GroupRenderState.setCurrent(group);
        try {
            render(chest, partialTick, poseStack, chestBuffers, group.latchLight, packedOverlay, forceClosed);
        } finally {
            GroupRenderState.setCurrent(null);
            poseStack.popPose();
        }
        group.renderCracks(modularChest$lidAngle(chest, partialTick, forceClosed));
        ci.cancel();
    }

    @Unique
    private static float modularChest$lidAngle(ChestBlockEntity chest, float partialTick, boolean forceClosed) {
        float closed = forceClosed ? 1f : 1f - chest.getOpenNess(partialTick);
        return 1f - closed * closed * closed;
    }

    @ModifyVariable(method = RENDER, at = @At("STORE"), ordinal = 0, remap = false)
    private Direction modularChest$useGroupFacing(Direction facing) {
        GroupRenderState group = GroupRenderState.current();
        return group == null ? facing : group.facing;
    }

    @Override
    public boolean shouldRender(ChestBlockEntity chest, Vec3 cameraPosition) {
        if (!StorageChestGroup.hasLinks(chest)) return super.shouldRender(chest, cameraPosition);
        return chest.getRenderBoundingBox().distanceToSqr(cameraPosition) <= getViewDistance() * getViewDistance();
    }

    @Override
    public boolean shouldRenderOffScreen(ChestBlockEntity chest) {
        return true;
    }
}
