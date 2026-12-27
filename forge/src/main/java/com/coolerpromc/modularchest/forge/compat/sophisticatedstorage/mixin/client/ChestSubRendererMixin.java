package com.coolerpromc.modularchest.forge.compat.sophisticatedstorage.mixin.client;

import com.coolerpromc.modularchest.client.ModularChestRenderer;
import com.coolerpromc.modularchest.forge.compat.sophisticatedstorage.client.GroupRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.Material;
import net.p3pp3rf1y.sophisticatedstorage.client.StorageTextureManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Mixin(targets = "net.p3pp3rf1y.sophisticatedstorage.client.render.ChestRenderer$ChestSubRenderer", remap = false)
public abstract class ChestSubRendererMixin {
    @Unique
    private static final int MODULAR_CHEST_WHITE = 0xFFFFFFFF;
    @Unique
    private static final int MODULAR_CHEST_OPAQUE = 0xFF000000;
    @Unique
    private static final int MODULAR_CHEST_HALF_TRANSPARENT = 0x7FFFFFFF;

    @Shadow
    private Map<StorageTextureManager.ChestMaterial, Material> chestMaterials;
    @Shadow
    private Material tierMaterial;

    @Inject(method = "renderBottomAndLid(Lcom/mojang/blaze3d/vertex/PoseStack;FIILcom/mojang/blaze3d/vertex/VertexConsumer;)V", at = @At("HEAD"), cancellable = true)
    private void modularChest$renderGroupBody(PoseStack poseStack, float lidAngle, int packedLight, int packedOverlay, VertexConsumer consumer,
                                              CallbackInfo ci) {
        GroupRenderState group = GroupRenderState.current();
        if (group == null) return;
        group.render(consumer, lidAngle, MODULAR_CHEST_WHITE, ModularChestRenderer.Part.BODY);
        ci.cancel();
    }

    @Inject(method = "renderBottomAndLidWithTint", at = @At("HEAD"), cancellable = true)
    private void modularChest$renderGroupTint(PoseStack poseStack, MultiBufferSource buffers, float lidAngle, int packedLight, int packedOverlay,
                                              int tint, StorageTextureManager.ChestMaterial chestMaterial, CallbackInfo ci) {
        GroupRenderState group = GroupRenderState.current();
        if (group == null) return;
        VertexConsumer consumer = chestMaterials.get(chestMaterial).buffer(buffers, RenderType::entityCutout);
        group.render(consumer, lidAngle, MODULAR_CHEST_OPAQUE | tint, ModularChestRenderer.Part.BODY);
        ci.cancel();
    }

    @Inject(method = "renderHiddenTier", at = @At("HEAD"), cancellable = true)
    private void modularChest$renderGroupHiddenTier(PoseStack poseStack, MultiBufferSource buffers, int packedLight, int packedOverlay,
                                                    CallbackInfo ci) {
        GroupRenderState group = GroupRenderState.current();
        if (group == null) return;
        TextureAtlasSprite sprite = tierMaterial.sprite();
        if (buffers instanceof MultiBufferSource.BufferSource bufferSource) bufferSource.endBatch();
        VertexConsumer consumer = sprite.wrap(buffers.getBuffer(RenderType.entityTranslucent(sprite.atlasLocation())));
        group.render(consumer, 0, MODULAR_CHEST_HALF_TRANSPARENT, ModularChestRenderer.Part.BODY);
        ci.cancel();
    }

    @Inject(method = "renderChestLock", at = @At("HEAD"), cancellable = true)
    private void modularChest$renderGroupLatch(PoseStack poseStack, MultiBufferSource buffers, float lidAngle, int packedLight, int packedOverlay,
                                               CallbackInfo ci) {
        GroupRenderState group = GroupRenderState.current();
        if (group == null) return;
        VertexConsumer consumer = tierMaterial.buffer(buffers, RenderType::entityCutout);
        group.render(consumer, lidAngle, MODULAR_CHEST_WHITE, ModularChestRenderer.Part.LATCH);
        ci.cancel();
    }
}
