package za.co.neroland.nerotrees.network;

import za.co.neroland.nerotrees.rings.Reading;

/**
 * Where clientbound payloads land. Common code only sees this interface; the client installs its implementation from
 * its client entry point, so no client class loads on a dedicated server. Until then every payload is ignored.
 */
public interface ClientSink {

    ClientSink NONE = new ClientSink() { };

    /** Every species of this server. */
    default void species(SpeciesPayload payload) {
    }

    /** What a tree that falls or walks looks like. */
    default void move(MovePayload payload) {
    }

    /** A line about a tree, on the screen for a moment. */
    default void notice(NoticePayload payload) {
    }

    /** Shows the rings of a tree. @param standing whether it still stands, seen through a Ring Lens */
    default void reading(Reading reading, boolean standing) {
    }

    /** The installed sink. */
    final class Holder {
        private static volatile ClientSink sink = NONE;

        private Holder() {
        }

        public static ClientSink get() {
            return sink;
        }

        public static void install(ClientSink next) {
            sink = next == null ? NONE : next;
        }
    }
}
