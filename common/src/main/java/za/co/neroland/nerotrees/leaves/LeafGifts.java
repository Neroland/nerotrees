package za.co.neroland.nerotrees.leaves;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
//? if >=26.4 {
import net.minecraft.core.Holder;
//?}
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.config.NeroTreesConfig;
import za.co.neroland.nerotrees.registry.content.WildContent;

/**
 * The small gifts of Minecraft's own leaves. Each one is asked for only when somebody breaks, uses, lands on or passes
 * such a leaf, so an untouched forest costs nothing. One server setting turns all of them off.
 */
public final class LeafGifts {

    /** Vanilla oak leaves drop an apple one time in 200; this is on top. */
    private static final float APPLE = 1 / 250F;
    private static final float BARK = 1 / 12F;
    private static final float MUSHROOM = 1 / 3F;
    /** Spruce: this much of the damage is left. */
    public static final float SOFT = 0.5F;
    /** Acacia: a sapling burns for 100. */
    public static final int BURNS = 200;
    /** A breath: two bubbles. */
    private static final int BREATH = 60;
    /** How high over the ground the leaves of a dark oak still count. */
    private static final int ROOF = 14;
    /** Leaves stay wet for this long after rain. */
    private static final int WET = 6_000;
    private static final int LOOKS_AT_THE_SKY = 100;

    private static final Map<ServerLevel, Long> RAINED = new WeakHashMap<>();

    private LeafGifts() {
    }

    /** One comparison for each world every five seconds, to know whether it has just rained. */
    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % LOOKS_AT_THE_SKY == 0) {
            for (ServerLevel level : server.getAllLevels()) {
                if (level.isRaining()) {
                    RAINED.put(level, level.getGameTime());
                }
            }
        }
    }

    // Breaking.

    /** A player broke a block and it has dropped what it drops. */
    public static void broken(ServerLevel level, Player player, BlockPos pos, BlockState state) {
        if (!NeroTreesConfig.leafGifts() || player.hasInfiniteMaterials()) {
            return;
        }
        RandomSource random = level.getRandom();
        if (state.is(Blocks.OAK_LEAVES) && random.nextFloat() < APPLE) {
            Block.popResource(level, pos, new ItemStack(Items.APPLE));
        } else if (state.is(Blocks.BIRCH_LEAVES) && random.nextFloat() < BARK) {
            Block.popResource(level, pos, new ItemStack(WildContent.PAPER_BARK.get()));
        } else if (state.is(Blocks.MANGROVE_LEAVES) && player.isUnderWater()) {
            player.setAirSupply(Math.min(player.getMaxAirSupply(), player.getAirSupply() + BREATH));
            level.playSound(null, player.blockPosition(), SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.PLAYERS, 1, 1);
        }
    }

    // Landing.

    public static boolean soft(BlockState state) {
        return state.is(Blocks.SPRUCE_LEAVES) && NeroTreesConfig.leafGifts();
    }

    // The furnace.

    public static boolean burns(ItemStack stack) {
        return stack.is(Items.ACACIA_LEAVES) && NeroTreesConfig.leafGifts();
    }

    // Using.

    /** Null when this is nothing of ours. */
    public static @Nullable InteractionResult use(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        boolean mine = stack.is(Items.GLASS_BOTTLE) || stack.is(Items.BRUSH) || stack.is(Items.BONE_MEAL);
        if (!mine || player == null || !NeroTreesConfig.leafGifts()
                || !player.mayUseItemAt(context.getClickedPos(), context.getClickedFace(), stack)) {
            return null;
        }
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (stack.is(Items.GLASS_BOTTLE) && state.is(Blocks.JUNGLE_LEAVES)) {
            return bottle(level, pos, player, context, stack);
        }
        if (stack.is(Items.BRUSH) && state.is(Blocks.CHERRY_LEAVES)) {
            return petals(level, pos, player, context, stack);
        }
        if (stack.is(Items.BONE_MEAL) && state.is(Blocks.FLOWERING_AZALEA_LEAVES)) {
            return flowers(level, pos, player, stack);
        }
        return stack.is(Items.BONE_MEAL) && context.getClickedFace() == Direction.UP
                ? mushroom(level, pos, player, stack) : null;
    }

    private static @Nullable InteractionResult bottle(Level level, BlockPos pos, Player player, UseOnContext context,
            ItemStack stack) {
        if (!(level instanceof ServerLevel server)) {
            return level.isRaining() ? InteractionResult.SUCCESS : null;
        }
        Long rained = RAINED.get(server);
        boolean wet = level.isRaining() || rained != null && level.getGameTime() - rained < WET;
        if (!wet) {
            return null;
        }
        player.setItemInHand(context.getHand(), ItemUtils.createFilledResult(stack, player,
                PotionContents.createItemStack(Items.POTION, Potions.WATER)));
        level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1, 1);
        return InteractionResult.SUCCESS_SERVER;
    }

    private static InteractionResult petals(Level level, BlockPos pos, Player player, UseOnContext context,
            ItemStack stack) {
        if (level instanceof ServerLevel server) {
            Block.popResourceFromFace(server, pos, context.getClickedFace(), new ItemStack(Items.PINK_PETALS));
            stack.hurtAndBreak(1, player, context.getHand().asEquipmentSlot());
            level.playSound(null, pos, SoundEvents.BRUSH_GENERIC, SoundSource.BLOCKS, 1, 1.2F);
            return InteractionResult.SUCCESS_SERVER;
        }
        return InteractionResult.SUCCESS;
    }

    private static @Nullable InteractionResult flowers(Level level, BlockPos pos, Player player, ItemStack stack) {
        for (Direction way : Direction.allShuffled(level.getRandom())) {
            BlockPos next = pos.relative(way);
            BlockState leaf = level.getBlockState(next);
            if (leaf.is(Blocks.AZALEA_LEAVES)) {
                if (level instanceof ServerLevel) {
                    level.setBlock(next, Blocks.FLOWERING_AZALEA_LEAVES.withPropertiesOf(leaf), Block.UPDATE_ALL);
                    fed(level, next, player, stack);
                    return InteractionResult.SUCCESS_SERVER;
                }
                return InteractionResult.SUCCESS;
            }
        }
        return null;
    }

    /** On bare ground bone meal does nothing otherwise, so there it is always used up; on grass a miss grows grass. */
    private static @Nullable InteractionResult mushroom(Level level, BlockPos pos, Player player, ItemStack stack) {
        BlockPos above = pos.above();
        BlockState ground = level.getBlockState(pos);
        BlockState mushroom = (level.getRandom().nextInt(3) == 0 ? Blocks.RED_MUSHROOM : Blocks.BROWN_MUSHROOM)
                .defaultBlockState();
        if (!(ground.is(BlockTags.DIRT) || ground.is(Blocks.GRASS_BLOCK) || ground.is(Blocks.PODZOL)) || !level.getBlockState(above).isAir()
                || !mushroom.canSurvive(level, above) || !roofed(level, above)) {
            return null;
        }
        boolean grass = ground.is(Blocks.GRASS_BLOCK);
        if (!(level instanceof ServerLevel)) {
            return InteractionResult.SUCCESS;
        }
        boolean raised = level.getRandom().nextFloat() < MUSHROOM;
        if (!raised && grass) {
            return null;
        }
        if (raised) {
            level.setBlock(above, mushroom, Block.UPDATE_ALL);
        }
        fed(level, above, player, stack);
        return InteractionResult.SUCCESS_SERVER;
    }

    private static boolean roofed(Level level, BlockPos from) {
        BlockPos.MutableBlockPos at = from.mutable();
        for (int i = 0; i < ROOF; i++) {
            BlockState state = level.getBlockState(at.move(Direction.UP));
            if (!state.isAir()) {
                return state.is(Blocks.DARK_OAK_LEAVES);
            }
        }
        return false;
    }

    private static void fed(Level level, BlockPos pos, Player player, ItemStack stack) {
        if (!player.hasInfiniteMaterials()) {
            stack.shrink(1);
        }
        level.levelEvent(LevelEvent.PARTICLES_AND_SOUND_PLANT_GROWTH, pos, 15);
    }

    // Passing by.

    /** The client looks at some blocks around the player anyway, to show what they do; one in 40 of these looks counts. */
    public static void rustle(BlockState state, Level level, BlockPos pos, RandomSource random) {
        //? if >=1.21.2 {
        if (!state.is(Blocks.PALE_OAK_LEAVES) || random.nextInt(40) != 0 || !level.isDarkOutside()
                || !NeroTreesConfig.leafGifts()) {
            return;
        }
        if (hunted(level, pos)) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, rustling(),
                    SoundSource.AMBIENT, 0.9F, 0.6F + random.nextFloat() * 0.3F, false);
        }
        //?}
    }

    /** Whether a monster is close to these leaves. */
    public static boolean hunted(Level level, BlockPos pos) {
        AABB near = new AABB(pos).inflate(5, 8, 5);
        return !level.getEntitiesOfClass(Mob.class, near, mob -> mob instanceof Enemy && mob.isAlive()).isEmpty();
    }

    private static SoundEvent rustling() {
        //? if >=26.4 {
        return SoundEvents.AZALEA_LEAVES.breakSound().map(Holder::value).orElse(SoundEvents.BRUSH_GENERIC);
        //?} else {
        /*return SoundEvents.AZALEA_LEAVES_BREAK;
        *///?}
    }
}
