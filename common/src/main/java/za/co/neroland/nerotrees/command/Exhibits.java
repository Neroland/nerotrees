package za.co.neroland.nerotrees.command;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.GlowItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.gift.Gifts;
import za.co.neroland.nerotrees.grow.Part;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.grow.Voxel;
import za.co.neroland.nerotrees.heart.Diary;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.TreeData;
import za.co.neroland.nerotrees.knot.Whisper;
import za.co.neroland.nerotrees.knot.WhisperKnotBlock;
import za.co.neroland.nerotrees.move.Walking;
import za.co.neroland.nerotrees.registry.content.RingContent;
import za.co.neroland.nerotrees.wake.Waking;

/** Trees and things for show, for the gallery and the demo world. Nothing here belongs to anybody. */
public final class Exhibits {

    private static final int DAY = 24_000;
    /** How far below its text an invisible armour stand stands. */
    private static final double NAME = 2.475;
    private static final int OAK_HIGH = 9;

    private Exhibits() {
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(NeroTreesCommon.MOD_ID, path);
    }

    /** A tree that stays as old as it is and where it is, with ripe gifts if it is old enough to bear some. */
    public static @Nullable HeartBlockEntity tree(ServerLevel level, BlockPos pos, GalleryLayout.Tree of) {
        TreeData data = TreeData.at(id(of.species()), of.seed(), of.stage());
        of.grafts().forEach(graft -> data.grafts.add(id(graft)));
        still(data);
        HeartBlockEntity tree = Groves.place(level, pos, data, true);
        if (tree != null && of.stage().ordinal() >= Stage.MATURE.ordinal()) {
            Gifts gifts = new Gifts();
            tree.feel();
            gifts.thinks(tree, 0);
            for (int day = 0; day < 4; day++) {
                gifts.thinks(tree, DAY);
            }
        }
        return tree;
    }

    private static void still(TreeData data) {
        data.more.putInt(Walking.STAYS, 1);
        data.more.putInt(TreeData.STILL, 1);
        data.water = 100;
    }

    /** Two Whisper Knots on the side of the trunk that looks {@code side}, or nothing when there is no place for them. */
    public static void knots(ServerLevel level, HeartBlockEntity tree, Direction side) {
        var plan = tree.plan();
        if (plan == null) {
            return;
        }
        for (int cell : plan.order()) {
            BlockPos at = tree.posOf(cell).relative(side);
            if (Voxel.part(plan.voxel(cell)) != Part.LOG || Voxel.limb(plan.voxel(cell)) != 0
                    || at.getY() <= tree.getBlockPos().getY()) {
                continue;
            }
            BlockState knot = RingContent.WHISPER_KNOT.get().defaultBlockState().setValue(BlockStateProperties.FACING, side);
            if (level.getBlockState(at).isAir() && level.getBlockState(at.above()).isAir()
                    && knot.canSurvive(level, at) && knot.canSurvive(level, at.above())) {
                level.setBlockAndUpdate(at, knot.setValue(WhisperKnotBlock.WHISPER, Whisper.ELDER));
                level.setBlockAndUpdate(at.above(), knot.setValue(WhisperKnotBlock.WHISPER, Whisper.RIPE));
                return;
            }
        }
    }

    /** An ordinary large oak, counted from the block its trunk starts in. */
    public static Map<BlockPos, BlockState> oak() {
        Map<BlockPos, BlockState> logs = new LinkedHashMap<>();
        for (int y = 0; y < OAK_HIGH; y++) {
            logs.put(new BlockPos(0, y, 0), Blocks.OAK_LOG.defaultBlockState());
        }
        Map<BlockPos, BlockState> out = new LinkedHashMap<>(logs);
        for (BlockPos pos : BlockPos.betweenClosed(-4, 4, -4, 4, OAK_HIGH + 2, 4)) {
            double up = (pos.getY() - 7.4) / 3.6;
            double out2 = (pos.getX() * pos.getX() + pos.getZ() * pos.getZ()) / 17.0;
            if (up * up + out2 <= 1 && !out.containsKey(pos)) {
                int far = 7;
                for (BlockPos log : logs.keySet()) {
                    far = Math.min(far, log.distManhattan(pos));
                }
                if (far < 7) {
                    out.put(pos.immutable(), Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.DISTANCE, far));
                }
            }
        }
        return out;
    }

    /** Puts up an ordinary oak and wakes it. */
    public static @Nullable HeartBlockEntity wokenOak(ServerLevel level, BlockPos foot, Direction way) {
        oak().forEach((at, state) -> level.setBlock(foot.offset(at), state,
                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
        if (Waking.wake(level, foot, null, way) != null) {
            return null;
        }
        HeartBlockEntity tree = Groves.heartAt(level, foot.below());
        if (tree != null) {
            TreeData data = tree.data();
            still(data);
            // Old enough for a face.
            data.stage = Stage.ELDER;
            data.age = Math.max(data.age, Stage.ELDER.day());
            data.diary.add(Diary.Event.BLOOM, tree.data().day(), "");
            tree.take(data);
        }
        return tree;
    }

    /** The state of one of our blocks with some of its properties set, such as {@code ripe=true,facing=north}. */
    public static BlockState state(String block, String properties) {
        BlockState state = BuiltInRegistries.BLOCK.getOptional(id(block)).orElse(Blocks.AIR).defaultBlockState();
        for (String one : properties.isEmpty() ? new String[0] : properties.split(",")) {
            int is = one.indexOf('=');
            Property<?> property = state.getBlock().getStateDefinition().getProperty(one.substring(0, is));
            if (property != null) {
                state = with(state, property, one.substring(is + 1));
            }
        }
        return state;
    }

    private static <T extends Comparable<T>> BlockState with(BlockState state, Property<T> property, String value) {
        Optional<T> found = property.getValue(value);
        return found.isPresent() ? state.setValue(property, found.get()) : state;
    }

    public static ItemStack item(String path) {
        return new ItemStack(BuiltInRegistries.ITEM.getOptional(id(path)).orElse(Items.AIR));
    }

    /** An item in a frame that nobody can take it out of. */
    static void frame(ServerLevel level, BlockPos pos, Direction front, String item, String tag) {
        GlowItemFrame frame = new GlowItemFrame(level, pos, front);
        frame.setItem(item(item), false);
        protect(frame);
        frame.addTag(tag);
        level.addFreshEntity(frame);
    }

    /** A line of text in the air at {@code pos}. */
    static void label(ServerLevel level, BlockPos pos, Component text, String tag) {
        ArmorStand stand = new ArmorStand(level, pos.getX() + 0.5, pos.getY() - NAME, pos.getZ() + 0.5);
        stand.setCustomName(text);
        stand.setCustomNameVisible(true);
        stand.setInvisible(true);
        stand.setNoGravity(true);
        protect(stand);
        stand.addTag(tag);
        level.addFreshEntity(stand);
    }

    private static void protect(net.minecraft.world.entity.Entity entity) {
        //? if >=26.3 {
        entity.setPermanentlyInvulnerable(true);
        //?} else {
        /*entity.setInvulnerable(true);
        *///?}
    }

    /** What every tree of a list of species is called, for labels. */
    public static Component species(String path) {
        return Component.translatable("species." + NeroTreesCommon.MOD_ID + "." + path);
    }

    static List<BlockPos> lowestFirst(Map<BlockPos, BlockState> blocks) {
        List<BlockPos> out = new ArrayList<>(blocks.keySet());
        out.sort((a, b) -> Integer.compare(a.getY(), b.getY()));
        return out;
    }
}
