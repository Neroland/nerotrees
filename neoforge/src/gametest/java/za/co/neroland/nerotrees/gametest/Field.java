package za.co.neroland.nerotrees.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import it.unimi.dsi.fastutil.ints.IntOpenHashSet;

import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.block.LivingBlock;
import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;

/** A meadow with a little water in the ground and a place for one tree in the middle. */
final class Field {

    private static final int WIDTH = 47;
    private static final int HEIGHT = 66;
    /** The grass, counted from the floor of the test. */
    private static final int GROUND = 19;

    final GameTestHelper helper;
    final ServerLevel level;
    BlockPos heart;
    final ServerPlayer player;
    private final BlockPos corner;

    Field(GameTestHelper helper) {
        this(helper, helper.makeMockServerPlayerInLevel());
        player.setGameMode(GameType.SURVIVAL);
        player.snapTo(heart.getX() + 1.5, heart.getY(), heart.getZ() + 0.5, 90, 0);
    }

    /** With somebody who only stands for a player: other mods cannot send anything to the made-up one above. */
    static Field alone(GameTestHelper helper) {
        return new Field(helper, net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(helper.getLevel()));
    }

    private Field(GameTestHelper helper, ServerPlayer player) {
        this.helper = helper;
        this.level = helper.getLevel();
        this.corner = helper.absolutePos(BlockPos.ZERO);
        this.heart = corner.offset(WIDTH / 2, GROUND + 1, WIDTH / 2);
        each((pos, y) -> level.setBlock(pos, (y < GROUND ? Blocks.DIRT : y == GROUND ? Blocks.GRASS_BLOCK : Blocks.AIR)
                .defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
        level.setBlockAndUpdate(heart.offset(5, -1, 0), Blocks.WATER.defaultBlockState());
        this.player = player;
    }

    interface Visitor {
        void at(BlockPos pos, int y);
    }

    void each(Visitor visitor) {
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                for (int z = 0; z < WIDTH; z++) {
                    visitor.at(corner.offset(x, y, z), y);
                }
            }
        }
    }

    Steps steps() {
        return new Steps(helper, () -> player.discard());
    }

    static Identifier species(String name) {
        return Identifier.fromNamespaceAndPath(NeroTreesCommon.MOD_ID, name);
    }

    HeartBlockEntity tree() {
        HeartBlockEntity tree = Groves.heartAt(level, heart);
        check(tree != null, "the tree is gone");
        return tree;
    }

    void use(ItemStack stack, BlockPos pos) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.gameMode.useItemOn(player, level, stack, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false));
    }

    /** Lets days go by the next time the tree thinks. */
    void sleep(float days) {
        HeartBlockEntity tree = tree();
        tree.data().thought = level.getGameTime() - (long) (days * 24_000);
    }

    void unshaded(String what) {
        BlockPos top = tree().aboveCrown();
        for (int y = 0; y < 40; y++) {
            check(!(level.getBlockState(top.above(y)).getBlock() instanceof LivingBlock), what + " shades itself");
        }
    }

    /** Every block of the plan is in the world, and no block of a living tree that is not in the plan. */
    void whole(String what) {
        HeartBlockEntity tree = tree();
        Plan plan = tree.plan();
        check(plan != null && tree.dress() != null, what + ": no plan");
        check(!tree.growing() && tree.data().shown == tree.data().growth, what + ": still growing");
        int missing = 0;
        String first = "";
        IntOpenHashSet open = tree.dress().room().open(plan);
        for (int cell : plan.order()) {
            BlockPos pos = tree.posOf(cell);
            if (open.contains(cell)) {
                check(!(level.getBlockState(pos).getBlock() instanceof LivingBlock), what + ": wood in a room");
                continue;
            }
            BlockState wanted = tree.dress().state(plan, cell);
            BlockState now = level.getBlockState(pos);
            // Old roots stay in the ground, also those of the species it was before.
            boolean root = pos.getY() < heart.getY() && now.getBlock() instanceof LivingBlock;
            if (now != wanted && !root && !now.is(Blocks.WATER)) {
                missing++;
                first = first.isEmpty() ? pos.subtract(heart) + " is " + now + ", not " + wanted : first;
            }
        }
        check(missing == 0, what + ": " + missing + " of " + plan.size() + " blocks are wrong, the first at " + first);
        int[] extra = new int[1];
        each((pos, y) -> {
            // Roots stay where they were when the tree was younger.
            if (y > GROUND && level.getBlockState(pos).getBlock() instanceof LivingBlock && !plan.has(tree.cellOf(pos))) {
                extra[0]++;
            }
        });
        check(extra[0] == 0, what + ": " + extra[0] + " blocks too many");
    }

    int living() {
        int[] out = new int[1];
        each((pos, y) -> out[0] += level.getBlockState(pos).getBlock() instanceof LivingBlock ? 1 : 0);
        return out[0];
    }

    int count(String block) {
        Block of = BuiltInRegistries.BLOCK.getValue(species(block));
        int[] out = new int[1];
        each((pos, y) -> out[0] += level.getBlockState(pos).is(of) ? 1 : 0);
        return out[0];
    }

    void check(boolean right, String otherwise) {
        if (!right) {
            throw helper.assertionException(otherwise);
        }
    }
}
