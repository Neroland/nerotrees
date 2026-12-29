package za.co.neroland.nerotrees.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;

import net.neoforged.fml.ModList;

import za.co.neroland.nerolandcore.energy.NeroEnergyStorage;
import za.co.neroland.nerolandcore.platform.EnergyLookup;
import za.co.neroland.nerotrees.compat.Siblings;
import za.co.neroland.nerotrees.grow.Boughs;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.TreeData;
import za.co.neroland.nerotrees.move.Refusal;
import za.co.neroland.nerotrees.move.Walking;

/** What trees do for fields and machines, with and without the other Neroland mods. */
final class TieTests {

    private TieTests() {
    }

    private static void place(Field field, String species) {
        field.check(Groves.place(field.level, field.heart, TreeData.at(Field.species(species), 5, Stage.ELDER), true) != null,
                species + " cannot be placed");
    }

    /** Wheat beside an elder grows by the elder alone: nothing else ticks it. */
    static void anElderHelpsAField(GameTestHelper helper) {
        Field field = Field.alone(helper);
        field.steps().now(() -> {
            field.level.getGameRules().set(GameRules.RANDOM_TICK_SPEED, 0, field.level.getServer());
            place(field, "heartoak");
            for (int x = -10; x <= 10; x++) {
                for (int z = 5; z <= 10; z++) {
                    BlockPos pos = field.heart.offset(x, 0, z);
                    if (field.level.getBlockState(pos).isAir()) {
                        field.level.setBlockAndUpdate(pos.below(), Blocks.FARMLAND.defaultBlockState());
                        field.level.setBlockAndUpdate(pos, Blocks.WHEAT.defaultBlockState());
                        field.level.setBlockAndUpdate(pos.above(4), Blocks.GLOWSTONE.defaultBlockState());
                    }
                }
            }
        }).then(() -> grown(field) > 1).now(() ->
                field.level.getGameRules().set(GameRules.RANDOM_TICK_SPEED, 3, field.level.getServer())).start();
    }

    private static int grown(Field field) {
        int grown = 0;
        for (BlockPos pos : BlockPos.betweenClosed(field.heart.offset(-10, 0, 5), field.heart.offset(10, 0, 10))) {
            BlockState state = field.level.getBlockState(pos);
            grown += state.is(Blocks.WHEAT) ? state.getValue(CropBlock.AGE) : 0;
        }
        return grown;
    }

    /** With NeroTech there is a battery to fill; without them the palm just stands by its lava. */
    static void aPalmGivesItsHeat(GameTestHelper helper) {
        Field field = Field.alone(helper);
        BlockPos[] battery = new BlockPos[1];
        field.steps().now(() -> {
            place(field, "emberpalm");
            field.level.setBlockAndUpdate(field.heart.offset(3, -1, 1), Blocks.MAGMA_BLOCK.defaultBlockState());
            Identifier id = Identifier.fromNamespaceAndPath("nerotech", "battery_bank");
            for (BlockPos pos : BlockPos.betweenClosed(field.heart.offset(-2, 0, -2), field.heart.offset(2, 2, 2))) {
                if (BuiltInRegistries.BLOCK.containsKey(id) && field.level.getBlockState(pos).isAir()) {
                    battery[0] = pos.immutable();
                    field.level.setBlockAndUpdate(battery[0], BuiltInRegistries.BLOCK.getValue(id).defaultBlockState());
                    break;
                }
            }
            field.check(battery[0] != null || !ModList.get().isLoaded("nerotech"),
                    id + " was not placed");
        }).then(() -> field.tree().data().more.getIntOr("heat", 0) == 1).then(() -> {
            if (battery[0] == null) {
                return true;
            }
            NeroEnergyStorage storage = EnergyLookup.INSTANCE.find(field.level, battery[0], null);
            field.check(storage != null, "the battery has no energy");
            return storage.getAmount() > 0;
        }).start();
    }

    /** What another mod reads from our data is there while that mod is. */
    static void siblingsKnowTheTrees(GameTestHelper helper) {
        Field field = Field.alone(helper);
        field.steps().now(() -> {
            ItemStack seed = new ItemStack(BuiltInRegistries.ITEM.getValue(Field.species("heartoak_seed")));
            field.check(tagged(seed, "nerostorage", "pouch/seeds"), "the seed pouch refuses a tree seed");
            ItemStack nut = new ItemStack(BuiltInRegistries.ITEM.getValue(Field.species("ember_nut")));
            field.check(tagged(nut, "nerotech", "bio_fuels"), "an ember nut is no fuel");
            boolean cooled = field.level.recipeAccess().getRecipes().stream().anyMatch(
                    r -> r.id().identifier().getPath().equals("compat/nerotech/reacting_cryo_coolant_from_frost_cones"));
            field.check(cooled == ModList.get().isLoaded("nerotech"), "the coolant recipe: " + cooled);

            Identifier tree = Field.species("test");
            Siblings.terraform(field.level, tree, field.heart, 8, 1);
            Siblings.barren(field.level, tree);
            field.check(Siblings.scrub(field.level, field.heart, 5) >= 0, "less than nothing was scrubbed");
            field.check(Siblings.mayOpen(field.player, field.level, field.heart), "a door of nobody is shut");
            Siblings.goodDay(field.level, field.heart, 1);
            Siblings.offerBough(field.level, field.heart);
            field.check(Siblings.failed().isEmpty(), "these answer differently: " + Siblings.failed());
        }).start();
    }

    /** A nest on a bough: the tree leaves it alone when it mends itself, and does not walk off with it. */
    static void aNestStays(GameTestHelper helper) {
        Field field = Field.alone(helper);
        Identifier id = Identifier.fromNamespaceAndPath("nerocreatures", "wild_nest");
        if (!BuiltInRegistries.BLOCK.containsKey(id)) {
            field.check(!ModList.get().isLoaded("nerocreatures"), "there is no " + id);
            helper.succeed();
            return;
        }
        BlockState nest = BuiltInRegistries.BLOCK.getValue(id).defaultBlockState();
        BlockPos[] at = new BlockPos[1];
        Refusal[] why = new Refusal[1];
        field.steps().now(() -> {
            place(field, "strider_elm");
            HeartBlockEntity tree = field.tree();
            int[] boughs = Boughs.of(tree.plan());
            field.check(boughs.length > 0, "no bough is free");
            at[0] = tree.posOf(boughs[boughs.length / 2]);
            field.level.setBlockAndUpdate(at[0], nest);
            field.sleep(3);
        }).then(() -> field.tree().data().thought > field.level.getGameTime() - 200).then(() -> !field.tree().growing())
                .now(() -> {
                    field.check(field.level.getBlockState(at[0]).is(nest.getBlock()), "the tree grew over the nest");
                    new Walking.Call(field.level, field.tree(), field.heart.offset(10, 0, 0), pos -> true)
                            .refuses(refusal -> why[0] = refusal).go();
                }).then(() -> why[0] != null).now(() -> {
                    field.check(why[0] == Refusal.NEST, "it stays because of " + why[0]);
                    field.level.setBlockAndUpdate(at[0], Blocks.AIR.defaultBlockState());
                    Groves.clear(field.level, field.tree());
                }).start();
    }

    private static boolean tagged(ItemStack stack, String mod, String tag) {
        return stack.is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,
                Identifier.fromNamespaceAndPath(mod, tag)));
    }
}
