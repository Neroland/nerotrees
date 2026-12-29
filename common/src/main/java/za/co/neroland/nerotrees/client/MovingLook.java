package za.co.neroland.nerotrees.client;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.IntUnaryOperator;

import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
//? if >=26.1 {
import net.minecraft.client.renderer.block.ModelBlockRenderer;
//?} else {
/*import net.minecraft.client.renderer.texture.OverlayTexture;
*///?}
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Util;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import com.mojang.blaze3d.vertex.PoseStack;

import za.co.neroland.nerotrees.block.LivingBlock;
import za.co.neroland.nerotrees.block.StrandBlock;
import za.co.neroland.nerotrees.client.mesh.BlockMesh;
import za.co.neroland.nerotrees.client.mesh.Veil;
import za.co.neroland.nerotrees.compat.Tags;
import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.grow.Grower;
import za.co.neroland.nerotrees.grow.Part;
import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.grow.Voxel;
import za.co.neroland.nerotrees.heart.Dress;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.TreeData;
import za.co.neroland.nerotrees.move.FallRules;
import za.co.neroland.nerotrees.move.Gait;
import za.co.neroland.nerotrees.move.WalkWay;
import za.co.neroland.nerotrees.species.SpeciesCatalog;
import za.co.neroland.nerotrees.telemetry.NeroTreesTelemetry;

/**
 * How one tree looks that falls or walks: all its blocks as one mesh, made once in the background from the looks the blocks
 * have themselves, and what moves on it as on any other tree. Everything is around the middle of the Heart's floor.
 */
final class MovingLook {

    /** How a part of it is drawn. */
    enum Layer {
        SOLID, CUTOUT, TRANSLUCENT;

        RenderType type() {
            return switch (this) {
                case SOLID -> RenderTypes.solidMovingBlock();
                case CUTOUT -> RenderTypes.cutoutMovingBlock();
                case TRANSLUCENT -> RenderTypes.translucentMovingBlock();
            };
        }
    }

    /** A root starts to bend this far outside the trunk. */
    private static final double STIFF = 1.2;
    /** How thick the stem between the legs of a tree on legs is. */
    private static final double STEM = 1.5;
    /** So high wood still goes with the roots. */
    private static final int FOOT = 2;

    private final CompoundTag told;
    private final BlockPos from;
    final boolean walks;
    final boolean carries;
    private final int begins;
    private final WalkWay way;
    final int falls;
    final double lands;
    final double hinge;
    final int ticks;
    private final CompletableFuture<Map<Layer, BlockMesh>> making;
    private @Nullable Map<Layer, BlockMesh> made;
    /** The chests and signs on it. */
    final List<BlockEntity> load = new ArrayList<>();
    /** Its leaves that sway, and its face. */
    final @Nullable ClientTree sway;
    private double radius = 4;
    private int height = 8;

    MovingLook(ClientLevel level, CompoundTag told) {
        this.told = content(told);
        from = BlockPos.of(Tags.large(told, "from", 0));
        walks = Tags.number(told, "walks", 0) != 0;
        carries = Tags.number(told, "carries", 0) != 0;
        begins = Tags.number(told, "begins", 0);
        int[] bits = Tags.ints(told, "way");
        float[] points = new float[bits.length];
        for (int i = 0; i < bits.length; i++) {
            points[i] = Float.intBitsToFloat(bits[i]);
        }
        way = WalkWay.of(points);
        falls = Tags.number(told, "way", 0);
        lands = Tags.real(told, "lands", 90);
        hinge = Tags.real(told, "hinge", 0.5F);
        ticks = Math.max(1, Tags.number(told, "ticks", 20));
        int[] own = Tags.ints(told, "own");
        TreeData data = TreeData.load(Tags.part(told, "look"));
        Dress dress = Dress.of(data, SpeciesCatalog.client());
        Long2ObjectOpenHashMap<BlockState> carried = new Long2ObjectOpenHashMap<>();
        Tags.each(told, "load", one -> carry(level, one, carried));
        radius(own);
        for (long at : carried.keySet()) {
            BlockPos pos = BlockPos.of(at).subtract(from);
            radius = Math.max(radius, Math.hypot(pos.getX(), pos.getZ()) + 1);
            height = Math.max(height, pos.getY() + 1);
        }
        making = CompletableFuture.supplyAsync(() -> make(level, dress, data.shown, own, carried),
                Util.backgroundExecutor());
        sway = dress == null ? null : sway(level, data, dress, own);
    }

    private void radius(int[] own) {
        for (int cell : own) {
            radius = Math.max(radius, Math.hypot(Cells.x(cell), Cells.z(cell)) + 1);
            height = Math.max(height, Cells.y(cell) + 1);
        }
    }

    private @Nullable ClientTree sway(ClientLevel level, TreeData data, Dress dress, int[] own) {
        HeartBlockEntity heart = new HeartBlockEntity(from, dress.blocks().heart(true));
        heart.setLevel(level);
        // It only stands in for the tree; no Heart is there.
        HeartBlockEntity.seen().remove(heart);
        heart.take(data);
        return new ClientTree(heart, cell -> Arrays.binarySearch(own, cell) >= 0);
    }

    private void carry(ClientLevel level, CompoundTag one, Long2ObjectOpenHashMap<BlockState> carried) {
        int cell = Tags.number(one, "cell", 0);
        BlockState state = Block.stateById(Tags.number(one, "state", 0));
        BlockPos pos = from.offset(Cells.x(cell), Cells.y(cell), Cells.z(cell));
        carried.put(pos.asLong(), state);
        if (state.getBlock() instanceof EntityBlock block) {
            BlockEntity entity = block.newBlockEntity(pos, state);
            if (entity != null) {
                entity.setLevel(level);
                try {
                    read(entity, level, Tags.part(one, "block"));
                    load.add(entity);
                } catch (RuntimeException e) {
                    NeroTreesTelemetry.captureHandledException(e, "client", "carried");
                }
            }
        }
    }

    private static void read(BlockEntity entity, ClientLevel level, CompoundTag tag) {
        //? if >=1.21.6 {
        entity.loadWithComponents(net.minecraft.world.level.storage.TagValueInput.create(
                net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), tag));
        //?} else if >=1.20.5 {
        /*entity.loadWithComponents(tag, level.registryAccess());
        *///?} else {
        /*entity.load(tag);
        *///?}
    }

    /** What decides how it looks, without the parts that change on the way. */
    private static CompoundTag content(CompoundTag told) {
        CompoundTag out = told.copy();
        out.remove("age");
        out.remove("riders");
        return out;
    }

    boolean same(CompoundTag other) {
        return told.equals(content(other));
    }

    // The mesh. In the background.

    private Map<Layer, BlockMesh> make(ClientLevel level, @Nullable Dress dress, int shown, int[] own,
            Long2ObjectOpenHashMap<BlockState> blocks) {
        Int2IntMap legs = new Int2IntOpenHashMap();
        legs.defaultReturnValue(-1);
        double[] ends = new double[Gait.LEGS];
        double trunk = 1;
        float hip = 0;
        if (dress != null) {
            Plan plan = dress.plan(shown);
            for (int cell : own) {
                BlockState state = dress.state(plan, cell);
                // The roots of a tree that falls stay in the ground.
                if (state != null && (walks || Cells.y(cell) >= 0)) {
                    blocks.put(from.offset(Cells.x(cell), Cells.y(cell), Cells.z(cell)).asLong(), state);
                }
            }
            if (walks) {
                hip = Grower.hip(dress.body(), shown);
                trunk = hip > 0 ? STEM : trunk(plan, own) + STIFF;
                legs(plan, own, trunk, hip, legs, ends);
            }
        }
        Minecraft minecraft = Minecraft.getInstance();
        Pieces pieces = new Pieces(level, from, blocks);
        //? if >=1.21.11 {
        boolean leaves = minecraft.options.cutoutLeaves().get();
        //?} else {
        /*boolean leaves = Minecraft.useFancyGraphics();
        *///?}
        //? if >=26.1 {
        ModelBlockRenderer renderer = new ModelBlockRenderer(minecraft.options.ambientOcclusion().get(), true,
                minecraft.getBlockColors());
        var models = minecraft.getModelManager().getBlockStateModelSet();
        //?}
        Map<Layer, BlockMesh> out = new EnumMap<>(Layer.class);
        PoseStack pose = new PoseStack();
        Int2IntOpenHashMap veils = new Int2IntOpenHashMap();
        IntUnaryOperator thick = cell -> {
            BlockState state = blocks.get(from.offset(Cells.x(cell), Cells.y(cell), Cells.z(cell)).asLong());
            return state == null ? 0 : leaf(state) ? 1 : state.canOcclude() ? 2 : 0;
        };
        double stiff = trunk;
        float hips = hip;
        for (var entry : blocks.long2ObjectEntrySet()) {
            BlockState state = entry.getValue();
            BlockPos pos = BlockPos.of(entry.getLongKey());
            int x = pos.getX() - from.getX();
            int y = pos.getY() - from.getY();
            int z = pos.getZ() - from.getZ();
            boolean leaf = leaf(state);
            boolean open = !leaf || open(blocks, pos);
            if (state.getRenderShape() != RenderShape.MODEL) {
                continue;
            }
            int cell = Cells.at(x, y, z);
            int leg = legs.get(cell);
            pieces.apart(leg < 0 ? at -> false : at -> {
                int other = legs.get(Cells.at(BlockPos.getX(at) - from.getX(), BlockPos.getY(at) - from.getY(),
                        BlockPos.getZ(at) - from.getZ()));
                return other >= 0 && other != leg;
            });
            BlockMesh.Follows follows = hips > 0 ? (cx, cy, cz) -> (float) Gait.strides(cy, hips)
                    : (cx, cy, cz) -> (float) Gait.follows(Math.hypot(cx, cz), stiff, ends[leg]);
            //? if >=26.1 {
            boolean solid = ModelBlockRenderer.forceOpaque(leaves, state);
            // In the middle of a curtain one of its two crossed pictures is enough, the same one all the way down.
            int only = curtain(blocks, pos, state) ? Math.floorMod((x + z) >> 1, 2) : -1;
            int[] count = {0};
            renderer.tesselateBlock((qx, qy, qz, quad, instance) -> {
                boolean inner = false;
                if (only >= 0 && count[0]++ / 2 % 2 != only) {
                    return;
                }
                if (leaf) {
                    // Between leaves only what can be seen through the outermost ones.
                    BlockPos beside = pos.relative(quad.direction());
                    BlockState next = blocks.get(beside.asLong());
                    if (next != null && leaf(next) && (open || !open(blocks, beside))) {
                        return;
                    }
                    inner = next != null && leaf(next);
                }
                BlockMesh mesh = out.computeIfAbsent(solid ? Layer.SOLID : Layer.valueOf(quad.materialInfo().layer().name()),
                        layer -> new BlockMesh());
                mesh.leg(leg, follows);
                mesh.veil((inner ? BlockMesh.INNER : 0) | (leg >= 0 ? 0 : veils.computeIfAbsent(cell, at -> Veil.of(at, thick))));
                pose.pushPose();
                pose.translate(qx, qy, qz);
                mesh.putBakedQuad(pose.last(), quad, instance);
                pose.popPose();
            }, x - 0.5F, y, z - 0.5F, pieces, pos, state, models.get(state), state.getSeed(pos));
            //?} else {
            /*BlockMesh mesh = out.computeIfAbsent(layer(state, leaves), layer -> new BlockMesh());
            mesh.leg(leg, follows);
            int veil = leg >= 0 ? 0 : veils.computeIfAbsent(cell, at -> Veil.of(at, thick));
            int before = mesh.count();
            pose.pushPose();
            pose.translate(x - 0.5F, y, z - 0.5F);
            tesselate(minecraft, pieces, pos, state, pose, mesh);
            pose.popPose();
            mesh.sift(before, side -> {
                if (!leaf) {
                    return veil;
                }
                // Between leaves only what can be seen through the outermost ones.
                BlockPos beside = pos.relative(Direction.values()[side]);
                BlockState next = blocks.get(beside.asLong());
                boolean inner = next != null && leaf(next);
                return inner && (open || !open(blocks, beside)) ? -1 : (inner ? BlockMesh.INNER : 0) | veil;
            });
            *///?}
        }
        out.values().forEach(BlockMesh::trim);
        return out;
    }

    //? if <26.1 {
    /*private static Layer layer(BlockState state, boolean leaves) {
        if (net.minecraft.client.renderer.ItemBlockRenderTypes.getMovingBlockRenderType(state) == Layer.TRANSLUCENT.type()) {
            return Layer.TRANSLUCENT;
        }
        // Whatever has holes says that it does not cover what is behind it.
        return leaf(state) && !leaves || !leaf(state) && state.canOcclude() ? Layer.SOLID : Layer.CUTOUT;
    }
    *///?}

    //? if >=1.21.5 <26.1 {
    /*private static void tesselate(Minecraft minecraft, Pieces pieces, BlockPos pos, BlockState state, PoseStack pose,
            BlockMesh mesh) {
        var parts = minecraft.getBlockRenderer().getBlockModel(state)
                .collectParts(net.minecraft.util.RandomSource.create(state.getSeed(pos)));
        minecraft.getBlockRenderer().getModelRenderer().tesselateBlock(pieces, parts, state, pos, pose, mesh, true,
                OverlayTexture.NO_OVERLAY);
    }
    *///?} else if <1.21.5 {
    /*private static void tesselate(Minecraft minecraft, Pieces pieces, BlockPos pos, BlockState state, PoseStack pose,
            BlockMesh mesh) {
        minecraft.getBlockRenderer().getModelRenderer().tesselateBlock(pieces, minecraft.getBlockRenderer().getBlockModel(state),
                state, pos, pose, mesh, true, net.minecraft.util.RandomSource.create(), state.getSeed(pos),
                OverlayTexture.NO_OVERLAY);
    }
    *///?}

    private static boolean leaf(BlockState state) {
        return state.is(BlockTags.LEAVES) && !LivingBlock.woody(state);
    }

    /** Whether it is a strand with others, or leaves, on two sides at least. */
    private static boolean curtain(Long2ObjectOpenHashMap<BlockState> blocks, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof StrandBlock)) {
            return false;
        }
        int sides = 0;
        for (Direction way : Direction.Plane.HORIZONTAL) {
            BlockState beside = blocks.get(pos.relative(way).asLong());
            sides += beside != null && (leaf(beside) || beside.getBlock() instanceof StrandBlock) ? 1 : 0;
        }
        return sides >= 2;
    }

    /** Whether something can be seen of a block from outside. */
    private static boolean open(Long2ObjectOpenHashMap<BlockState> blocks, BlockPos pos) {
        for (Direction way : Direction.values()) {
            BlockState beside = blocks.get(pos.relative(way).asLong());
            if (beside == null || !beside.canOcclude() && !leaf(beside)) {
                return true;
            }
        }
        return false;
    }

    private static double trunk(Plan plan, int[] own) {
        double out = 1;
        for (int cell : own) {
            int voxel = plan.voxel(cell);
            if (Cells.y(cell) >= 3 && Cells.y(cell) <= 5 && voxel >= 0 && Voxel.part(voxel) == Part.LOG) {
                out = Math.max(out, Math.min(4, Math.hypot(Cells.x(cell), Cells.z(cell))));
            }
        }
        return out;
    }

    /** Every root outside the trunk is a leg, or a part of one; of a tree on legs, all wood under its hip but the stem. */
    private static void legs(Plan plan, int[] own, double trunk, float hip, Int2IntMap legs, double[] ends) {
        IntArrayList roots = new IntArrayList();
        for (int cell : own) {
            int voxel = plan.voxel(cell);
            if (voxel >= 0 && (hip > 0 ? Voxel.part(voxel).wooden() && Cells.y(cell) < hip * 0.6
                    : Voxel.part(voxel) == Part.ROOT) && Math.hypot(Cells.x(cell), Cells.z(cell)) > trunk) {
                roots.add(cell);
                legs.put(cell, Gait.LEGS);
            }
        }
        for (int start : roots) {
            if (legs.get(start) != Gait.LEGS) {
                continue;
            }
            IntArrayList all = new IntArrayList();
            ArrayDeque<Integer> open = new ArrayDeque<>();
            open.add(start);
            legs.put(start, -2);
            double x = 0;
            double z = 0;
            double end = 0;
            while (!open.isEmpty()) {
                int cell = open.poll();
                all.add(cell);
                x += Cells.x(cell);
                z += Cells.z(cell);
                end = Math.max(end, Math.hypot(Cells.x(cell), Cells.z(cell)));
                for (int side = 0; side < 27; side++) {
                    int next = Cells.move(cell, side % 3 - 1, side / 3 % 3 - 1, side / 9 - 1);
                    if (legs.get(next) == Gait.LEGS) {
                        legs.put(next, -2);
                        open.add(next);
                    }
                }
            }
            int leg = Gait.leg(x, z);
            ends[leg] = Math.max(ends[leg], end);
            for (int cell : all) {
                legs.put(cell, leg);
            }
        }
        foot(plan, own, hip > 0 ? trunk : trunk - 1.5, hip > 0 ? hip : FOOT, legs, ends);
    }

    /** The wood at the foot of the trunk goes with the root it is nearest to, or they would come apart. */
    private static void foot(Plan plan, int[] own, double trunk, double top, Int2IntMap legs,
            double[] ends) {
        IntOpenHashSet left = new IntOpenHashSet();
        ArrayDeque<Integer> open = new ArrayDeque<>();
        for (int cell : own) {
            int voxel = plan.voxel(cell);
            if (legs.get(cell) >= 0) {
                open.add(cell);
            } else if (voxel >= 0 && Voxel.part(voxel).wooden() && Cells.y(cell) <= top
                    && Math.hypot(Cells.x(cell), Cells.z(cell)) > trunk) {
                left.add(cell);
            }
        }
        while (!open.isEmpty()) {
            int cell = open.poll();
            for (int side = 0; side < 27; side++) {
                int next = Cells.move(cell, side % 3 - 1, side / 3 % 3 - 1, side / 9 - 1);
                if (left.remove(next)) {
                    int leg = legs.get(cell);
                    legs.put(next, leg);
                    ends[leg] = Math.max(ends[leg], Math.hypot(Cells.x(next), Cells.z(next)));
                    open.add(next);
                }
            }
        }
    }

    // On its way.

    void tick(ClientLevel level, long time) {
        if (sway != null) {
            sway.tick(level, time);
        }
    }

    /** Null until it has been made. */
    @Nullable Map<Layer, BlockMesh> mesh() {
        if (made == null && making.isDone()) {
            if (making.isCompletedExceptionally()) {
                made = Map.of();
                making.exceptionally(e -> {
                    NeroTreesTelemetry.captureHandledException(e, "client", "moving tree");
                    return Map.of();
                });
            } else {
                made = making.join();
            }
        }
        return made;
    }

    BlockPos from() {
        return from;
    }

    /** How long it is on its way; below 0 its blocks still stand. */
    double time(double clock) {
        return clock - begins;
    }

    double gone(double time) {
        return Gait.gone(time, way.length());
    }

    double high(double time) {
        return Gait.high(time, way.length());
    }

    double[] heads(double gone) {
        return way.heads(gone);
    }

    /** Whether there is something to see of it; its blocks may stand there for a moment too. */
    boolean seen(double time) {
        return walks ? time > -1 && time < Gait.total(way.length()) + 2 : time > -1;
    }

    /** From 0 to 1: how much of it has gone to pieces on the ground. */
    float broken(double time) {
        return walks ? 0 : (float) Math.max(0, Math.min(1, (time - ticks - 5) / (FallRules.LIES - 4)));
    }

    /** Where it is, for a tree that walks. */
    @Nullable Vec3 at(double clock) {
        if (!walks) {
            return null;
        }
        double time = time(clock);
        double gone = gone(time);
        double[] place = way.at(gone);
        return new Vec3(place[0] + 0.5, place[1] + high(time), place[2] + 0.5);
    }

    double radius() {
        return radius;
    }

    int height() {
        return height;
    }
}
