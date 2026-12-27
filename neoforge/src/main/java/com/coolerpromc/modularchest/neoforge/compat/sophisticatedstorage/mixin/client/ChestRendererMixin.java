package com.coolerpromc.modularchest.neoforge.compat.sophisticatedstorage.mixin.client;

import com.coolerpromc.modularchest.client.ModularChestRenderer;
import com.coolerpromc.modularchest.neoforge.compat.sophisticatedstorage.StorageChestGroup;
import com.coolerpromc.modularchest.neoforge.compat.sophisticatedstorage.client.GroupRenderState;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.client.render.ChestRenderer;
import net.p3pp3rf1y.sophisticatedstorage.client.render.StorageRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChestRenderer.class)
public abstract class ChestRendererMixin extends StorageRenderer<ChestBlockEntity, ChestRenderer.ChestRenderState> {
    protected ChestRendererMixin(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Inject(method = "extractRenderState(Lnet/p3pp3rf1y/sophisticatedstorage/block/ChestBlockEntity;Lnet/p3pp3rf1y/sophisticatedstorage/client/render/ChestRenderer$ChestRenderState;FLnet/minecraft/world/phys/Vec3;Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V",
            at = @At("TAIL"))
    private void modularChest$extractGroup(ChestBlockEntity chest, ChestRenderer.ChestRenderState state, float partialTicks,
                                           Vec3 cameraPosition, ModelFeatureRenderer.CrumblingOverlay breakProgress, CallbackInfo ci) {
        GroupRenderState group = GroupRenderState.of(chest, cameraPosition);
        GroupRenderState.Holder.of(state).modularChest$setGroup(group);
        if (group == null || group == GroupRenderState.HIDDEN) return;
        state.facing = group.facing;
        state.lightCoords = group.latchLight;
        state.breakProgress = null;
    }

    @WrapMethod(method = "submit(Lnet/p3pp3rf1y/sophisticatedstorage/client/render/ChestRenderer$ChestRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V")
    private void modularChest$submitGroup(ChestRenderer.ChestRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                                          CameraRenderState camera, Operation<Void> original) {
        GroupRenderState group = GroupRenderState.Holder.of(state).modularChest$getGroup();
        if (group == GroupRenderState.HIDDEN) return;
        if (group == null) {
            original.call(state, poseStack, collector, camera);
            return;
        }
        group.rootPose = new PoseStack();
        group.rootPose.last().set(poseStack.last());
        poseStack.pushPose();
        poseStack.translate(group.latchOffset.x(), group.latchOffset.y(), group.latchOffset.z());
        original.call(state, poseStack, collector, camera);
        poseStack.popPose();
        ModularChestRenderer.submitGroupCracks(group.rootPose, collector, group.lightByOffset, group.breakingByOffset, group.facing, state.open);
    }

    @Override
    public AABB getRenderBoundingBox(ChestBlockEntity chest) {
        AABB box = new AABB(chest.getBlockPos());
        for (BlockPos pos : StorageChestGroup.memberPositions(chest)) {
            box = box.minmax(new AABB(pos));
        }
        return box.inflate(1);
    }

    @Override
    public boolean shouldRender(ChestBlockEntity chest, Vec3 cameraPosition) {
        if (!StorageChestGroup.hasLinks(chest)) return super.shouldRender(chest, cameraPosition);
        return getRenderBoundingBox(chest).distanceToSqr(cameraPosition) <= getViewDistance() * getViewDistance();
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
