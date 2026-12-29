package za.co.neroland.nerotrees.block;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.NeroTreesCommon;

/** Blocks between the roots of an Ancestor that do something when they are touched. */
public final class RootThings {

    private RootThings() {
    }

    /** Dry wood that sings under every step, each block its own note. */
    public static class Singing extends Block {

        private static final float[] NOTES = {0.5F, 0.561F, 0.667F, 0.749F, 0.841F, 1, 1.122F, 1.335F, 1.498F};

        public Singing(BlockBehaviour.Properties properties) {
            super(properties);
        }

        @Override
        public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
            if (!level.isClientSide() && !entity.isSteppingCarefully() && Math.floorMod(level.getGameTime() + entity.getId(), 7) == 0) {
                sing(level, pos);
            }
            super.stepOn(level, pos, state, entity);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                BlockHitResult hit) {
            if (!level.isClientSide()) {
                sing(level, pos);
            }
            return InteractionResult.SUCCESS;
        }

        private static void sing(Level level, BlockPos pos) {
            int which = Math.floorMod(pos.getX() * 3 + pos.getZ() * 2 + pos.getY(), NOTES.length);
            level.playSound(null, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, SoundEvents.NOTE_BLOCK_CHIME,
                    SoundSource.BLOCKS, 0.5F, NOTES[which]);
            if (level instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.NOTE, pos.getX() + 0.5, pos.getY() + 1.3, pos.getZ() + 0.5, 1, 0.2,
                        0.1, 0.2, 1);
            }
        }
    }

    /** Amber with a small scene of the tree's life in it. */
    public static class Scene extends Block {

        public static final int SCENES = 6;
        public static final IntegerProperty SCENE = IntegerProperty.create("scene", 0, SCENES - 1);

        public Scene(BlockBehaviour.Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(SCENE, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(SCENE);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                BlockHitResult hit) {
            if (!level.isClientSide()) {
                player.sendOverlayMessage(Component.translatable("nerotrees.amber.scene." + state.getValue(SCENE)));
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1, 1.2F);
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (random.nextInt(8) == 0) {
                SapVeinBlock.Motes.outOf(level, pos, ParticleTypes.WAX_ON, random, 0.03);
            }
        }
    }

    /** A knot in the roots that keeps something. Deeper ones keep better things. */
    public static class Knot extends Block {

        public static final BooleanProperty FULL = BooleanProperty.create("full");
        public static final IntegerProperty TIER = IntegerProperty.create("tier", 0, 2);
        private static final List<String> TABLES = List.of("shallow", "middle", "deep");

        public Knot(BlockBehaviour.Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(FULL, true).setValue(TIER, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FULL, TIER);
        }

        /** Empties it. */
        public static List<ItemStack> open(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
            level.setBlock(pos, state.setValue(FULL, false), UPDATE_ALL);
            return holds(level, pos, state, player);
        }

        /** Whoever breaks it still gets what is in it. */
        @Override
        protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
            List<ItemStack> out = new ArrayList<>(super.getDrops(state, params));
            if (state.getValue(FULL)) {
                out.addAll(holds(params.getLevel(), BlockPos.containing(params.getParameter(LootContextParams.ORIGIN)),
                        state, null));
            }
            return out;
        }

        private static List<ItemStack> holds(ServerLevel level, BlockPos pos, BlockState state,
                @Nullable ServerPlayer player) {
            Identifier table = Identifier.fromNamespaceAndPath(NeroTreesCommon.MOD_ID,
                    "ancestor/" + TABLES.get(state.getValue(TIER)));
            var server = level.getServer();
            //? if >=1.20.5 {
            LootTable loot = server.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, table));
            //?} else {
            /*LootTable loot = server.getLootData().getLootTable(table);
            *///?}
            return loot.getRandomItems(new LootParams.Builder(level)
                    .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                    .withOptionalParameter(LootContextParams.THIS_ENTITY, player)
                    .withLuck(player == null ? 0 : player.getLuck())
                    .create(LootContextParamSets.CHEST));
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                BlockHitResult hit) {
            if (!state.getValue(FULL)) {
                return InteractionResult.PASS;
            }
            if (level instanceof ServerLevel server && player instanceof ServerPlayer who) {
                open(server, pos, state, who).forEach(stack -> popResourceFromFace(level, pos, hit.getDirection(), stack));
                level.playSound(null, pos, SoundEvents.BEEHIVE_SHEAR, SoundSource.BLOCKS, 1, 0.7F);
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1, 1.3F);
                Vec3 at = Vec3.atCenterOf(pos).relative(hit.getDirection(), 0.6);
                server.sendParticles(ParticleTypes.WAX_ON, at.x, at.y, at.z, 14, 0.25, 0.25, 0.25, 0.05);
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (state.getValue(FULL) && random.nextInt(5) == 0) {
                SapVeinBlock.Motes.outOf(level, pos, ParticleTypes.WAX_ON, random, 0.04);
            }
        }
    }
}
