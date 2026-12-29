package za.co.neroland.nerotrees.client;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.resources.Identifier;

import it.unimi.dsi.fastutil.ints.IntArrayList;

import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.gift.Tones;
import za.co.neroland.nerotrees.grow.Cells;
import za.co.neroland.nerotrees.grow.Part;
import za.co.neroland.nerotrees.grow.Plan;
import za.co.neroland.nerotrees.grow.Voxel;
import za.co.neroland.nerotrees.heart.Woken;
import za.co.neroland.nerotrees.species.Species;

/** The bark of a tree that drinks ore glows in the colour of the metal, and the glow climbs from the roots. */
final class OreSap implements TreeLayer {

    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(NeroTreesCommon.MOD_ID, "textures/entity/ore_sap.png");
    private static final double SEEN = 40;
    private static final double EVERY = 2;
    private static final int HIGHEST = 12;
    private static final int WIDEST = 6;
    private static final int MOST = 160;
    /** Just off the bark. */
    private static final float OFF = 0.506F;
    private static final int[][] SIDES = {{0, -1}, {0, 1}, {1, 0}, {-1, 0}};

    /** The faces with sap on them: the place, then the side. */
    private final Map<Plan, int[]> faces = new WeakHashMap<>();

    @Override
    public void draw(ClientTree tree, double ticks, Canvas out) {
        int metal = tree.heart().data().metal;
        Plan plan = tree.plan();
        Woken woken = tree.heart().data().woken;
        if (metal <= 0 && woken == null || plan == null || tree.away() > SEEN) {
            return;
        }
        // It pulses slowly: nobody sees that it only moves on every other tick.
        if (tree.sappedFor != plan || ticks < tree.sapped || ticks - tree.sapped >= EVERY) {
            tree.sappedFor = plan;
            tree.sapped = ticks;
            tree.sap.clear();
            glow(tree, plan, metal, ticks, tree.sap);
        }
        out.also(tree.sap);
    }

    private void glow(ClientTree tree, Plan plan, int metal, double ticks, Canvas out) {
        int[] all = faces.computeIfAbsent(plan, OreSap::find);
        Canvas.Pen pen = out.pen(TEXTURE, true, Canvas.BRIGHT);
        Species species = metal > 0 ? null : tree.heart().species();
        // A woken tree drinks no ore: the sap itself shows, in the colour of its own kind.
        int colour = species == null ? Tones.metal(Math.max(0, metal - 1)) : species.sap();
        for (int i = 0; i < all.length; i += 2) {
            int cell = all[i];
            int[] side = SIDES[all[i + 1]];
            int y = Cells.y(cell);
            double pulse = 0.62 + 0.38 * Math.sin((TreeSettings.reducedMotion() ? 0 : ticks * 0.08) - y * 0.9);
            pen.colour((int) (pulse * 235) << 24 | colour);
            face(pen, Cells.x(cell), y, Cells.z(cell), side[0], side[1]);
        }
    }

    private static void face(Canvas.Pen pen, float x, float y, float z, int dx, int dz) {
        float cx = x + dx * OFF;
        float cz = z + dz * OFF;
        // Along the face, to the right for somebody who looks at it.
        float ax = dz * 0.5F;
        float az = -dx * 0.5F;
        pen.facing(dx, 0, dz)
                .corner(cx - ax, y - 0.5F, cz - az, 0, 1).corner(cx + ax, y - 0.5F, cz + az, 1, 1)
                .corner(cx + ax, y + 0.5F, cz + az, 1, 0).corner(cx - ax, y + 0.5F, cz - az, 0, 0);
    }

    private static int[] find(Plan plan) {
        IntArrayList out = new IntArrayList();
        for (int y = 1; y <= HIGHEST; y++) {
            for (int x = -WIDEST; x <= WIDEST; x++) {
                for (int z = -WIDEST; z <= WIDEST; z++) {
                    int cell = Cells.at(x, y, z);
                    int voxel = plan.voxel(cell);
                    if (voxel < 0 || Voxel.part(voxel) != Part.LOG && Voxel.part(voxel) != Part.WOOD) {
                        continue;
                    }
                    for (int side = 0; side < SIDES.length; side++) {
                        // The same columns all the way up, so that it runs in streaks.
                        if (!plan.has(Cells.move(cell, SIDES[side][0], 0, SIDES[side][1]))
                                && Cells.chance(7, x, side, z) < 0.6F - y * 0.025F && out.size() < MOST * 2) {
                            out.add(cell);
                            out.add(side);
                        }
                    }
                }
            }
        }
        return out.toIntArray();
    }
}
