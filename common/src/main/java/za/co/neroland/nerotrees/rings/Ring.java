package za.co.neroland.nerotrees.rings;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.heart.Diary;

/**
 * One ring of a trunk.
 *
 * @param event   what gave it its colour; null for a quiet season
 * @param day     the day of the tree's life it began on
 * @param width   how much it grew, 1 to 5
 * @param entries which entries of the diary it stands for, by their number
 */
public record Ring(Diary.@Nullable Event event, int day, int width, List<Integer> entries) {

    private static final int WOOD = 0xE3BC8A;

    /** {@code 0xRRGGBB}. */
    public int colour() {
        return event == null ? WOOD : colour(event);
    }

    /** The colour an event leaves in the wood, the same for every species. */
    public static int colour(Diary.Event event) {
        return switch (event) {
            case PLANTED, SPROUTED, SAPLING, MATURED, ELDER, ANCESTOR -> 0xFFB347;
            case BLOOM -> 0xFF9BC4;
            case DROUGHT -> 0xF3E3B0;
            case WATER, WATERED -> 0x5AB0F0;
            case CUT -> 0xE2525A;
            case FIRE -> 0xF0642E;
            case LIGHTNING -> 0xFFE45C;
            case HEALED -> 0x8FE3B0;
            case GRAFT -> 0xD45FD0;
            case ORE -> 0x3FC6C0;
            case WALK -> 0x7A7BE8;
            case FED -> 0x7ED05A;
            case HAPPY -> 0xB4E860;
            case NEIGHBOUR -> 0x4FC08E;
            case WOKEN -> 0xFFF3DC;
        };
    }

    /** How much a tree grew then: little without water, a lot when it was well. */
    static int width(Diary.Event event) {
        return switch (event) {
            case DROUGHT, CUT, FIRE, LIGHTNING -> 2;
            case HAPPY, FED, WATER, WATERED -> 5;
            case BLOOM, ELDER, ANCESTOR -> 4;
            default -> 3;
        };
    }

    /** What is kept when there are more events than rings: the ages of a tree last of all to go. */
    static int weight(Diary.@Nullable Event event) {
        if (event == null) {
            return 0;
        }
        return switch (event) {
            case ELDER, ANCESTOR, LIGHTNING, GRAFT, WOKEN -> 5;
            case FIRE, WALK, MATURED, SAPLING -> 4;
            case CUT, DROUGHT, ORE, PLANTED, SPROUTED -> 3;
            case BLOOM, NEIGHBOUR, HEALED -> 2;
            case HAPPY, WATER, WATERED, FED -> 1;
        };
    }
}
