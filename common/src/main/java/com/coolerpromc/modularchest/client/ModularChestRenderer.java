package com.coolerpromc.modularchest.client;

import com.coolerpromc.modularchest.block.entity.ChestGroup;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.SheetedDecalTextureGenerator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.ChestRenderer;
import net.minecraft.client.renderer.blockentity.state.ChestRenderState;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.BlockDestructionProgress;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.UnaryOperator;

public class ModularChestRenderer extends ChestRenderer<ChestBlockEntity> {

    private static final Identifier CHEST_TEXTURE = Identifier.fromNamespaceAndPath("minecraft", "textures/entity/chest/normal.png");
    private static final Identifier CHRISTMAS_TEXTURE = Identifier.fromNamespaceAndPath("minecraft", "textures/entity/chest/christmas.png");

    private static final int BODY_TOP = 9;
    private static final int LID_TOP = 14;
    private static final int LOCK_BOTTOM = 7, LOCK_TOP = 11;

    private static final float HINGE_CLEARANCE = 1f / 64f;
    private static final float LID_INSET = 1f / 512f;
    private static final float LID_THICKNESS = (LID_TOP - BODY_TOP) / 16f;

    /** In texture pixels. Quads of different sizes share edges, and without a slight overlap the background shines through. */
    private static final float OVERLAP = 1f / 128f;

    private static final int BODY_V = 33, LID_BAND_V = 14;
    private static final int SIDE_U_FRONT = 14, SIDE_U_BACK = 14, SIDE_U_EAST = 28, SIDE_U_WEST = 0;
    private static final int SHADOW_U = 42 + 5;
    private static final int LID_TOP_U = 28, LID_TOP_V = 0;
    private static final int LID_UNDER_U = 14, LID_UNDER_V = 0;
    private static final int CAP_U = 28, CAP_V = 19;
    private static final int BOTTOM_U = 14, BOTTOM_V = 19;

    private record Profile(int[] lo, int[] hi, int tileStart, int tileLen) {}

    private static final Profile EDGE14 = new Profile(new int[] {0, 1}, new int[] {12, 13}, 2, 10);
    private static final Profile BODY_HEIGHT = new Profile(new int[] {0, 1}, new int[] {7, 8}, 2, 5);
    private static final Profile LID_HEIGHT = new Profile(new int[] {0, 1, 2, 3, 4}, new int[0], 0, 1);

    private static final int ALL_CELLS = -1;
    private static final int WHITE = -1;

    public enum Part { ALL, BODY, LATCH }

    private static final Direction[] HORIZONTAL = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};

    private static final Map<Set<BlockPos>, Mesh> MESH_CACHE = new ConcurrentHashMap<>();

    public ModularChestRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ModularChestRenderState createRenderState() {
        return new ModularChestRenderState();
    }

    @Override
    public int getViewDistance() {
        return 256;
    }

    public AABB computeFormationBox(ChestBlockEntity be) {
        BlockPos pos = be.getBlockPos();
        if (!be.hasLevel() || !be.getBlockState().is(Blocks.CHEST)) return new AABB(pos);
        ChestGroup group = ChestGroup.find(be);
        if (group.root() != be) return new AABB(pos);
        int minX = 0, minY = 0, minZ = 0, maxX = 0, maxY = 0, maxZ = 0;
        for (ChestBlockEntity member : group.members()) {
            BlockPos o = member.getBlockPos().subtract(pos);
            minX = Math.min(minX, o.getX());
            maxX = Math.max(maxX, o.getX());
            minY = Math.min(minY, o.getY());
            maxY = Math.max(maxY, o.getY());
            minZ = Math.min(minZ, o.getZ());
            maxZ = Math.max(maxZ, o.getZ());
        }
        return new AABB(
            pos.getX() + minX, pos.getY() + minY, pos.getZ() + minZ,
            pos.getX() + maxX + 1, pos.getY() + maxY + 1, pos.getZ() + maxZ + 1);
    }

    @Override
    public void extractRenderState(ChestBlockEntity be, ChestRenderState renderState, float partialTicks,
                                   Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        super.extractRenderState(be, renderState, partialTicks, cameraPosition, breakProgress);
        ModularChestRenderState state = (ModularChestRenderState) renderState;
        state.lightByOffset.clear();
        state.relativeOffsets = Set.of();
        state.breaking.clear();
        state.vanilla = true;
        if (state.breakProgress == null) {
            state.breakProgress = breakProgress(be.getBlockPos(), cameraPosition);
        }
        if (!be.hasLevel() || !be.getBlockState().is(Blocks.CHEST)) return;

        ChestGroup group = ChestGroup.find(be);
        if (group.members().size() == 1) return;
        state.vanilla = false;
        if (group.root() != be) return;

        state.facing = commonFacing(group);
        Rotation inverse = rotationToSouth(state.facing);
        for (ChestBlockEntity member : group.members()) {
            BlockPos pos = member.getBlockPos();
            BlockPos offset = pos.subtract(be.getBlockPos()).rotate(inverse);
            state.lightByOffset.put(offset, LevelRenderer.getLightCoords(be.getLevel(), pos));
            ModelFeatureRenderer.CrumblingOverlay breaking = breakProgress(pos, cameraPosition);
            if (breaking != null) state.breaking.put(offset, breaking);
        }
        state.relativeOffsets = Set.copyOf(state.lightByOffset.keySet());
        state.open = be.getOpenNess(partialTicks);
    }

    public static void submitGroup(PoseStack poseStack, SubmitNodeCollector snc, RenderType type, UnaryOperator<VertexConsumer> spriteWrapper,
                                   Map<BlockPos, Integer> lightByOffset, Direction facing, float lid, int color, Part part) {
        Mesh mesh = meshFor(lightByOffset.keySet());
        Lighting lighting = Lighting.of(mesh, lightByOffset, 0);
        float facingYRot = facingToYRot(facing);
        snc.submitCustomGeometry(poseStack, type, (basePose, vc) ->
            render(mesh, basePose, spriteWrapper.apply(vc), facingYRot, lid, lighting, ALL_CELLS, color, part));
    }

    public static void submitGroupCracks(PoseStack poseStack, SubmitNodeCollector snc, Map<BlockPos, Integer> lightByOffset,
                                         Map<BlockPos, ModelFeatureRenderer.CrumblingOverlay> breakingByOffset, Direction facing, float lid) {
        if (breakingByOffset.isEmpty()) return;
        Mesh mesh = meshFor(lightByOffset.keySet());
        Lighting lighting = Lighting.of(mesh, lightByOffset, 0);
        submitBreaking(poseStack, snc, mesh, lighting, breakingByOffset, facingToYRot(facing), lid);
    }

    public static Vec3 mainLatchOffset(Set<BlockPos> offsets) {
        Mesh mesh = meshFor(Set.copyOf(offsets));
        double centrePx = mesh.cells().stream().mapToInt(cell -> cell.getX() * 16 + 8).average().orElseThrow();
        Comparator<Latch> highestFirst = Comparator.comparing(Latch::y, Comparator.reverseOrder());
        Comparator<Latch> closestToCentre = Comparator.comparingDouble(latch -> Math.abs(latch.centrePx() - centrePx));
        Latch mainLatch = mesh.latches().stream().min(highestFirst.thenComparing(closestToCentre)).orElse(null);
        if (mainLatch == null) return Vec3.ZERO;
        return new Vec3((mainLatch.centrePx() - 8) / 16.0, mainLatch.y(), mainLatch.frontZ());
    }

    public static Rotation rotationToSouth(Direction facing) {
        return switch (facing) {
            case NORTH -> Rotation.CLOCKWISE_180;
            case EAST -> Rotation.CLOCKWISE_90;
            case WEST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }

    /** The direction most members face, so adding or breaking one chest does not turn the whole formation around. */
    private static Direction commonFacing(ChestGroup group) {
        int[] counts = new int[4];
        for (ChestBlockEntity member : group.members()) {
            counts[member.getBlockState().getValue(ChestBlock.FACING).get2DDataValue()]++;
        }
        Direction best = group.root().getBlockState().getValue(ChestBlock.FACING);
        for (Direction direction : HORIZONTAL) {
            if (counts[direction.get2DDataValue()] > counts[best.get2DDataValue()]) best = direction;
        }
        return best;
    }

    /** Vanilla passes no break progress to renderers that render off screen, so it has to be looked up here. */
    public static ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress(BlockPos pos, Vec3 camera) {
        SortedSet<BlockDestructionProgress> progress = Minecraft.getInstance().levelRenderer.destructionProgress.get(pos.asLong());
        if (progress == null || progress.isEmpty()) return null;
        PoseStack pose = new PoseStack();
        pose.translate(pos.getX() - camera.x(), pos.getY() - camera.y(), pos.getZ() - camera.z());
        return new ModelFeatureRenderer.CrumblingOverlay(progress.last().getProgress(), pose.last());
    }

    @Override
    public void submit(ChestRenderState renderState, PoseStack poseStack, SubmitNodeCollector snc, CameraRenderState camera) {
        ModularChestRenderState state = (ModularChestRenderState) renderState;
        if (state.vanilla) {
            super.submit(state, poseStack, snc, camera);
            return;
        }
        if (state.relativeOffsets.isEmpty()) return;

        final Set<BlockPos> offsets = state.relativeOffsets;
        final Mesh mesh = meshFor(offsets);
        final Lighting lighting = Lighting.of(mesh, state.lightByOffset, state.lightCoords);
        final float facingYRot = facingToYRot(state.facing);
        final float closed = 1f - state.open;
        final float lid = 1f - closed * closed * closed;
        final Identifier texture = state.material == ChestRenderState.ChestMaterialType.CHRISTMAS ? CHRISTMAS_TEXTURE : CHEST_TEXTURE;

        snc.submitCustomGeometry(poseStack, RenderTypes.entityCutoutCull(texture),
            (basePose, vc) -> render(mesh, basePose, vc, facingYRot, lid, lighting, ALL_CELLS, WHITE, Part.ALL));

        submitBreaking(poseStack, snc, mesh, lighting, state.breaking, facingYRot, lid);
    }

    private static void submitBreaking(PoseStack poseStack, SubmitNodeCollector snc, Mesh mesh, Lighting lighting,
                                       Map<BlockPos, ModelFeatureRenderer.CrumblingOverlay> breakingByOffset, float facingYRot, float lid) {
        breakingByOffset.forEach((offset, breaking) -> {
            int cell = mesh.cells().indexOf(offset);
            snc.submitCustomGeometry(poseStack, ModelBakery.DESTROY_TYPES.get(breaking.progress()), (basePose, vc) ->
                render(mesh, basePose, new SheetedDecalTextureGenerator(vc, breaking.cameraPose(), 1f), facingYRot, lid, lighting, cell, WHITE, Part.ALL));
        });
    }

    /** Draws the whole mesh, or only the part that belongs to one chest when {@code onlyCell} is not negative. */
    private static void render(Mesh mesh, PoseStack.Pose basePose, VertexConsumer vc, float facingYRot, float lid,
                               Lighting lighting, int onlyCell, int color, Part part) {
        boolean open = lid > 1f / 256f;
        basePose.translate(0.5f, 0f, 0.5f);
        basePose.rotate(Axis.YP.rotationDegrees(facingYRot));
        basePose.translate(-0.5f, 0f, -0.5f);

        PoseStack.Pose[] lidPoses = new PoseStack.Pose[mesh.lids().size()];
        for (int i = 0; i < lidPoses.length; i++) {
            Hinge hinge = mesh.lids().get(i);
            PoseStack.Pose pose = basePose.copy();
            // An open lid can swing into a taller chest or another lid. Making each lid a different hair smaller keeps
            // their faces out of the same plane, where they would flicker. A side that touches a taller chest grows into
            // it instead, so no gap shows there.
            float inset = open ? (1 + i % 4) * LID_INSET : 0f;
            float left = hinge.left() + (hinge.wallLeft() ? -inset : inset);
            float right = hinge.right() + (hinge.wallRight() ? inset : -inset);
            pose.translate(left, hinge.y(), hinge.z() + inset);
            pose.rotate(Axis.XP.rotationDegrees(-lid * 90f));
            pose.scale((right - left) / (hinge.right() - hinge.left()), 1f - inset / LID_THICKNESS, 1f - 2f * inset / hinge.depth());
            pose.translate(-hinge.left(), -hinge.y(), -hinge.z());
            lidPoses[i] = pose;
        }

        for (Quad quad : mesh.quads()) {
            if (quad.interior() && !open) continue;
            if (onlyCell >= 0 && quad.cell() != onlyCell) continue;
            if (part == Part.BODY && quad.latch() || part == Part.LATCH && !quad.latch()) continue;
            PoseStack.Pose pose = quad.lid() >= 0 ? lidPoses[quad.lid()] : basePose;
            float[] p = quad.pos(), uv = quad.uv();
            for (int k = 0; k < 4; k++) {
                float x = p[k * 3], y = p[k * 3 + 1], z = p[k * 3 + 2];
                vc.addVertex(pose, x, y, z)
                    .setUv(uv[k * 2], uv[k * 2 + 1])
                    .setColor(color)
                    .setLight(lighting.at(quad.cell(), x, y, z))
                    .setNormal(pose, quad.nx(), quad.ny(), quad.nz())
                    .setOverlay(OverlayTexture.NO_OVERLAY);
            }
        }
    }

    /**
     * Light for every point of a mesh. Two chests share the brighter light, like a vanilla double chest. Larger groups
     * blend the light of neighbouring chests, so there is no step in brightness where two chests meet.
     */
    private record Lighting(int uniform, List<BlockPos> cells, float @Nullable [][] block, float @Nullable [][] sky) {
        static Lighting of(Mesh mesh, Map<BlockPos, Integer> lightByCell, int fallback) {
            List<BlockPos> cells = mesh.cells();
            int[] lights = new int[cells.size()];
            boolean same = true;
            for (int i = 0; i < lights.length; i++) {
                lights[i] = lightByCell.getOrDefault(cells.get(i), fallback);
                same &= lights[i] == lights[0];
            }
            if (same) return new Lighting(lights[0], cells, null, null);
            if (lights.length == 2) return new Lighting(LightCoordsUtil.max(lights[0], lights[1]), cells, null, null);

            float[][] block = new float[lights.length][8], sky = new float[lights.length][8];
            for (int i = 0; i < lights.length; i++) {
                for (int corner = 0; corner < 8; corner++) {
                    int[] around = mesh.cornerCells()[i][corner];
                    for (int cell : around) {
                        block[i][corner] += (float) LightCoordsUtil.smoothBlock(lights[cell]) / around.length;
                        sky[i][corner] += (float) LightCoordsUtil.smoothSky(lights[cell]) / around.length;
                    }
                }
            }
            return new Lighting(0, cells, block, sky);
        }

        int at(int cell, float x, float y, float z) {
            if (block == null || sky == null) return uniform;
            BlockPos c = cells.get(cell);
            float fx = Math.clamp(x - c.getX(), 0f, 1f), fy = Math.clamp(y - c.getY(), 0f, 1f), fz = Math.clamp(z - c.getZ(), 0f, 1f);
            float b = 0f, s = 0f;
            for (int corner = 0; corner < 8; corner++) {
                float weight = ((corner & 1) != 0 ? fx : 1f - fx) * ((corner & 2) != 0 ? fy : 1f - fy) * ((corner & 4) != 0 ? fz : 1f - fz);
                b += block[cell][corner] * weight;
                s += sky[cell][corner] * weight;
            }
            return LightCoordsUtil.smoothPack(Math.round(b), Math.round(s));
        }
    }

    /** For each cell and each of its 8 corners, the cells that touch that corner. */
    private static int[][][] cornerCells(List<BlockPos> cells, Map<BlockPos, Integer> index) {
        int[][][] result = new int[cells.size()][8][];
        for (int i = 0; i < result.length; i++) {
            for (int corner = 0; corner < 8; corner++) {
                List<Integer> around = new ArrayList<>();
                for (int n = 0; n < 8; n++) {
                    Integer cell = index.get(cells.get(i).offset(
                        (corner & 1) - (n & 1), (corner >> 1 & 1) - (n >> 1 & 1), (corner >> 2 & 1) - (n >> 2 & 1)));
                    if (cell != null) around.add(cell);
                }
                result[i][corner] = around.stream().mapToInt(Integer::intValue).toArray();
            }
        }
        return result;
    }

    private static Mesh meshFor(Set<BlockPos> offsets) {
        Mesh mesh = MESH_CACHE.get(offsets);
        if (mesh == null) {
            if (MESH_CACHE.size() > 256) {
                MESH_CACHE.clear();
            }
            mesh = buildMesh(offsets);
            MESH_CACHE.put(offsets, mesh);
        }
        return mesh;
    }

    private record Quad(float[] pos, float[] uv, float nx, float ny, float nz, int cell, int lid, boolean interior, boolean latch) {}

    private record Hinge(float y, float z, float depth, float left, float right, boolean wallLeft, boolean wallRight) {}

    private record Mesh(List<BlockPos> cells, List<Hinge> lids, List<Quad> quads, int[][][] cornerCells, List<Latch> latches) {}

    private record Latch(int centrePx, int frontZ, int y) {}

    private enum Face { SOUTH, NORTH, EAST, WEST, UP, DOWN }

    private static final int INSET = 0, MERGED = 1, EXTEND = 2;

    private static Mesh buildMesh(Set<BlockPos> offsets) {
        List<BlockPos> cells = new ArrayList<>(offsets);
        Map<BlockPos, Integer> index = new HashMap<>();
        for (int i = 0; i < cells.size(); i++) {
            index.put(cells.get(i), i);
        }

        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, minY = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;
        for (BlockPos c : cells) {
            minX = Math.min(minX, c.getX());
            maxX = Math.max(maxX, c.getX());
            minY = Math.min(minY, c.getY());
            minZ = Math.min(minZ, c.getZ());
            maxZ = Math.max(maxZ, c.getZ());
        }
        Bounds bounds = new Bounds(minX, maxX, minY, minZ, maxZ);

        List<Quad> quads = new ArrayList<>();
        List<Hinge> hinges = new ArrayList<>();
        Map<BlockPos, Latch> latchByCell = new HashMap<>();

        buildLids(offsets, cells, index, bounds, quads, hinges, latchByCell);
        buildBodySides(offsets, cells, bounds, quads, latchByCell);
        buildBottoms(offsets, cells, bounds, quads);

        List<Latch> latches = latchByCell.values().stream().distinct().toList();
        return new Mesh(List.copyOf(cells), List.copyOf(hinges), List.copyOf(quads), cornerCells(cells, index), latches);
    }

    private record Bounds(int minX, int maxX, int minY, int minZ, int maxZ) {}

    private static boolean bandExposed(Set<BlockPos> s, BlockPos c, Direction d, boolean upper) {
        BlockPos n = c.relative(d);
        return upper ? (!s.contains(n) || !s.contains(n.above())) : !s.contains(n);
    }

    private static int sideState(Set<BlockPos> s, BlockPos n, Direction d, boolean upper) {
        boolean present = upper ? s.contains(n) && s.contains(n.above()) : s.contains(n);
        if (!present) return INSET;
        return bandExposed(s, n, d, upper) ? MERGED : EXTEND;
    }

    private static void buildBodySides(Set<BlockPos> s, List<BlockPos> cells, Bounds b, List<Quad> quads,
                                       Map<BlockPos, Latch> latchByCell) {
        for (Direction d : HORIZONTAL) {
            boolean alongX = d.getAxis() == Direction.Axis.Z;
            Map<Integer, Mask> masks = new TreeMap<>();
            for (int i = 0; i < cells.size(); i++) {
                BlockPos c = cells.get(i);
                for (boolean upper : new boolean[] {false, true}) {
                    if (upper && !s.contains(c.above())) continue;
                    if (!bandExposed(s, c, d, upper)) continue;
                    int ca = alongX ? c.getX() : c.getZ();
                    int loState = sideState(s, alongX ? c.west() : c.north(), d, upper);
                    int hiState = sideState(s, alongX ? c.east() : c.south(), d, upper);
                    int lo = 16 * ca + (loState == MERGED ? 0 : loState == EXTEND ? -1 : 1);
                    int hi = 16 * ca + (hiState == MERGED ? 16 : hiState == EXTEND ? 17 : 15);
                    int v0 = 16 * c.getY() + (upper ? BODY_TOP : 0);
                    int v1 = 16 * c.getY() + (upper ? 16 : BODY_TOP);
                    Mask m = masks.computeIfAbsent(sidePlane(c, d), k -> new Mask());
                    for (int a = lo; a < hi; a++) {
                        for (int v = v0; v < v1; v++) {
                            m.add(a, v, i);
                        }
                    }
                    for (int v = v0; v < v1; v++) {
                        if (loState == EXTEND) {
                            m.cont(lo - 1, v);
                        }
                        if (hiState == EXTEND) {
                            m.cont(hi, v);
                        }
                    }
                    for (int a = lo; a < hi; a++) {
                        if (upper && s.contains(c.relative(d))) {
                            m.cont(a, v0 - 1);
                        }

                        if (upper && s.contains(c.above().relative(d))) {
                            m.cont(a, v1);
                        }
                    }
                }
            }
            Face face = faceOf(d);
            int uSign = (d == Direction.SOUTH || d == Direction.WEST) ? 1 : -1;
            int minA = alongX ? b.minX() : b.minZ(), maxA = alongX ? b.maxX() : b.maxZ();
            Style style = new Style(sideU(d), BODY_V, uSign, 1, EDGE14, BODY_HEIGHT,
                uPhase(uSign, minA, maxA), 16 * b.minY() + 2, false);
            Shadow shadow = d != Direction.SOUTH ? Shadow.NONE : (a, v, cell) -> {
                Latch latch = latchByCell.get(cells.get(cell));
                if (latch == null || cells.get(cell).getZ() != latch.frontZ()) return -1;
                if (v >= 16 * latch.y() + BODY_TOP) return -1;
                int rel = a - (latch.centrePx() - 2);
                return rel >= 0 && rel < 4 ? SHADOW_U + rel : -1;
            };
            for (Map.Entry<Integer, Mask> e : masks.entrySet()) {
                emitMask(quads, e.getValue(), style, face, e.getKey(), -1, false, shadow);
            }
        }
    }

    private static int sidePlane(BlockPos c, Direction d) {
        return switch (d) {
            case SOUTH -> 16 * c.getZ() + 15;
            case NORTH -> 16 * c.getZ() + 1;
            case EAST -> 16 * c.getX() + 15;
            default -> 16 * c.getX() + 1;
        };
    }

    private static int sideU(Direction d) {
        return switch (d) {
            case SOUTH -> SIDE_U_FRONT;
            case NORTH -> SIDE_U_BACK;
            case EAST -> SIDE_U_EAST;
            default -> SIDE_U_WEST;
        };
    }

    private static Face faceOf(Direction d) {
        return switch (d) {
            case SOUTH -> Face.SOUTH;
            case NORTH -> Face.NORTH;
            case EAST -> Face.EAST;
            case WEST -> Face.WEST;
            case UP -> Face.UP;
            default -> Face.DOWN;
        };
    }

    private static int uPhase(int sign, int minCell, int maxCell) {
        return sign > 0 ? 16 * minCell + 3 : -(16 * maxCell + 12);
    }

    /** True when the pixel column at (x, z) is inside the chests of layer y that also have a chest in layer {@code otherY}. */
    private static boolean filled(Set<BlockPos> s, int x, int y, int z, int otherY) {
        int cx = Math.floorDiv(x, 16), cz = Math.floorDiv(z, 16);
        if (!inBoth(s, cx, y, cz, otherY)) return false;
        int px = Math.floorMod(x, 16), pz = Math.floorMod(z, 16);
        int dx = px == 0 ? -1 : px == 15 ? 1 : 0, dz = pz == 0 ? -1 : pz == 15 ? 1 : 0;
        return (dx == 0 || inBoth(s, cx + dx, y, cz, otherY))
            && (dz == 0 || inBoth(s, cx, y, cz + dz, otherY))
            && (dx == 0 || dz == 0 || inBoth(s, cx + dx, y, cz + dz, otherY));
    }

    private static boolean inBoth(Set<BlockPos> s, int x, int y, int z, int otherY) {
        return s.contains(new BlockPos(x, y, z)) && (otherY == y || s.contains(new BlockPos(x, otherY, z)));
    }

    /**
     * Adds the horizontal surface of a chest that has no chest at {@code otherY}. It reaches one pixel into neighbours
     * that do have one, up to their wall.
     */
    private static void addSurface(Set<BlockPos> s, BlockPos c, int otherY, int cell, Mask m, Set<Long> claimed) {
        int y = c.getY(), minX = 16 * c.getX(), minZ = 16 * c.getZ();
        for (int x = minX - 1; x <= minX + 16; x++) {
            for (int z = minZ - 1; z <= minZ + 16; z++) {
                boolean own = x >= minX && x < minX + 16 && z >= minZ && z < minZ + 16;
                if (!own && !inBoth(s, Math.floorDiv(x, 16), y, Math.floorDiv(z, 16), otherY)) continue;
                if (!filled(s, x, y, z, y) || filled(s, x, y, z, otherY)) continue;
                if (m.has(x, z) || !claimed.add(Mask.key(x, z))) continue;
                m.add(x, z, cell);
            }
        }
    }

    /** Marks where a surface runs into a wall, so it gets no border there. */
    private static void continueIntoWalls(Set<BlockPos> s, int y, int otherY, Mask m) {
        for (long key : m.owner.keySet()) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    int x = Mask.a(key) + dx, z = Mask.b(key) + dz;
                    if (!m.has(x, z) && filled(s, x, y, z, otherY)) {
                        m.cont(x, z);
                    }
                }
            }
        }
    }

    private static void buildLids(Set<BlockPos> s, List<BlockPos> cells, Map<BlockPos, Integer> index, Bounds b,
                                  List<Quad> quads, List<Hinge> hinges, Map<BlockPos, Latch> latchByCell) {
        Set<BlockPos> remaining = new HashSet<>();
        for (BlockPos c : cells) {
            if (!s.contains(c.above())) {
                remaining.add(c);
            }
        }
        List<BlockPos> order = new ArrayList<>(remaining);
        order.sort((p, q) -> Long.compare(p.asLong(), q.asLong()));
        Map<Integer, Set<Long>> claimedByLayer = new HashMap<>();

        for (BlockPos seed : order) {
            if (!remaining.remove(seed)) continue;
            Set<BlockPos> comp = new HashSet<>();
            ArrayDeque<BlockPos> queue = new ArrayDeque<>();
            queue.add(seed);
            while (!queue.isEmpty()) {
                BlockPos c = queue.removeFirst();
                comp.add(c);
                for (Direction d : HORIZONTAL) {
                    if (remaining.remove(c.relative(d))) {
                        queue.addLast(c.relative(d));
                    }
                }
            }
            int lidIndex = hinges.size();
            int y = seed.getY();

            Mask m = new Mask();
            Set<Long> claimed = claimedByLayer.computeIfAbsent(y, k -> new HashSet<>());
            for (BlockPos c : comp) {
                addSurface(s, c, y + 1, index.get(c), m, claimed);
            }
            continueIntoWalls(s, y, y + 1, m);

            int backZ = Integer.MAX_VALUE, frontEdge = Integer.MIN_VALUE, leftEdge = Integer.MAX_VALUE, rightEdge = Integer.MIN_VALUE;
            for (long key : m.owner.keySet()) {
                leftEdge = Math.min(leftEdge, Mask.a(key));
                rightEdge = Math.max(rightEdge, Mask.a(key) + 1);
                backZ = Math.min(backZ, Mask.b(key));
                frontEdge = Math.max(frontEdge, Mask.b(key) + 1);
            }
            boolean againstWall = Math.floorMod(backZ, 16) == 15;
            float hingeZ = backZ / 16f + (againstWall ? HINGE_CLEARANCE : 0f);
            boolean wallLeft = false, wallRight = false;
            for (long key : m.owner.keySet()) {
                wallLeft |= Mask.a(key) == leftEdge && m.isCont(leftEdge - 1, Mask.b(key));
                wallRight |= Mask.a(key) == rightEdge - 1 && m.isCont(rightEdge, Mask.b(key));
            }
            hinges.add(new Hinge((16 * y + BODY_TOP) / 16f, hingeZ, (frontEdge - backZ) / 16f,
                leftEdge / 16f, rightEdge / 16f, wallLeft, wallRight));

            Latch latch = null;
            int frontZ = Integer.MIN_VALUE;
            for (BlockPos c : comp) {
                if (!s.contains(c.south())) {
                    frontZ = Math.max(frontZ, c.getZ());
                }
            }
            if (frontZ != Integer.MIN_VALUE) {
                List<Integer> xs = new ArrayList<>();
                for (BlockPos c : comp) {
                    if (c.getZ() == frontZ && !s.contains(c.south())) {
                        xs.add(c.getX());
                    }
                }
                Collections.sort(xs);
                latch = new Latch(centreOfLongestRunPx(xs), frontZ, y);
                for (BlockPos c : comp) {
                    latchByCell.put(c, latch);
                }
            }

            Style flat = new Style(0, 0, 1, 1, EDGE14, EDGE14,
                uPhase(1, b.minX(), b.maxX()), uPhase(1, b.minZ(), b.maxZ()), true);
            emitMask(quads, m, flat.at(LID_TOP_U, LID_TOP_V), Face.UP, 16 * y + LID_TOP, lidIndex, false, Shadow.NONE);
            emitMask(quads, m, flat.at(LID_UNDER_U, LID_UNDER_V), Face.DOWN, 16 * y + BODY_TOP, lidIndex, false, Shadow.NONE);
            emitMask(quads, m, flat.at(CAP_U, CAP_V), Face.UP, 16 * y + BODY_TOP, -1, true, Shadow.NONE);
            buildLidBands(m, b, y, lidIndex, latch, quads);
            if (latch != null) {
                buildLatch(latch, index, cells, quads, lidIndex);
            }
        }
    }

    private static void buildLidBands(Mask top, Bounds b, int y, int lidIndex, @Nullable Latch latch, List<Quad> quads) {
        int v0 = 16 * y + BODY_TOP, v1 = 16 * y + LID_TOP;
        for (Direction d : HORIZONTAL) {
            boolean alongX = d.getAxis() == Direction.Axis.Z;
            int dx = d.getStepX(), dz = d.getStepZ();
            Map<Integer, Mask> lines = new TreeMap<>();
            Map<Integer, Mask> hiddenLines = new TreeMap<>();
            for (Map.Entry<Long, Integer> e : top.owner.entrySet()) {
                int x = Mask.a(e.getKey()), z = Mask.b(e.getKey());
                if (top.has(x + dx, z + dz)) continue;
                int plane = alongX ? (dz > 0 ? z + 1 : z) : (dx > 0 ? x + 1 : x);
                int along = alongX ? x : z;
                if (top.isCont(x + dx, z + dz)) {
                    // Behind a taller chest's wall while closed, but it can swing into view when the lid opens.
                    Mask hidden = hiddenLines.computeIfAbsent(plane, k -> new Mask());
                    for (int v = v0; v < v1; v++) {
                        hidden.add(along, v, e.getValue());
                    }
                    continue;
                }
                Mask line = lines.computeIfAbsent(plane, k -> new Mask());
                for (int v = v0; v < v1; v++) {
                    line.add(along, v, e.getValue());
                }

                for (int step = -1; step <= 1; step += 2) {
                    int qx = alongX ? x + step : x, qz = alongX ? z : z + step;
                    boolean outline = !top.has(qx + dx, qz + dz) && !top.isCont(qx + dx, qz + dz);
                    if ((top.has(qx, qz) && !outline) || top.isCont(qx, qz)) {
                        for (int v = v0; v < v1; v++) {
                            line.cont(along + step, v);
                        }
                    }
                }
            }
            int uSign = (d == Direction.SOUTH || d == Direction.WEST) ? 1 : -1;
            int minA = alongX ? b.minX() : b.minZ(), maxA = alongX ? b.maxX() : b.maxZ();
            Style style = new Style(sideU(d), LID_BAND_V, uSign, 1, EDGE14, LID_HEIGHT,
                uPhase(uSign, minA, maxA), 0, false);
            for (Map.Entry<Integer, Mask> e : lines.entrySet()) {
                int plane = e.getKey();
                Shadow shadow = Shadow.NONE;
                if (d == Direction.SOUTH && latch != null && plane == 16 * latch.frontZ() + 15) {
                    shadow = (a, v, cell) -> {
                        int rel = a - (latch.centrePx() - 2);
                        return rel >= 0 && rel < 4 ? SHADOW_U + rel : -1;
                    };
                }
                emitMask(quads, e.getValue(), style, faceOf(d), plane, lidIndex, false, shadow);
            }
            for (Map.Entry<Integer, Mask> e : hiddenLines.entrySet()) {
                emitMask(quads, e.getValue(), style, faceOf(d), e.getKey(), lidIndex, true, Shadow.NONE);
            }
        }
    }

    private static void buildLatch(Latch latch, Map<BlockPos, Integer> index, List<BlockPos> cells,
                                   List<Quad> quads, int lidIndex) {
        int x0 = latch.centrePx() - 1, x1 = latch.centrePx() + 1;
        int y0 = 16 * latch.y() + LOCK_BOTTOM, y1 = 16 * latch.y() + LOCK_TOP;
        int z0 = 16 * latch.frontZ() + 15, z1 = 16 * latch.frontZ() + 16;
        int cell = 0;
        float best = Float.MAX_VALUE;
        for (BlockPos c : cells) {
            if (c.getY() != latch.y() || c.getZ() != latch.frontZ()) continue;
            float dist = Math.abs(c.getX() * 16 + 8 - latch.centrePx());
            if (dist < best) {
                best = dist;
                cell = index.get(c);
            }
        }

        addQuad(quads, Face.SOUTH, z1, x0, x1, y0, y1, 4, 6, 1, 5, cell, lidIndex, false, true);
        addQuad(quads, Face.NORTH, z0, x0, x1, y0, y1, 3, 1, 1, 5, cell, lidIndex, false, true);
        addQuad(quads, Face.EAST, x1, z0, z1, y0, y1, 4, 3, 1, 5, cell, lidIndex, false, true);
        addQuad(quads, Face.WEST, x0, z0, z1, y0, y1, 0, 1, 1, 5, cell, lidIndex, false, true);
        addQuad(quads, Face.UP, y1, x0, x1, z0, z1, 1, 3, 0, 1, cell, lidIndex, false, true);
        addQuad(quads, Face.DOWN, y0, x0, x1, z0, z1, 3, 5, 0, 1, cell, lidIndex, false, true);
    }

    private static int centreOfLongestRunPx(List<Integer> sortedXs) {
        int bestStart = sortedXs.getFirst(), bestEnd = bestStart;
        int runStart = bestStart, previous = bestStart;
        for (int i = 1; i <= sortedXs.size(); i++) {
            boolean runEnded = i == sortedXs.size() || sortedXs.get(i) != previous + 1;
            if (runEnded) {
                if (previous - runStart > bestEnd - bestStart) {
                    bestStart = runStart;
                    bestEnd = previous;
                }
                if (i < sortedXs.size()) {
                    runStart = sortedXs.get(i);
                }
            }
            if (i < sortedXs.size()) {
                previous = sortedXs.get(i);
            }
        }
        return 8 * (bestStart + bestEnd + 1);
    }

    private static void buildBottoms(Set<BlockPos> s, List<BlockPos> cells, Bounds b, List<Quad> quads) {
        Map<Integer, Mask> planes = new TreeMap<>();
        Map<Integer, Set<Long>> claimedByLayer = new HashMap<>();
        for (int i = 0; i < cells.size(); i++) {
            BlockPos c = cells.get(i);
            if (s.contains(c.below())) continue;
            addSurface(s, c, c.getY() - 1, i, planes.computeIfAbsent(c.getY(), k -> new Mask()),
                claimedByLayer.computeIfAbsent(c.getY(), k -> new HashSet<>()));
        }
        planes.forEach((y, m) -> continueIntoWalls(s, y, y - 1, m));
        Style style = new Style(BOTTOM_U, BOTTOM_V, 1, 1, EDGE14, EDGE14,
            uPhase(1, b.minX(), b.maxX()), uPhase(1, b.minZ(), b.maxZ()), true);
        for (Map.Entry<Integer, Mask> e : planes.entrySet()) {
            emitMask(quads, e.getValue(), style, Face.DOWN, 16 * e.getKey(), -1, false, Shadow.NONE);
        }
    }

    private static final class Mask {
        final Map<Long, Integer> owner = new HashMap<>();
        final Set<Long> cont = new HashSet<>();

        static long key(int a, int b) {
            return ((long) a << 32) | (b & 0xffffffffL);
        }

        static int a(long key) {
            return (int) (key >> 32);
        }

        static int b(long key) {
            return (int) key;
        }

        void add(int a, int b, int cell) {
            owner.putIfAbsent(key(a, b), cell);
        }

        void cont(int a, int b) {
            cont.add(key(a, b));
        }

        boolean has(int a, int b) {
            return owner.containsKey(key(a, b));
        }

        boolean isCont(int a, int b) {
            return !has(a, b) && cont.contains(key(a, b));
        }

        boolean isOut(int a, int b) {
            return !has(a, b) && !cont.contains(key(a, b));
        }
    }

    private record Style(int u0, int v0, int uSign, int vSign, Profile uProfile, Profile vProfile,
                         int uPhase, int vPhase, boolean flat) {
        Style at(int u, int v) {
            return new Style(u, v, uSign, vSign, uProfile, vProfile, uPhase, vPhase, flat);
        }
    }

    private interface Shadow {
        Shadow NONE = (a, v, cell) -> -1;
        int u(int a, int b, int cell);
    }

    private static int texel(int p, int q, boolean outLo, boolean outHi, int g, int phase, Profile pr) {
        if (outLo && p < pr.lo().length) return pr.lo()[p];
        if (outHi && q < pr.hi().length) return pr.hi()[pr.hi().length - 1 - q];
        return pr.tileStart() + Math.floorMod(g - phase, pr.tileLen());
    }

    /** The border of a flat surface is two pixels wide; this finds the second pixel where the outline turns inwards. */
    private static boolean atInnerCorner(Mask m, int a, int b) {
        for (int da = -1; da <= 1; da += 2) {
            for (int db = -1; db <= 1; db += 2) {
                if (m.isOut(a + da, b + db)) return false;
            }
        }
        for (int da = -2; da <= 2; da += 4) {
            for (int db = -2; db <= 2; db += 4) {
                if (m.isOut(a + da, b + db) && !m.isOut(a + da, b) && !m.isOut(a, b + db)) return true;
            }
        }
        return false;
    }

    private record SegKey(int a0, int a1, int ua0, int ua1, int cell) {}

    private static final class Open {
        final SegKey key;
        final int b0;
        int lastB, vFirst, vLast;

        Open(SegKey key, int b, int tv) {
            this.key = key;
            this.b0 = b;
            this.lastB = b;
            this.vFirst = tv;
            this.vLast = tv;
        }
    }

    private static void emitMask(List<Quad> out, Mask m, Style st, Face face, int plane, int lid, boolean interior,
                                 Shadow shadow) {
        if (m.owner.isEmpty()) return;
        TreeMap<Integer, List<Integer>> rows = new TreeMap<>();
        Map<Integer, List<Integer>> cols = new HashMap<>();
        for (long k : m.owner.keySet()) {
            rows.computeIfAbsent(Mask.b(k), x -> new ArrayList<>()).add(Mask.a(k));
            cols.computeIfAbsent(Mask.a(k), x -> new ArrayList<>()).add(Mask.b(k));
        }
        Map<Long, Integer> texU = new HashMap<>(), texV = new HashMap<>();
        Set<Long> rim = new HashSet<>();

        for (Map.Entry<Integer, List<Integer>> e : rows.entrySet()) {
            int bb = e.getKey();
            List<Integer> as = e.getValue();
            Collections.sort(as);
            forEachRun(as, (s, t) -> {
                boolean outS = m.isOut(s - 1, bb), outT = m.isOut(t + 1, bb);
                for (int a = s; a <= t; a++) {
                    boolean fwd = st.uSign() > 0;
                    int p = fwd ? a - s : t - a, q = fwd ? t - a : a - s;
                    boolean outLo = fwd ? outS : outT, outHi = fwd ? outT : outS;
                    long key = Mask.key(a, bb);
                    texU.put(key, st.u0() + texel(p, q, outLo, outHi, st.uSign() * a, st.uPhase(), st.uProfile()));
                    if ((outLo && p == 0) || (outHi && q == 0)) {
                        rim.add(key);
                    }
                }
            });
        }
        for (Map.Entry<Integer, List<Integer>> e : cols.entrySet()) {
            int aa = e.getKey();
            List<Integer> bs = e.getValue();
            Collections.sort(bs);
            forEachRun(bs, (s, t) -> {
                boolean outS = m.isOut(aa, s - 1), outT = m.isOut(aa, t + 1);
                for (int bb = s; bb <= t; bb++) {
                    boolean fwd = st.vSign() > 0;
                    int p = fwd ? bb - s : t - bb, q = fwd ? t - bb : bb - s;
                    boolean outLo = fwd ? outS : outT, outHi = fwd ? outT : outS;
                    long key = Mask.key(aa, bb);
                    texV.put(key, st.v0() + texel(p, q, outLo, outHi, st.vSign() * bb, st.vPhase(), st.vProfile()));
                    if ((outLo && p == 0) || (outHi && q == 0)) {
                        rim.add(key);
                    }
                }
            });
        }

        for (long key : m.owner.keySet()) {
            if (rim.contains(key)) continue;
            int a = Mask.a(key), bb = Mask.b(key);
            corner:
            for (int da = -1; da <= 1; da += 2) {
                for (int db = -1; db <= 1; db += 2) {
                    if (!st.flat() && db > 0) continue;
                    if (m.isOut(a + da, bb + db) && m.has(a + da, bb) && m.has(a, bb + db)) {
                        texV.put(key, st.v0() + st.vProfile().lo()[0]);
                        break corner;
                    }
                }
            }
            if (st.flat() && atInnerCorner(m, a, bb)) {
                texV.put(key, st.v0() + st.vProfile().lo()[1]);
            }
            int shadowU = shadow.u(a, bb, m.owner.get(key));
            if (shadowU >= 0) {
                texU.put(key, shadowU);
            }
        }

        Map<SegKey, Open> open = new HashMap<>();
        for (Map.Entry<Integer, List<Integer>> e : rows.entrySet()) {
            int bb = e.getKey();
            List<Integer> as = e.getValue();
            Map<SegKey, Open> next = new HashMap<>();
            int i = 0;
            while (i < as.size()) {
                int a0 = as.get(i);
                long k0 = Mask.key(a0, bb);
                int cell = m.owner.get(k0), tv = texV.get(k0);
                int j = i;
                while (j + 1 < as.size()) {
                    int a = as.get(j), an = as.get(j + 1);
                    long k = Mask.key(a, bb), kn = Mask.key(an, bb);
                    if (an != a + 1 || m.owner.get(kn) != cell || !texV.get(kn).equals(tv)
                        || texU.get(kn) != texU.get(k) + st.uSign()) break;
                    j++;
                }
                int a1 = as.get(j) + 1;
                int tu0 = texU.get(k0), tu1 = texU.get(Mask.key(a1 - 1, bb));
                int ua0 = st.uSign() > 0 ? tu0 : tu0 + 1;
                int ua1 = st.uSign() > 0 ? tu1 + 1 : tu1;
                SegKey key = new SegKey(a0, a1, ua0, ua1, cell);
                Open o = open.remove(key);
                if (o != null && o.lastB == bb - 1 && tv == o.vLast + st.vSign()) {
                    o.lastB = bb;
                    o.vLast = tv;
                } else {
                    if (o != null) {
                        flush(out, o, st, face, plane, lid, interior);
                    }
                    o = new Open(key, bb, tv);
                }
                next.put(key, o);
                i = j + 1;
            }
            for (Open o : open.values()) {
                flush(out, o, st, face, plane, lid, interior);
            }
            open = next;
        }
        for (Open o : open.values()) {
            flush(out, o, st, face, plane, lid, interior);
        }
    }

    private interface RunConsumer {
        void run(int start, int end);
    }

    private static void forEachRun(List<Integer> sorted, RunConsumer consumer) {
        int start = sorted.getFirst(), prev = start;
        for (int i = 1; i < sorted.size(); i++) {
            int x = sorted.get(i);
            if (x != prev + 1) {
                consumer.run(start, prev);
                start = x;
            }
            prev = x;
        }
        consumer.run(start, prev);
    }

    private static void flush(List<Quad> out, Open o, Style st, Face face, int plane, int lid, boolean interior) {
        int vb0 = st.vSign() > 0 ? o.vFirst : o.vFirst + 1;
        int vb1 = st.vSign() > 0 ? o.vLast + 1 : o.vLast;
        addQuad(out, face, plane, o.key.a0() - OVERLAP, o.key.a1() + OVERLAP, o.b0 - OVERLAP, o.lastB + 1 + OVERLAP,
            o.key.ua0(), o.key.ua1(), vb0, vb1, o.key.cell(), lid, interior, false);
    }

    private static void addQuad(List<Quad> out, Face face, float plane, float a0, float a1, float b0, float b1,
                                float ua0, float ua1, float vb0, float vb1, int cell, int lid, boolean interior, boolean latch) {
        float[][] corners = {{a0, b0}, {a1, b0}, {a1, b1}, {a0, b1}};
        float[][] uvs = {{ua0, vb0}, {ua1, vb0}, {ua1, vb1}, {ua0, vb1}};
        float nx = 0, ny = 0, nz = 0;
        switch (face) {
            case SOUTH -> nz = 1;
            case NORTH -> nz = -1;
            case EAST -> nx = 1;
            case WEST -> nx = -1;
            case UP -> ny = 1;
            case DOWN -> ny = -1;
        }
        float[][] p = new float[4][];
        for (int k = 0; k < 4; k++) {
            float a = corners[k][0] / 16f, bb = corners[k][1] / 16f, pl = plane / 16f;
            p[k] = switch (face) {
                case SOUTH, NORTH -> new float[] {a, bb, pl};
                case EAST, WEST -> new float[] {pl, bb, a};
                default -> new float[] {a, pl, bb};
            };
        }
        float e1x = p[1][0] - p[0][0], e1y = p[1][1] - p[0][1], e1z = p[1][2] - p[0][2];
        float e2x = p[2][0] - p[0][0], e2y = p[2][1] - p[0][1], e2z = p[2][2] - p[0][2];
        float cx = e1y * e2z - e1z * e2y, cy = e1z * e2x - e1x * e2z, cz = e1x * e2y - e1y * e2x;
        int[] order = (cx * nx + cy * ny + cz * nz) >= 0 ? new int[] {0, 1, 2, 3} : new int[] {0, 3, 2, 1};
        float[] pos = new float[12], uv = new float[8];
        for (int k = 0; k < 4; k++) {
            int o = order[k];
            pos[k * 3] = p[o][0];
            pos[k * 3 + 1] = p[o][1];
            pos[k * 3 + 2] = p[o][2];
            // Stay just inside the texels, so rounding never picks up the neighbouring one.
            uv[k * 2] = (uvs[o][0] + Math.signum((ua0 + ua1) / 2f - uvs[o][0]) * OVERLAP) / 64f;
            uv[k * 2 + 1] = (uvs[o][1] + Math.signum((vb0 + vb1) / 2f - uvs[o][1]) * OVERLAP) / 64f;
        }
        out.add(new Quad(pos, uv, nx, ny, nz, cell, lid, interior, latch));
    }

    private static float facingToYRot(Direction dir) {
        return switch (dir) {
            case SOUTH -> 0f;
            case WEST -> -90f;
            case NORTH -> 180f;
            case EAST -> 90f;
            default -> 0f;
        };
    }

    @Override
    public boolean shouldRender(ChestBlockEntity blockEntity, Vec3 cameraPosition) {
        if (!blockEntity.hasLevel() || !blockEntity.getBlockState().is(Blocks.CHEST)) return true;
        return ChestGroup.find(blockEntity).root() == blockEntity
                && computeFormationBox(blockEntity).distanceToSqr(cameraPosition) <= getViewDistance() * getViewDistance();
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
