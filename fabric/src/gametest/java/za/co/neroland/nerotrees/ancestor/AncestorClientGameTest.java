package za.co.neroland.nerotrees.ancestor;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.block.SapDoorBlock;
import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.roots.Hall;
import za.co.neroland.nerotrees.roots.Roots;

/**
 * DEV ONLY: a new, ordinary world. Goes to the nearest wild Ancestor, checks that all its rooms can be walked to, writes
 * down what it cost, and takes pictures of the tree, the tunnels and the rooms. {@code NEROTREES_ANCESTOR} is the seed of
 * the world; without it nothing runs. {@code NEROTREES_ROOMS=pool,heart} takes only those.
 */
@SuppressWarnings("UnstableApiUsage")
public final class AncestorClientGameTest implements FabricClientGameTest {

    private record Shot(Vec3 eye, Vec3 at, String what) {
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        String seed = System.getenv("NEROTREES_ANCESTOR");
        if (seed == null) {
            return;
        }
        String only = System.getenv("NEROTREES_ROOMS");
        try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(settings -> {
            settings.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
            settings.setAllowCommands(true);
            settings.setSeed(seed);
        }).create()) {
            context.getInput().resizeWindow(1280, 720);
            context.runOnClient(mc -> {
                mc.options.bobView().set(false);
                mc.options.renderDistance().set(9);
                if (!mc.gui.hud.isHidden()) {
                    mc.gui.hud.toggle();
                }
            });
            world.getServer().runCommand("time set 3000");
            world.getServer().runCommand("gamerule minecraft:advance_time false");
            world.getServer().runCommand("gamerule minecraft:advance_weather false");
            world.getServer().runCommand("gamerule minecraft:spawn_mobs false");
            world.getServer().runCommand("gamemode spectator @a");
            visit(context, world, only);
        }
    }

    private static void visit(ClientGameTestContext context, TestSingleplayerContext world, String only) {
        BlockPos heart = world.getServer().computeOnServer(server -> {
            long start = System.nanoTime();
            BlockPos found = WildAncestors.nearest(server.overworld(), server.overworld().getRespawnData().pos(), 6,
                    java.util.Set.of());
            NeroTreesCommon.LOGGER.info("[NeroTrees] wild ancestor: {} found in {} ms", found,
                    (System.nanoTime() - start) / 1_000_000);
            return found;
        });
        if (heart == null) {
            throw new AssertionError("no wild Ancestor close by");
        }
        world.getServer().runCommand("execute as @a run tp @s " + heart.getX() + " " + (heart.getY() + 40) + " " + heart.getZ());
        int before = 0;
        for (int i = 0; i < 90; i++) {
            context.waitTicks(40);
            int now = world.getServer().computeOnServer(server -> server.overworld().getChunkSource().getLoadedChunksCount());
            if (now == before && i > 3) {
                break;
            }
            before = now;
        }
        NeroTreesCommon.LOGGER.info("[NeroTrees] wild ancestor: {}", WildAncestorFeature.cost());
        world.getServer().runOnServer(server -> walk(server, heart));
        List<Shot> shots = world.getServer().computeOnServer(server -> shots(server, heart));
        for (Shot shot : shots) {
            if (only != null && !List.of(only.split(",")).contains(shot.what().replaceAll("_.*", ""))) {
                continue;
            }
            Vec3 way = shot.at().subtract(shot.eye());
            double yaw = Math.toDegrees(Math.atan2(-way.x, way.z));
            double pitch = -Math.toDegrees(Math.atan2(way.y, Math.sqrt(way.x * way.x + way.z * way.z)));
            world.getServer().runCommand("execute as @a run tp @s " + shot.eye().x + " " + (shot.eye().y - 1.62) + " "
                    + shot.eye().z + " " + yaw + " " + pitch);
            context.waitTicks(90);
            context.takeScreenshot("ancestor_" + shot.what());
        }
    }

    private static WildAncestors.Site site(ServerLevel level, BlockPos heart) {
        WildAncestors.Site site = WildAncestors.near(level, heart.getX() >> 4, heart.getZ() >> 4);
        if (site == null) {
            throw new AssertionError("it is gone");
        }
        return site;
    }

    private static void walk(MinecraftServer server, BlockPos heart) {
        ServerLevel level = server.overworld();
        Roots roots = site(level, heart).roots();
        BlockPos step = at(heart, roots.doorstep());
        BlockPos start = null;
        for (int up = 8; up >= -8 && start == null; up--) {
            BlockPos pos = step.above(up);
            if (free(level, pos) && free(level, pos.above()) && !free(level, pos.below())) {
                start = pos;
            }
        }
        if (start == null) {
            throw new AssertionError("nowhere to stand at the door " + step);
        }
        LongOpenHashSet seen = new LongOpenHashSet();
        ArrayDeque<BlockPos> open = new ArrayDeque<>(List.of(start));
        seen.add(start.asLong());
        Set<Hall> halls = EnumSet.noneOf(Hall.class);
        int wet = 0;
        while (!open.isEmpty()) {
            BlockPos pos = open.poll();
            Hall hall = roots.hallAt(Cells.at(pos.getX() - heart.getX(), pos.getY() - heart.getY(), pos.getZ() - heart.getZ()));
            if (hall != null) {
                halls.add(hall);
                wet += hall != Hall.POOL && hall != Hall.MOSS && !level.getFluidState(pos).isEmpty() ? 1 : 0;
            }
            for (Direction side : Direction.Plane.HORIZONTAL) {
                for (int up = 1; up >= -3; up--) {
                    BlockPos next = pos.relative(side).above(up);
                    if (Math.abs(next.getX() - heart.getX()) <= 110 && Math.abs(next.getZ() - heart.getZ()) <= 110
                            && next.getY() <= heart.getY() + 10 && free(level, next) && free(level, next.above())
                            && !free(level, next.below())) {
                        if (seen.add(next.asLong())) {
                            open.add(next);
                        }
                        break;
                    }
                }
            }
        }
        Set<Hall> wanted = EnumSet.copyOf(roots.plan().rooms());
        wanted.add(Hall.HEART);
        NeroTreesCommon.LOGGER.info("[NeroTrees] wild ancestor: radius {}, walked {} places, rooms {} of {}, {} wet",
                roots.plan().radius(), seen.size(), halls, wanted, wet);
        if (!halls.containsAll(wanted)) {
            throw new AssertionError("rooms nobody can reach: " + halls + " of " + wanted);
        }
    }

    private static boolean free(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof SapDoorBlock || state.getCollisionShape(level, pos).max(Direction.Axis.Y) <= 0.5;
    }

    private static BlockPos at(BlockPos heart, int cell) {
        return heart.offset(Cells.x(cell), Cells.y(cell), Cells.z(cell));
    }

    private static List<Shot> shots(MinecraftServer server, BlockPos heart) {
        ServerLevel level = server.overworld();
        Roots roots = site(level, heart).roots();
        List<Shot> out = new ArrayList<>();
        Vec3 middle = Vec3.atCenterOf(heart);
        BlockPos door = at(heart, roots.doorstep());
        if (level.getBlockEntity(heart) instanceof za.co.neroland.nerotrees.heart.HeartBlockEntity tree && tree.plan() != null
                && tree.plan().face().way() != site(level, heart).story.plan().way()) {
            throw new AssertionError("its door is not under its face");
        }
        Vec3 front = Vec3.atCenterOf(door).subtract(middle).multiply(1, 0, 1).normalize();
        Vec3 side = new Vec3(-front.z, 0, front.x);
        out.add(new Shot(middle.add(front.scale(44)).add(side.scale(14)).add(0, 17, 0), middle.add(0, 11, 0), "tree_far"));
        out.add(new Shot(middle.add(front.scale(24)).add(side.scale(6)).add(0, 6, 0), middle.add(0, 7, 0), "tree_near"));
        Vec3 mouth = Vec3.atCenterOf(door);
        out.add(new Shot(mouth.add(front.scale(9)).add(0, 7, 0), mouth.subtract(front.scale(4)), "tree_door"));
        out.add(new Shot(middle.add(front.scale(13)).add(0, 7, 0), middle.add(0, 6.4, 0), "tree_face"));
        out.add(new Shot(middle.add(0, 95, 0).add(front.scale(6)), middle, "tree_above"));
        List<Roots.Stop> vein = roots.vein();
        int made = 0;
        for (int i = 3; i + 5 < vein.size() && made < 4; i += 4) {
            Vec3 from = middle.add(vein.get(i).x() - 0.5, 0, vein.get(i).z() - 0.5).with(Direction.Axis.Y,
                    heart.getY() + vein.get(i).y());
            BlockPos stand = stand(level, BlockPos.containing(from));
            if (stand == null) {
                continue;
            }
            Vec3 eye = Vec3.atBottomCenterOf(stand).add(0, 1.8, 0);
            Shot best = null;
            double far = 6;
            for (int turn = 0; turn < 48; turn++) {
                double angle = Math.PI * turn / 24;
                Vec3 to = eye.add(Math.cos(angle) * 40, -3, Math.sin(angle) * 40);
                double free = sight(server, eye, to);
                if (free > far) {
                    far = free;
                    best = new Shot(eye, to, "tunnel_" + made);
                }
            }
            if (best != null) {
                out.add(best);
                made++;
            }
        }
        for (Hall kind : Hall.values()) {
            int number = 0;
            for (int cell : roots.rooms(kind)) {
                if (number >= (kind == Hall.HEART || kind == Hall.GEODE ? 2 : 1)) {
                    break;
                }
                BlockPos floor = at(heart, cell);
                Shot best = null;
                double most = 0;
                for (int turn = 0; turn < 24; turn++) {
                    double angle = Math.PI * turn / 12 + number;
                    for (double back = 3; back < 14; back += 1) {
                        Vec3 eye = Vec3.atCenterOf(floor).add(Math.cos(angle) * back, 1.6, Math.sin(angle) * back);
                        if (!level.getBlockState(BlockPos.containing(eye)).getCollisionShape(level, BlockPos.containing(eye))
                                .isEmpty() || inside(roots, heart, eye) != kind) {
                            break;
                        }
                        if (kind != Hall.BURROW && !roomy(level, eye)) {
                            continue;
                        }
                        Vec3 aim = Vec3.atCenterOf(floor).add(0, kind == Hall.HEART ? 3.5 : 1.5, 0);
                        Vec3 past = eye.add(aim.subtract(eye).normalize().scale(back + 5));
                        double seen = Math.min(back + 4, sight(server, eye, past)) + back * 0.5;
                        if (seen > most) {
                            most = seen;
                            best = new Shot(eye, aim, kind.id() + (number == 0 ? "" : "_" + number));
                        }
                    }
                }
                if (best != null) {
                    out.add(best);
                }
                number++;
            }
        }
        return out;
    }

    /** Whether nothing stands right before the camera. */
    private static boolean roomy(ServerLevel level, Vec3 eye) {
        BlockPos pos = BlockPos.containing(eye);
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 1, 1))) {
            if (!level.getBlockState(near).isAir()) {
                return false;
            }
        }
        return true;
    }

    private static Hall inside(Roots roots, BlockPos heart, Vec3 eye) {
        BlockPos pos = BlockPos.containing(eye).subtract(heart);
        return roots.hallAt(Cells.at(pos.getX(), pos.getY(), pos.getZ()));
    }

    private static BlockPos stand(ServerLevel level, BlockPos from) {
        for (int up = 4; up >= -8; up--) {
            BlockPos pos = from.above(up);
            if (free(level, pos) && free(level, pos.above()) && !free(level, pos.below())) {
                return pos;
            }
        }
        return null;
    }

    private static double sight(MinecraftServer server, Vec3 eye, Vec3 to) {
        HitResult hit = server.overworld().clip(new ClipContext(eye, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE,
                server.getPlayerList().getPlayers().get(0)));
        return hit.getLocation().distanceTo(eye);
    }
}
