package za.co.neroland.nerotrees.demo;

//? if >=26.3 {
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerolandcore.demo.DemoBuildContext;
import za.co.neroland.nerolandcore.demo.DemoFootprint;
import za.co.neroland.nerolandcore.demo.DemoModule;
import za.co.neroland.nerolandcore.demo.DemoRegistry;

import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.ancestor.RoomModel;
import za.co.neroland.nerotrees.command.Exhibits;
import za.co.neroland.nerotrees.command.GalleryLayout;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.roots.Hall;

// NeroTrees' exhibit in a Neroland Core Nero Mods Demo world: a meadow with five elders, the ages of a tree, a tree with
// grafts, the lowest room of an Ancestor cut open, ripe gifts, the machines of a grove and a barrel of seeds. The trees
// do not age, belong to nobody and nothing about a visitor is stored.
public final class NeroTreesDemoModule implements DemoModule {

    private static final int SIZE = 96;
    private static final int NORTH = 0;
    private static final int SOUTH = 2;
    private static final int PATH = 48;
    private static final List<GalleryLayout.Tree> TREES = List.of(
            tree("lantern_willow", SOUTH, Stage.ELDER, 48, 24),
            tree("emberpalm", SOUTH, Stage.ELDER, 80, 24),
            tree("veinroot", NORTH, Stage.ELDER, 16, 74),
            new GalleryLayout.Tree("larder_tree", GalleryLayout.seed(NORTH, 0), Stage.ELDER, 48, 74,
                    List.of("chimewood", "emberpalm", "voidbloom")),
            tree("heartoak", NORTH, Stage.ELDER, 80, 74),
            tree("heartoak", NORTH, Stage.SEED, 34, 43),
            tree("heartoak", NORTH, Stage.SPROUT, 37, 43),
            tree("heartoak", NORTH, Stage.SAPLING, 41, 42));

    public static void register() {
        try {
            DemoRegistry.register(new NeroTreesDemoModule());
        } catch (RuntimeException | LinkageError e) {
            NeroTreesCommon.LOGGER.warn("[NeroTrees] demo module not registered: {}", e.getClass().getSimpleName());
        }
    }

    private static GalleryLayout.Tree tree(String species, int way, Stage stage, int x, int z) {
        return new GalleryLayout.Tree(species, GalleryLayout.seed(way, 0), stage, x, z, List.of());
    }

    @Override
    public String modId() {
        return NeroTreesCommon.MOD_ID;
    }

    @Override
    public Component displayName() {
        return Component.translatable("demo.nerotrees.name");
    }

    @Override
    public Identifier icon() {
        return Exhibits.id("textures/item/heartoak_seed.png");
    }

    @Override
    public DemoFootprint footprint() {
        return DemoFootprint.of(SIZE, SIZE);
    }

    @Override
    public List<Component> guide() {
        return List.of(Component.translatable("demo.nerotrees.guide.1"), Component.translatable("demo.nerotrees.guide.2"),
                Component.translatable("demo.nerotrees.guide.3"));
    }

    @Override
    public void build(DemoBuildContext ctx) {
        meadow(ctx);
        for (GalleryLayout.Tree of : TREES) {
            HeartBlockEntity tree = Exhibits.tree(ctx.level(), at(ctx, of.x(), 1, of.z()), of);
            if (tree != null && of.stage() == Stage.ELDER) {
                boolean north = of.z() > PATH;
                if (of.species().equals("heartoak")) {
                    Exhibits.knots(ctx.level(), tree, Direction.NORTH);
                }
                sign(ctx, of.species(), of.x(), 4, north ? 58 : 39);
            }
        }
        sign(ctx, "ages", 38, 4, 44);
        room(ctx);
        gifts(ctx);
        machines(ctx);
        barrel(ctx);
    }

    // Grass with a light path along the middle.
    private static void meadow(DemoBuildContext ctx) {
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                boolean path = Math.abs(z - PATH) <= 2;
                ctx.set(at(ctx, x, 0, z), path ? Blocks.SMOOTH_SANDSTONE.defaultBlockState()
                        : Blocks.GRASS_BLOCK.defaultBlockState());
            }
        }
    }

    private static void room(DemoBuildContext ctx) {
        Map<BlockPos, BlockState> room = RoomModel.of(ctx.level(), Hall.HEART);
        BlockPos middle = at(ctx, 16, 1, 28);
        room.keySet().stream().sorted((a, b) -> Integer.compare(a.getY(), b.getY()))
                .forEach(cell -> ctx.set(middle.offset(cell), room.get(cell)));
        sign(ctx, "ancestor", 16, 4, 36);
    }

    // A beam with every gift, ripe.
    private static void gifts(DemoBuildContext ctx) {
        int from = 26;
        int many = GalleryLayout.GIFTS.size();
        for (int y = 1; y <= 3; y++) {
            ctx.set(at(ctx, from - 1, y, 53), Exhibits.state("larder_tree_log", ""));
            ctx.set(at(ctx, from + many, y, 53), Exhibits.state("larder_tree_log", ""));
        }
        for (int i = -1; i <= many; i++) {
            ctx.set(at(ctx, from + i, 4, 53), Exhibits.state("larder_tree_log", "axis=x"));
        }
        for (int i = 0; i < many; i++) {
            ctx.set(at(ctx, from + i, 3, 53), Exhibits.state(GalleryLayout.GIFTS.get(i), "ripe=true"));
        }
        sign(ctx, "gifts", from + many / 2, 7, 53);
    }

    private static void machines(DemoBuildContext ctx) {
        ctx.set(at(ctx, 62, 1, 44), Exhibits.state("grove_tender", "facing=south,lit=true"));
        ctx.set(at(ctx, 65, 1, 44), Exhibits.state("wander_post", "facing=south,lit=true"));
        ctx.set(at(ctx, 68, 1, 44), Exhibits.state("root_hollow", "facing=south,full=true"));
        sign(ctx, "machines", 65, 4, 44);
    }

    // What a visitor needs to grow, graft and look after trees of their own.
    private static void barrel(DemoBuildContext ctx) {
        BlockPos pos = at(ctx, 8, 1, 53);
        ctx.set(pos, Blocks.BARREL.defaultBlockState());
        if (ctx.level().getBlockEntity(pos) instanceof Container container) {
            int slot = 0;
            for (GalleryLayout.Tree of : TREES.subList(0, 5)) {
                container.setItem(slot++, many(of.species() + "_seed", 4));
            }
            for (String item : List.of("grafting_knife", "ring_lens", "wander_bell", "grove_ribbon")) {
                container.setItem(slot++, many(item, 1));
            }
            for (String item : List.of("chimewood_graft", "emberpalm_graft", "voidbloom_graft")) {
                container.setItem(slot++, many(item, 2));
            }
            container.setItem(slot++, new ItemStack(Items.BONE_MEAL, 64));
            container.setItem(slot, new ItemStack(Items.WATER_BUCKET));
        }
        sign(ctx, "barrel", 8, 4, 53);
    }

    private static ItemStack many(String item, int count) {
        ItemStack stack = Exhibits.item(item);
        stack.setCount(count);
        return stack;
    }

    private static void sign(DemoBuildContext ctx, String stop, int x, int y, int z) {
        ctx.guide(at(ctx, x, y, z), List.of(Component.translatable("demo.nerotrees." + stop + ".title"),
                Component.translatable("demo.nerotrees." + stop + ".try")));
    }

    private static BlockPos at(DemoBuildContext ctx, int x, int y, int z) {
        return ctx.at(x, y, z);
    }
}
//?}
