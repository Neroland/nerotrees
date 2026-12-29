package za.co.neroland.nerotrees.job;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;

import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.TreeData;
import za.co.neroland.nerotrees.registry.content.GiftContent;
import za.co.neroland.nerotrees.species.SpeciesCatalog;

/** Larder Tree: on Luna it turns pale and bears wheels of cheese, whatever its age. Anywhere else it is itself again. */
final class Moonwheel implements Job {

    /** Nerospace's moon. The name of a world is all that is asked, so the mod need not be there. */
    private static final String LUNA = "nerospace:luna";
    private static final Identifier KIND = Identifier.fromNamespaceAndPath(NeroTreesCommon.MOD_ID, GiftContent.MOONWHEEL);

    @Override
    public void thinks(ServerLevel level, HeartBlockEntity tree) {
        turn(level, tree);
    }

    @Override
    public void ends(ServerLevel level, HeartBlockEntity tree) {
        if (!tree.isRemoved()) {
            turn(level, tree);
        }
    }

    private static void turn(ServerLevel level, HeartBlockEntity tree) {
        TreeData data = tree.data();
        boolean moon = level.dimension().identifier().toString().equals(LUNA);
        if (SpeciesCatalog.of(level).get(KIND) == null || data.species.equals(KIND)) {
            return;
        }
        if (moon && !data.leaves.equals(KIND) && data.leaves.equals(data.species)) {
            tree.setCross(KIND, KIND);
        } else if (!moon && data.leaves.equals(KIND) && data.gift.equals(KIND)) {
            tree.setCross(data.species, data.species);
        }
    }
}
