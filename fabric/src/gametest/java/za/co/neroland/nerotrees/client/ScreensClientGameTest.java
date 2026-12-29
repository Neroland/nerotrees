package za.co.neroland.nerotrees.client;

import java.util.List;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import za.co.neroland.nerotrees.client.screen.ReadingScreen;
import za.co.neroland.nerotrees.client.screen.SettingsScreen;
import za.co.neroland.nerotrees.grow.Part;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.grow.Voxel;
import za.co.neroland.nerotrees.heart.Diary;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.TreeData;
import za.co.neroland.nerotrees.item.RingSliceItem;
import za.co.neroland.nerotrees.knot.Whisper;
import za.co.neroland.nerotrees.knot.WhisperKnotBlock;
import za.co.neroland.nerotrees.registry.content.RingContent;
import za.co.neroland.nerotrees.rings.Reading;
import za.co.neroland.nerotrees.species.Species;

/** DEV ONLY: the Ring Lens, a Ring Slice, the settings and a Whisper Knot. Runs with {@code NEROTREES_SCREENS}. */
@SuppressWarnings("UnstableApiUsage")
public final class ScreensClientGameTest implements FabricClientGameTest {

    private static final BlockPos HEART = new BlockPos(0, -60, 0);

    static boolean asked() {
        return System.getenv("NEROTREES_SCREENS") != null;
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!asked()) {
            return;
        }
        try (TestSingleplayerContext world = TreesClientGameTest.open(context, 6)) {
            TreesClientGameTest.look(world, 0, -52, -20, 0, 0);
            context.waitTicks(40);
            Species species = world.getServer().computeOnServer(TreesClientGameTest::species).stream()
                    .filter(one -> one.id().getPath().equals("heartoak")).findFirst().orElseThrow();
            BlockPos knot = world.getServer().computeOnServer(server -> {
                HeartBlockEntity tree = Groves.place(server.overworld(), HEART, TreeData.at(species.id(), 7, Stage.ELDER), true);
                remember(tree.data());
                return knots(tree);
            });
            Direction side = world.getServer().computeOnServer(
                    server -> server.overworld().getBlockState(knot).getValue(BlockStateProperties.FACING));
            TreesClientGameTest.look(world, knot.getX() + 0.5 + side.getStepX() * 2.6 + side.getStepZ() * 0.9,
                    knot.getY() - 0.4, knot.getZ() + 0.5 + side.getStepZ() * 2.6 - side.getStepX() * 0.9,
                    side.getOpposite().toYRot() + 19, 2);
            context.waitTicks(100);
            context.takeScreenshot("knot");

            Reading well = world.getServer().computeOnServer(server -> Reading.of(Groves.heartAt(server.overworld(), HEART)));
            reading(context, "lens", well, true);
            Reading ill = world.getServer().computeOnServer(server -> {
                HeartBlockEntity tree = Groves.heartAt(server.overworld(), HEART);
                tree.data().water = 0;
                tree.hurt(20, Diary.Event.CUT);
                tree.feel();
                return Reading.of(tree);
            });
            reading(context, "lens_ill", ill, true);
            reading(context, "slice", well, false);

            context.runOnClient(mc -> SettingsScreen.open());
            context.waitTicks(5);
            context.takeScreenshot("settings");
            context.clickScreenButton("nerotrees.settings.leaves");
            point(context, 0.5, 0.45);
            context.waitTicks(20);
            context.takeScreenshot("settings_leaves_off");
            boolean off = context.computeOnClient(mc -> !TreeSettings.leaves());
            context.clickScreenButton("nerotrees.settings.leaves");
            context.clickScreenButton("nerotrees.screen.done");
            if (!off || !context.computeOnClient(mc -> TreeSettings.leaves())) {
                throw new AssertionError("the switch does nothing");
            }

            world.getServer().runCommand("gamemode creative @a");
            world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().forEach(player -> {
                player.getInventory().setItem(0, new ItemStack(RingContent.RING_LENS.get()));
                player.getInventory().setItem(1, RingSliceItem.of(well));
                player.getInventory().setItem(2, new ItemStack(RingContent.WHISPER_KNOT.get()));
            }));
            context.runOnClient(mc -> mc.gui.hud.toggle());
            context.waitTicks(20);
            context.takeScreenshot("items");
            context.runOnClient(mc -> mc.gui.hud.toggle());
        }
    }

    private static void reading(ClientGameTestContext context, String name, Reading reading, boolean standing) {
        context.runOnClient(mc -> ReadingScreen.open(reading, standing));
        point(context, 0.01, 0.01);
        context.waitTicks(5);
        context.takeScreenshot(name);
        if (standing) {
            context.clickScreenButton("nerotrees.reading.memories");
        }
        point(context, 0.38, 0.42);
        context.waitTicks(5);
        context.takeScreenshot(name + "_ring");
        point(context, 0.7, 0.5);
        context.waitTicks(5);
        context.takeScreenshot(name + "_memory");
        context.clickScreenButton("nerotrees.screen.done");
        context.waitTicks(2);
    }

    private static void point(ClientGameTestContext context, double x, double y) {
        context.getInput().setCursorPos(1280 * x, 720 * y);
    }

    private static void remember(TreeData tree) {
        tree.lived = 96;
        Diary diary = tree.diary;
        diary.fill(List.of());
        diary.add(Diary.Event.PLANTED, 0, "");
        diary.add(Diary.Event.SPROUTED, 1, "");
        diary.add(Diary.Event.NEIGHBOUR, 1, "nerotrees:airbloom");
        diary.add(Diary.Event.SAPLING, 3, "");
        diary.add(Diary.Event.WATERED, 5, "");
        diary.add(Diary.Event.WATERED, 6, "");
        diary.add(Diary.Event.MATURED, 8, "");
        diary.add(Diary.Event.BLOOM, 11, "");
        diary.add(Diary.Event.DROUGHT, 17, "");
        diary.add(Diary.Event.WATER, 21, "");
        diary.add(Diary.Event.ORE, 26, "minecraft:iron_ore");
        diary.add(Diary.Event.ELDER, 30, "");
        diary.add(Diary.Event.GRAFT, 41, "nerotrees:lantern_willow");
        diary.add(Diary.Event.LIGHTNING, 52, "");
        diary.add(Diary.Event.HEALED, 53, "");
        diary.add(Diary.Event.CUT, 66, "");
        diary.add(Diary.Event.HAPPY, 75, "");
        diary.add(Diary.Event.WALK, 90, "");
    }

    /** Two knots on the trunk, one above the other; only the lower one has something to say. */
    private static BlockPos knots(HeartBlockEntity tree) {
        for (int cell : tree.plan().order()) {
            BlockPos log = tree.posOf(cell);
            if (Voxel.part(tree.plan().voxel(cell)) != Part.LOG || Voxel.limb(tree.plan().voxel(cell)) != 0
                    || log.getY() < HEART.getY() + 1) {
                continue;
            }
            for (Direction side : List.of(Direction.SOUTH, Direction.EAST, Direction.WEST)) {
                BlockPos at = log.relative(side);
                BlockState knot = RingContent.WHISPER_KNOT.get().defaultBlockState().setValue(BlockStateProperties.FACING, side);
                if (tree.getLevel().getBlockState(at).isAir() && tree.getLevel().getBlockState(at.above()).isAir()
                        && knot.canSurvive(tree.getLevel(), at.above())) {
                    tree.getLevel().setBlockAndUpdate(at, knot.setValue(WhisperKnotBlock.WHISPER, Whisper.ELDER));
                    tree.getLevel().setBlockAndUpdate(at.above(), knot.setValue(WhisperKnotBlock.WHISPER, Whisper.READY));
                    return at;
                }
            }
        }
        throw new AssertionError("no place for a knot");
    }
}
