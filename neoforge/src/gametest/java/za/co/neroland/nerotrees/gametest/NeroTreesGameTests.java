package za.co.neroland.nerotrees.gametest;

import java.util.function.Consumer;

import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Development-only server GameTests (NeoForge 26.4.1). Each test function has a {@code test_instance} file of the same
 * name. Run with {@code gradlew :neoforge:26.4.1:runGameTestServer}.
 */
@Mod(NeroTreesGameTests.MOD_ID)
public final class NeroTreesGameTests {

    public static final String MOD_ID = "nerotrees_gametest";

    private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, MOD_ID);

    static {
        FUNCTIONS.register("seed_becomes_an_elder", () -> GrowthTests::seedBecomesAnElder);
        FUNCTIONS.register("every_species_stands", () -> GrowthTests::everySpeciesStands);
        FUNCTIONS.register("a_tree_changes", () -> GrowthTests::aTreeChanges);
        FUNCTIONS.register("no_tree_shades_itself", () -> GrowthTests::noTreeShadesItself);
        FUNCTIONS.register("a_tree_dies", () -> GrowthTests::aTreeDies);
        FUNCTIONS.register("veinroot_drinks_ore", () -> GiftTests::veinrootDrinksOre);
        FUNCTIONS.register("root_hollow_gathers", () -> GiftTests::rootHollowGathers);
        FUNCTIONS.register("graft_bears_the_other", () -> GiftTests::graftBearsTheOther);
        FUNCTIONS.register("crossed_seed", () -> GiftTests::crossedSeed);
        FUNCTIONS.register("hollowheart_room", () -> GiftTests::hollowheartRoom);
        FUNCTIONS.register("sun_melon_quenches", () -> GiftTests::sunMelonQuenches);
        FUNCTIONS.register("elder_lets_go", () -> AncestorTests::elderLetsGo);
        FUNCTIONS.register("a_sapling_falls", () -> MoveTests::aSaplingFalls);
        FUNCTIONS.register("an_elm_walks_to_a_post", () -> MoveTests::anElmWalksToAPost);
        FUNCTIONS.register("a_walk_is_put_right", () -> MoveTests::aWalkIsPutRight);
        FUNCTIONS.register("a_walking_tree_is_solid", () -> MoveTests::aWalkingTreeIsSolid);
        FUNCTIONS.register("a_roof_is_no_place_for_a_tree", () -> MoveTests::aRoofIsNoPlaceForATree);
        FUNCTIONS.register("a_fall_is_put_right", () -> MoveTests::aFallIsPutRight);
        FUNCTIONS.register("a_trunk_leaves_a_slice", () -> RingTests::aTrunkLeavesASlice);
        FUNCTIONS.register("a_knot_whispers", () -> RingTests::aKnotWhispers);
        FUNCTIONS.register("a_wild_tree_joins", () -> GroveTests::aWildTreeJoins);
        FUNCTIONS.register("an_oak_wakes", () -> GroveTests::anOakWakes);
        FUNCTIONS.register("the_tender_tends", () -> GroveTests::theTenderTends);
        FUNCTIONS.register("hoppers_leave_the_tenders_stock", () -> GroveTests::hoppersLeaveTheTendersStock);
        FUNCTIONS.register("a_stone_keeps_strangers_out", () -> GroveTests::aStoneKeepsStrangersOut);
        FUNCTIONS.register("roots_touch", () -> GroveTests::rootsTouch);
        FUNCTIONS.register("leaves_give", () -> GroveTests::leavesGive);
        FUNCTIONS.register("an_elder_helps_a_field", () -> TieTests::anElderHelpsAField);
        FUNCTIONS.register("a_palm_gives_its_heat", () -> TieTests::aPalmGivesItsHeat);
        FUNCTIONS.register("siblings_know_the_trees", () -> TieTests::siblingsKnowTheTrees);
        FUNCTIONS.register("leaves_give_when_broken", () -> LeafTests::whenBroken);
        FUNCTIONS.register("wet_leaves_fill_a_bottle", () -> LeafTests::wetLeavesFillABottle);
        FUNCTIONS.register("dark_oaks_raise_mushrooms", () -> LeafTests::darkOaksRaiseMushrooms);
        FUNCTIONS.register("spruce_is_soft", () -> LeafTests::spruceIsSoft);
        FUNCTIONS.register("pale_oaks_warn", () -> LeafTests::paleOaksWarn);
        FUNCTIONS.register("larder_branches_differ", () -> GiftTests::larderBranchesDiffer);
        FUNCTIONS.register("a_door_goes_with_its_wall", () -> GiftTests::aDoorGoesWithItsWall);
        FUNCTIONS.register("only_points_at_land_with_one", () -> AncestorTests::onlyPointsAtLandWithOne);
        FUNCTIONS.register("a_nest_stays", () -> TieTests::aNestStays);
        FUNCTIONS.register("a_fall_spares_a_house", () -> MoveTests::aFallSparesAHouse);
    }

    public NeroTreesGameTests(IEventBus modEventBus) {
        FUNCTIONS.register(modEventBus);
    }
}
