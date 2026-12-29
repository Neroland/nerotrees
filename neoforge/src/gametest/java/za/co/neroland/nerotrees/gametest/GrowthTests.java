package za.co.neroland.nerotrees.gametest;

import java.util.Iterator;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;

import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.block.LivingBlock;
import za.co.neroland.nerotrees.grow.Part;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.grow.Voxel;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.TreeData;
import za.co.neroland.nerotrees.registry.content.SpeciesContent;

final class GrowthTests {

    private GrowthTests() {
    }

    /** A seed planted by hand becomes an elder by itself, a few blocks a tick, and stands there block for block. */
    static void seedBecomesAnElder(GameTestHelper helper) {
        Field field = new Field(helper);
        int[] rests = new int[1];
        field.steps().now(() -> {
            ItemStack seed = new ItemStack(SpeciesContent.of("heartoak").seed().get());
            field.use(seed, field.heart.below());
            field.check(seed.isEmpty(), "the seed is still in the hand");
            field.check(field.tree().data().stage == Stage.SEED, "it is not a seed");
            field.use(new ItemStack(Items.BONE_MEAL), field.heart);
            field.check(field.tree().data().age > 0.2F, "bone meal does not feed it");
        }).then(() -> {
            HeartBlockEntity tree = field.tree();
            if (tree.data().stage == Stage.ELDER) {
                return true;
            }
            if (!tree.growing() && tree.data().thought != 0 && ++rests[0] % 100 == 0) {
                field.sleep(3);
            }
            return false;
        }).then(() -> !field.tree().growing() && field.tree().data().shown == Stage.GROWN).now(() -> {
            HeartBlockEntity tree = field.tree();
            field.check(tree.data().blooms >= 3, "it never bloomed");
            field.check(tree.data().water > 0, "it does not drink from the water beside it");
            field.whole("the elder");
            BlockPos leaf = null;
            for (int cell : tree.plan().order()) {
                leaf = Voxel.part(tree.plan().voxel(cell)) == Part.LEAF ? tree.posOf(cell) : leaf;
            }
            field.check(Groves.treeAt(field.level, leaf) == tree, "a leaf does not find its tree");
            // Saved and read again it is the same tree.
            CompoundTag saved = tree.save();
            field.check(TreeData.load(saved).save().equals(saved), "it does not come back from a save");
            CompoundTag whole = tree.saveWithFullMetadata(field.level.registryAccess());
            BlockEntity again = BlockEntity.loadStatic(tree.getBlockPos(), tree.getBlockState(), whole,
                    field.level.registryAccess());
            field.check(again instanceof HeartBlockEntity heart && heart.save().equals(saved), "the Heart loses its data");
        }).start();
    }

    static void everySpeciesStands(GameTestHelper helper) {
        Field field = new Field(helper);
        Iterator<String> names = SpeciesContent.SPECIES.iterator();
        field.steps().then(() -> {
            String name = names.next();
            TreeData data = TreeData.at(Field.species(name), 77 + name.hashCode(), Stage.ELDER);
            HeartBlockEntity tree = Groves.place(field.level, field.heart, data, true);
            field.check(tree != null, name + " cannot be placed");
            NeroTreesCommon.LOGGER.info("[NeroTrees] {}: {} blocks, {} high, {} deep, {} wide, face {}", name,
                    tree.plan().size(), tree.plan().height(), tree.plan().lowest(), tree.plan().width(), tree.plan().face());
            field.whole(name);
            field.unshaded(name);
            Groves.clear(field.level, tree);
            int left = field.living();
            field.check(left == 0, name + ": " + left + " blocks left behind");
            // The ground its roots took is put back for the next one.
            field.each((pos, y) -> {
                if (pos.getY() < field.heart.getY() && field.level.getBlockState(pos).isAir()) {
                    field.level.setBlockAndUpdate(pos, Blocks.DIRT.defaultBlockState());
                }
            });
            return !names.hasNext();
        }).start();
    }

    /** However its crown turns out, a tree never takes its own leaves for a roof: it would not grow any more. */
    static void noTreeShadesItself(GameTestHelper helper) {
        Field field = new Field(helper);
        int[] turn = new int[1];
        field.steps().then(() -> {
            int at = turn[0]++;
            String name = SpeciesContent.SPECIES.get(at % SpeciesContent.SPECIES.size());
            Stage stage = at / SpeciesContent.SPECIES.size() % 2 == 0 ? Stage.SAPLING : Stage.MATURE;
            HeartBlockEntity tree = Groves.place(field.level, field.heart, TreeData.at(Field.species(name), at * 31L, stage), true);
            field.check(tree != null, name + " cannot be placed");
            field.unshaded(name + " " + at);
            Groves.clear(field.level, tree);
            field.each((pos, y) -> {
                if (pos.getY() < field.heart.getY() && field.level.getBlockState(pos).isAir()) {
                    field.level.setBlockAndUpdate(pos, Blocks.DIRT.defaultBlockState());
                }
            });
            return turn[0] == 6 * SpeciesContent.SPECIES.size();
        }).start();
    }

    /** A graft, crossed leaves, another species, a wound that heals. */
    static void aTreeChanges(GameTestHelper helper) {
        Field field = new Field(helper);
        BlockPos[] cut = new BlockPos[1];
        field.steps().now(() -> {
            Groves.place(field.level, field.heart, TreeData.at(Field.species("heartoak"), 5, Stage.MATURE), true);
            field.whole("the first");
            field.check(field.tree().addGraft(Field.species("frostspire")), "it takes no graft");
        }).then(() -> !field.tree().growing()).now(() -> {
            field.whole("with a graft");
            field.check(field.count("frostspire_leaves") > 10, "the graft has no leaves");
            field.tree().setCross(Field.species("voidbloom"), Field.species("larder_tree"));
        }).then(() -> !field.tree().growing()).now(() -> {
            field.whole("crossed");
            field.check(field.count("voidbloom_leaves") > 100, "the leaves are not the other's");
            field.check(field.count("heartoak_leaves") == 0, "old leaves are left");
            field.tree().setSpecies(Field.species("chimewood"));
        }).then(() -> !field.tree().growing()).now(() -> {
            field.whole("another species");
            field.check(field.tree().data().species.getPath().equals("chimewood"), "it is the old species");
            HeartBlockEntity tree = field.tree();
            for (int cell : tree.plan().order()) {
                if (cut[0] == null && Voxel.part(tree.plan().voxel(cell)) == Part.LOG && tree.posOf(cell).getY() > field.heart.getY() + 3) {
                    cut[0] = tree.posOf(cell);
                }
            }
            field.player.snapTo(cut[0].getX() + 1.5, cut[0].getY(), cut[0].getZ() + 0.5, 90, 0);
            // Else the whole tree would fall.
            field.player.setShiftKeyDown(true);
            field.check(field.player.gameMode.destroyBlock(cut[0]), "the log does not break");
        }).then(() -> field.tree().data().hurt > 0).now(() -> {
            field.check(!(field.level.getBlockState(cut[0]).getBlock() instanceof LivingBlock), "the cut is gone at once");
            field.sleep(1);
        }).then(() -> field.tree().data().hurt == 0).then(() -> field.level.getBlockState(cut[0]).getBlock() instanceof LivingBlock)
                .then(() -> !field.tree().growing()).now(() -> field.whole("mended")).start();
    }

    /** Without its Heart the leaves fall and the wood stays. */
    static void aTreeDies(GameTestHelper helper) {
        Field field = new Field(helper);
        field.steps().now(() -> {
            Groves.place(field.level, field.heart, TreeData.at(Field.species("lantern_willow"), 9, Stage.SAPLING), true);
            field.check(field.count("lantern_willow_leaves") > 20, "it has no leaves");
            // Else the whole tree would fall.
            field.player.setShiftKeyDown(true);
            field.check(field.player.gameMode.destroyBlock(field.heart), "the Heart does not break");
        }).then(() -> field.count("lantern_willow_leaves") + field.count("lantern_willow_strand") == 0).now(() -> {
            field.check(field.count("lantern_willow_log") + field.count("lantern_willow_wood") > 5, "the wood is gone too");
            field.check(Groves.heartAt(field.level, field.heart) == null, "the Heart is still there");
        }).start();
    }
}
