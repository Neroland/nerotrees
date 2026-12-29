package za.co.neroland.nerotrees.ancestor;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.nbt.CompoundTag;

import za.co.neroland.nerotrees.compat.Tags;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.roots.Roots;

/** What lies below an Ancestor whose roots are open: its rooms, for a floor plan. Worked out once for each loaded tree. */
public final class Below {

    private static final Map<HeartBlockEntity, List<Roots.Place>> KNOWN = new WeakHashMap<>();

    private Below() {
    }

    /** The rooms of {@code tree}, measured from its Heart; none when it is no Ancestor, or not open yet. */
    public static List<Roots.Place> rooms(HeartBlockEntity tree) {
        CompoundTag kept = Tags.part(tree.data().more, Opening.KEPT);
        if (kept.isEmpty() || Tags.number(kept, "step", 0) < Opening.DONE) {
            return List.of();
        }
        return KNOWN.computeIfAbsent(tree, t -> {
            AncestorStory story = AncestorStory.load(Tags.part(kept, "story"));
            return story == null ? List.of() : new Roots(story.plan()).places();
        });
    }

    public static void forget() {
        KNOWN.clear();
    }
}
