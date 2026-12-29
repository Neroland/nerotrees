package za.co.neroland.nerotrees.job;

import net.minecraft.server.level.ServerLevel;

import za.co.neroland.nerotrees.heart.HeartBlockEntity;

/** What one species does for you besides its gift. Only grown trees that are not wounded work, on the server thread. */
interface Job {

    /** Every five seconds or so. */
    default void thinks(ServerLevel level, HeartBlockEntity tree) {
    }

    /** Every second. Nothing expensive. */
    default void second(ServerLevel level, HeartBlockEntity tree, boolean elder) {
    }

    /** The tree is gone, or does not work any more. */
    default void ends(ServerLevel level, HeartBlockEntity tree) {
    }

    /** Whether it has what it drinks without water near it. Also asked for young trees. */
    default boolean waters(HeartBlockEntity tree) {
        return false;
    }

    /** How fast its gifts ripen; 1 is usual. */
    default float gifts(HeartBlockEntity tree) {
        return 1;
    }
}
