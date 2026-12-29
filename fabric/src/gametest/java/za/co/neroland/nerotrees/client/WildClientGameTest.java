package za.co.neroland.nerotrees.client;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import com.mojang.datafixers.util.Pair;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.block.LivingBlock;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.wild.WildCount;

/**
 * DEV ONLY: a new, ordinary world. Looks for wild trees in several biomes, checks that they are whole and that the
 * server knows them, writes down what they cost, and takes their pictures. {@code NEROTREES_WILD=forest,taiga} picks the
 * biomes; without it nothing runs.
 */
@SuppressWarnings("UnstableApiUsage")
public final class WildClientGameTest implements FabricClientGameTest {

    private record Shot(double x, double y, double z, double yaw, double pitch, String what) {
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        String wanted = System.getenv("NEROTREES_WILD");
        if (wanted == null) {
            return;
        }
        try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(settings -> {
            settings.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
            settings.setAllowCommands(true);
            settings.setSeed("20261229");
        }).create()) {
            context.getInput().resizeWindow(1280, 720);
            context.runOnClient(mc -> {
                mc.options.bobView().set(false);
                mc.options.renderDistance().set(8);
                if (!mc.gui.hud.isHidden()) {
                    mc.gui.hud.toggle();
                }
            });
            world.getServer().runCommand("time set 4000");
            world.getServer().runCommand("gamerule minecraft:advance_time false");
            world.getServer().runCommand("gamerule minecraft:advance_weather false");
            world.getServer().runCommand("gamemode spectator @a");
            for (String biome : wanted.split(",")) {
                visit(context, world, biome);
            }
        }
    }

    private static void visit(ClientGameTestContext context, TestSingleplayerContext world, String biome) {
        BlockPos at = world.getServer().computeOnServer(server -> find(server, biome));
        if (at == null) {
            NeroTreesCommon.LOGGER.warn("wild: no {} close by", biome);
            return;
        }
        long[] before = {WildCount.asked(), WildCount.grown(), Math.round(WildCount.millis() * 1000)};
        TreesClientGameTest.look(world, at.getX(), 150, at.getZ(), 0, 60);
        int[] loaded = new int[2];
        for (int i = 0; i < 60; i++) {
            context.waitTicks(40);
            loaded[1] = world.getServer().computeOnServer(server -> server.overworld().getChunkSource().getLoadedChunksCount());
            if (loaded[1] == loaded[0]) {
                break;
            }
            loaded[0] = loaded[1];
        }
        world.getServer().runOnServer(server -> check(server, biome, before));
        Shot shot = world.getServer().computeOnServer(server -> shot(server, at));
        if (shot == null) {
            NeroTreesCommon.LOGGER.warn("wild: no tree to look at in {}", biome);
            return;
        }
        TreesClientGameTest.look(world, shot.x(), shot.y(), shot.z(), shot.yaw(), shot.pitch());
        context.waitTicks(200);
        context.takeScreenshot("wild_" + biome + "_" + shot.what());
    }

    private static BlockPos find(MinecraftServer server, String name) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        ResourceKey<Biome> key = ResourceKey.create(Registries.BIOME, Identifier.parse(name));
        Pair<BlockPos, Holder<Biome>> found = server.overworld().findClosestBiome3d(biome -> biome.is(key),
                player.blockPosition(), 6_400, 32, 64);
        return found == null ? null : found.getFirst();
    }

    private static void check(MinecraftServer server, String biome, long[] before) {
        ServerLevel level = server.overworld();
        List<HeartBlockEntity> trees = Groves.all(level);
        long asked = WildCount.asked() - before[0];
        long grown = WildCount.grown() - before[1];
        double millis = WildCount.millis() - before[2] / 1000.0;
        NeroTreesCommon.LOGGER.info("wild: {}: {} trees loaded, {} chunks asked, {} grew, {} ms, {} ms each", biome, trees.size(),
                asked, grown, String.format("%.1f", millis), String.format("%.2f", millis / Math.max(1, asked)));
        for (HeartBlockEntity tree : trees) {
            int there = 0;
            for (int cell : tree.plan().order()) {
                there += level.getBlockState(tree.posOf(cell)).getBlock() instanceof LivingBlock ? 1 : 0;
            }
            float part = there / (float) tree.plan().size();
            NeroTreesCommon.LOGGER.info("wild:   {} {} {} of {} blocks", tree.data().species.getPath(), tree.data().stage.id(), there,
                    tree.plan().size());
            if (part < 0.6F) {
                throw new AssertionError("a wild " + tree.data().species + " is not whole: " + part);
            }
        }
    }

    /** A place to look at the finest tree near {@code at} from, with nothing in between. */
    private static Shot shot(MinecraftServer server, BlockPos at) {
        ServerLevel level = server.overworld();
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        List<HeartBlockEntity> trees = Groves.near(level, at, 100).stream().sorted(Comparator
                .comparing((HeartBlockEntity tree) -> tree.data().stage.ordinal() < Stage.MATURE.ordinal())
                .thenComparing(tree -> tree.getBlockPos().distSqr(at))).toList();
        for (HeartBlockEntity tree : trees) {
            double high = tree.plan().height();
            Vec3 middle = Vec3.atBottomCenterOf(tree.getBlockPos()).add(0, high * 0.55, 0);
            Optional<Shot> best = Optional.empty();
            for (int turn = 0; turn < 16 && best.isEmpty(); turn++) {
                double angle = turn * Math.PI / 8;
                double far = high * 1.15 + 14;
                Vec3 eye = middle.add(Math.sin(angle) * far, high * 0.25 + 3, Math.cos(angle) * far);
                BlockHitResult hit = level.clip(new ClipContext(eye, middle, ClipContext.Block.VISUAL, ClipContext.Fluid.ANY, player));
                boolean clear = hit.getType() == HitResult.Type.MISS || level.getBlockState(hit.getBlockPos()).getBlock() instanceof LivingBlock;
                if (clear && level.getBlockState(BlockPos.containing(eye)).isAir()) {
                    Vec3 way = middle.subtract(eye);
                    best = Optional.of(new Shot(eye.x, eye.y - 1.6, eye.z, Math.toDegrees(Math.atan2(-way.x, way.z)),
                            Math.toDegrees(-Math.atan2(way.y, Math.hypot(way.x, way.z))), tree.data().species.getPath()));
                }
            }
            if (best.isPresent()) {
                return best.get();
            }
        }
        return null;
    }
}
