package com.coolerpromc.modularchest.neoforge.compat.sophisticatedstorage.mixin.client;

import com.coolerpromc.modularchest.client.ModularChestRenderer;
import com.coolerpromc.modularchest.neoforge.compat.sophisticatedstorage.client.GroupRenderState;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.p3pp3rf1y.sophisticatedstorage.client.render.ChestRenderer;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.p3pp3rf1y.sophisticatedstorage.client.render.ChestRenderer$ChestSubRenderer")
public abstract class ChestSubRendererMixin {
    @Unique
    private static final String SUBMIT_MODEL = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;IIILnet/minecraft/client/renderer/texture/TextureAtlasSprite;ILnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V";

    @WrapOperation(method = "submitBottomAndLid(Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/p3pp3rf1y/sophisticatedstorage/client/render/ChestRenderer$ChestRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/rendertype/RenderType;Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;I)V",
            at = @At(value = "INVOKE", target = SUBMIT_MODEL))
    private void modularChest$submitGroupBody(SubmitNodeCollector collector, Model<?> model, Object modelState, PoseStack poseStack,
                                              RenderType renderType, int light, int overlay, int color, TextureAtlasSprite sprite, int outlineColor,
                                              ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress, Operation<Void> original,
                                              @Local(argsOnly = true) ChestRenderer.ChestRenderState state) {
        GroupRenderState group = GroupRenderState.Holder.of(state).modularChest$getGroup();
        if (group == null) {
            original.call(collector, model, modelState, poseStack, renderType, light, overlay, color, sprite, outlineColor, breakProgress);
            return;
        }
        RenderType cutout = RenderTypes.entityCutoutCull(sprite.atlasLocation());
        modularChest$submitGroup(collector, group, cutout, sprite, state.open, color, ModularChestRenderer.Part.BODY);
    }

    @WrapOperation(method = "submitHiddenTier", at = @At(value = "INVOKE", target = SUBMIT_MODEL))
    private void modularChest$submitGroupHiddenTier(SubmitNodeCollector collector, Model<?> model, Object modelState, PoseStack poseStack,
                                                    RenderType renderType, int light, int overlay, int color, TextureAtlasSprite sprite, int outlineColor,
                                                    ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress, Operation<Void> original,
                                                    @Local(argsOnly = true) ChestRenderer.ChestRenderState state) {
        GroupRenderState group = GroupRenderState.Holder.of(state).modularChest$getGroup();
        if (group == null) {
            original.call(collector, model, modelState, poseStack, renderType, light, overlay, color, sprite, outlineColor, breakProgress);
            return;
        }
        modularChest$submitGroup(collector, group, renderType, sprite, state.open, color, ModularChestRenderer.Part.BODY);
    }

    @WrapOperation(method = "submitChestLock", at = @At(value = "INVOKE", target = SUBMIT_MODEL))
    private void modularChest$submitGroupLatch(SubmitNodeCollector collector, Model<?> model, Object modelState, PoseStack poseStack,
                                               RenderType renderType, int light, int overlay, int color, TextureAtlasSprite sprite, int outlineColor,
                                               ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress, Operation<Void> original,
                                               @Local(argsOnly = true) ChestRenderer.ChestRenderState state) {
        GroupRenderState group = GroupRenderState.Holder.of(state).modularChest$getGroup();
        if (group == null) {
            original.call(collector, model, modelState, poseStack, renderType, light, overlay, color, sprite, outlineColor, breakProgress);
            return;
        }
        RenderType cutout = RenderTypes.entityCutoutCull(sprite.atlasLocation());
        modularChest$submitGroup(collector, group, cutout, sprite, state.open, color, ModularChestRenderer.Part.LATCH);
    }

    @Unique
    private static void modularChest$submitGroup(SubmitNodeCollector collector, GroupRenderState group, RenderType renderType,
                                                 TextureAtlasSprite sprite, float open, int color, ModularChestRenderer.Part part) {
        ModularChestRenderer.submitGroup(group.rootPose, collector, renderType, sprite::wrap, group.lightByOffset, group.facing, open, color, part);
    }
}
