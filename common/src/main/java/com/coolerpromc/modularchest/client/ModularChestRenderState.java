package com.coolerpromc.modularchest.client;

import net.minecraft.client.renderer.blockentity.state.ChestRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.core.BlockPos;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class ModularChestRenderState extends ChestRenderState {
    public Set<BlockPos> relativeOffsets = Set.of();
    public Map<BlockPos, Integer> lightByOffset = new HashMap<>();
    public Map<BlockPos, ModelFeatureRenderer.CrumblingOverlay> breaking = new HashMap<>();
    public boolean vanilla;
}
