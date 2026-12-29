package za.co.neroland.nerotrees.gift;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import za.co.neroland.nerolandcore.protection.ClaimChecks;
import za.co.neroland.nerotrees.grove.GroveGuard;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.progression.TreeMilestones;
import za.co.neroland.nerotrees.registry.ModTags;

/**
 * Something a tree bears. It hangs below a leaf, ripens, and stays when it is picked, to ripen again. Its state is the only
 * thing that says whether there is something to pick; {@link Gifts} only counts the days.
 */
public class GiftBlock extends Block {

    public static final BooleanProperty RIPE = BooleanProperty.create("ripe");
    private static final int GLOW = 6;

    private final Identifier gives;
    private final VoxelShape shape;

    /**
     * @param gives the id of the item in it
     * @param wide  how wide it is, in sixteenths of a block
     * @param high  how high, without its stem
     */
    public GiftBlock(BlockBehaviour.Properties properties, Identifier gives, int wide, int high) {
        super(properties.noCollision().lightLevel(state -> state.getValue(RIPE) ? GLOW : 0));
        this.gives = gives;
        this.shape = Block.box(8 - wide / 2.0, 12 - high, 8 - wide / 2.0, 8 + wide / 2.0, 16, 8 + wide / 2.0);
        registerDefaultState(defaultBlockState().setValue(RIPE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(RIPE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
    }

    /** The item it bears: the block itself has none of its own. */
    @Override
    public Item asItem() {
        return BuiltInRegistries.ITEM.getOptional(gives).orElse(Items.AIR);
    }

    /** What is in it now. Empty while it is unripe. */
    public ItemStack content(ServerLevel level, BlockPos pos, BlockState state) {
        return !state.getValue(RIPE) ? ItemStack.EMPTY
                : new ItemStack(asItem());
    }

    /** Takes out what is in it. It stays and ripens again. */
    public ItemStack take(ServerLevel level, BlockPos pos, BlockState state) {
        ItemStack out = content(level, pos, state);
        if (state.getValue(RIPE)) {
            level.setBlock(pos, state.setValue(RIPE, false), Block.UPDATE_CLIENTS);
        }
        return out;
    }

    /** How it looks on {@code tone}, the shade of the leaf it hangs from. */
    public BlockState hung(int tone) {
        return defaultBlockState();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!state.getValue(RIPE)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server && player instanceof ServerPlayer who) {
            if (!ClaimChecks.mayInteract(who, server, pos)) {
                who.sendOverlayMessage(Component.translatable("message.nerotrees.land"));
                return InteractionResult.FAIL;
            }
            HeartBlockEntity tree = Groves.treeAt(server, pos.above());
            if (!GroveGuard.mayPick(who, server, tree == null ? pos : tree.getBlockPos())) {
                GroveGuard.tell(who, "nerotrees.stone.refused");
                return InteractionResult.FAIL;
            }
            ItemStack got = take(server, pos, state);
            level.playSound(null, pos, SoundEvents.CAVE_VINES_PICK_BERRIES, SoundSource.BLOCKS, 1,
                    0.8F + level.getRandom().nextFloat() * 0.4F);
            Gifts.give(who, got);
            TreeMilestones.picked(who, BuiltInRegistries.BLOCK.getKey(this).getPath(), tree);
        }
        return InteractionResult.SUCCESS;
    }

    /** Strangers cannot get it off a guarded tree by breaking it either. */
    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return super.getDestroyProgress(state, player, level, pos)
                * GroveGuard.breakSpeed(level.getBlockState(pos.above()), player, level, pos.above());
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.above()).is(ModTags.LIVING);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction side, BlockPos beside, BlockState neighbour, RandomSource random) {
        return side == Direction.UP && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, level, ticks, pos, side, beside, neighbour, random);
    }
}
