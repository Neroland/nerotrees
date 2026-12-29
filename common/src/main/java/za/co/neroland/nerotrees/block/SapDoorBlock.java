package za.co.neroland.nerotrees.block;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.compat.Siblings;
import za.co.neroland.nerotrees.registry.content.SpeciesContent;
import za.co.neroland.nerotrees.species.Species;
import za.co.neroland.nerotrees.species.SpeciesCatalog;

/**
 * Roots grown shut over a doorway. Some of these doors open whenever a pulse of sap goes by, all of them at the same
 * moment. The others wait for something the tree loved: the gift, or a seed, of a tree it knew. They then stay open.
 */
public class SapDoorBlock extends Block {

    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    /** Which way one walks through it. */
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    /** 0 opens with the pulse; otherwise the number of the species it asks for, from 1. */
    public static final IntegerProperty LOVES = IntegerProperty.create("loves", 0, 12);

    /** A pulse goes by this often, and holds the doors open for so long. */
    public static final int PULSE = 200;
    public static final int OPENS = 90;
    private static final int LARGEST = 40;
    private static final VoxelShape ACROSS_X = Block.box(4, 0, 0, 12, 16, 16);
    private static final VoxelShape ACROSS_Z = Block.box(0, 0, 4, 16, 16, 12);

    public SapDoorBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(OPEN, false).setValue(AXIS, Direction.Axis.Z)
                .setValue(LOVES, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(OPEN, AXIS, LOVES);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(OPEN) ? Shapes.empty() : state.getValue(AXIS) == Direction.Axis.X ? ACROSS_X : ACROSS_Z;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return state.getValue(OPEN) ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }

    public static boolean pulsing(long time) {
        return Math.floorMod(time, (long) PULSE) < OPENS;
    }

    /** How long until the doors open or shut. */
    public static int untilChange(long time) {
        long at = Math.floorMod(time, (long) PULSE);
        return (int) ((at < OPENS ? OPENS : PULSE) - at);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState before, boolean moved) {
        super.onPlace(state, level, pos, before, moved);
        if (state.getValue(LOVES) == 0 && !before.is(this)) {
            level.scheduleTick(pos, this, untilChange(level.getGameTime()));
        }
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(LOVES) == 0;
    }

    /** Should it ever have lost its beat, it finds it again. */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.getBlockTicks().hasScheduledTick(pos, this)) {
            tick(state, level, pos, random);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(LOVES) != 0) {
            return;
        }
        boolean open = pulsing(level.getGameTime());
        if (open != state.getValue(OPEN)) {
            if (!open && !level.getEntitiesOfClass(LivingEntity.class, new AABB(pos)).isEmpty()) {
                // Nobody gets stuck in the roots.
                level.scheduleTick(pos, this, 8);
                return;
            }
            turn(level, pos, state, open);
            if (!(level.getBlockState(pos.below()).getBlock() instanceof SapDoorBlock)
                    && !(level.getBlockState(pos.north()).getBlock() instanceof SapDoorBlock)
                    && !(level.getBlockState(pos.west()).getBlock() instanceof SapDoorBlock)) {
                level.playSound(null, pos, open ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.BARREL_CLOSE,
                        SoundSource.BLOCKS, 0.7F, open ? 0.7F : 0.8F);
            }
        }
        level.scheduleTick(pos, this, untilChange(level.getGameTime()));
    }

    private static void turn(ServerLevel level, BlockPos pos, BlockState state, boolean open) {
        level.setBlock(pos, state.setValue(OPEN, open), UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE);
    }

    /** Opens this door for good, with all that belongs to it. */
    public static void openFor(ServerLevel level, BlockPos pos) {
        ArrayDeque<BlockPos> next = new ArrayDeque<>();
        Set<BlockPos> seen = new HashSet<>();
        next.add(pos);
        while (!next.isEmpty() && seen.size() < LARGEST) {
            BlockPos at = next.poll();
            BlockState state = level.getBlockState(at);
            if (!(state.getBlock() instanceof SapDoorBlock) || !seen.add(at)) {
                continue;
            }
            turn(level, at, state, true);
            level.sendParticles(ParticleTypes.WAX_ON, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 4, 0.3, 0.3,
                    0.3, 0.02);
            for (Direction side : Direction.values()) {
                next.add(at.relative(side));
            }
        }
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1, 0.8F);
        level.playSound(null, pos, SoundEvents.BARREL_OPEN, SoundSource.BLOCKS, 1, 0.6F);
    }

    /** The items that open a door which asks for a species: its gift, and always its seed. */
    public static boolean opens(Level level, int loves, ItemStack stack) {
        if (loves <= 0 || loves > SpeciesContent.SPECIES.size() || stack.isEmpty()) {
            return false;
        }
        String name = SpeciesContent.SPECIES.get(loves - 1);
        return stack.is(SpeciesContent.of(name).seed().get()) || stack.is(gift(level, name));
    }

    /** What the door asks for by name: the gift when there is one, else the seed. */
    private static Item gift(Level level, String name) {
        Item seed = SpeciesContent.of(name).seed().get();
        Species species = SpeciesCatalog.of(level).get(
                Identifier.fromNamespaceAndPath(za.co.neroland.nerotrees.NeroTreesCommon.MOD_ID, name));
        if (species == null) {
            return seed;
        }
        Item gift = name.equals("heartoak")
                ? BuiltInRegistries.ITEM.getOptional(Identifier.fromNamespaceAndPath("nerolandcore", "heartsap")).orElse(null)
                : BuiltInRegistries.ITEM.getOptional(species.gift()).orElse(null);
        return gift == null ? seed : gift;
    }

    //? if >=1.21.2 {
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        InteractionResult result = offer(stack, state, level, pos, player);
        return result == InteractionResult.PASS ? InteractionResult.TRY_WITH_EMPTY_HAND : result;
    }
    //?} else if >=1.20.5 {
    /*@Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
            BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        InteractionResult result = offer(stack, state, level, pos, player);
        return result == InteractionResult.PASS
                ? net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
                : result == InteractionResult.CONSUME ? net.minecraft.world.ItemInteractionResult.CONSUME
                : net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide());
    }
    *///?} else {
    /*@Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        InteractionResult result = offer(player.getItemInHand(hand), state, level, pos, player);
        return result == InteractionResult.PASS ? says(state, level, player) : result;
    }
    *///?}

    /** Offers what is in the hand; PASS when the door does not care for it. */
    private static InteractionResult offer(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player) {
        if (state.getValue(OPEN) || !opens(level, state.getValue(LOVES), stack)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server) {
            if (player instanceof ServerPlayer opener && !Siblings.mayOpen(opener, server, pos)) {
                player.sendOverlayMessage(Component.translatable("nerotrees.sap_door.shut"));
                return InteractionResult.CONSUME;
            }
            openFor(server, pos);
            if (!player.hasInfiniteMaterials()) {
                stack.shrink(1);
            }
        }
        return InteractionResult.SUCCESS;
    }

    //? if >=1.20.5 {
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        return says(state, level, player);
    }
    //?}

    private static InteractionResult says(BlockState state, Level level, Player player) {
        if (!level.isClientSide()) {
            int loves = state.getValue(LOVES);
            Component says;
            if (loves == 0) {
                says = Component.translatable("nerotrees.sap_door.pulse");
            } else {
                String name = SpeciesContent.SPECIES.get(loves - 1);
                Item gift = gift(level, name);
                says = Component.translatable("nerotrees.sap_door.loves", new ItemStack(gift).getHoverName());
            }
            player.sendOverlayMessage(says);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(state.getValue(OPEN) ? 6 : 12) == 0) {
            level.addParticle(ParticleTypes.WAX_ON, pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble(),
                    pos.getZ() + random.nextDouble(), 0, 0.02, 0);
        }
    }

    /** Whether something can walk through it now or in a moment. */
    public static boolean lets(@Nullable BlockState state) {
        return state != null && state.getBlock() instanceof SapDoorBlock && (state.getValue(OPEN) || state.getValue(LOVES) == 0);
    }
}
