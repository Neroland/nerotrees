package za.co.neroland.nerotrees.forest;

import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;

/**
 * How a grove is named outside the game: twelve letters and digits that say nothing about it and are worth nothing after
 * the next server start.
 */
public final class GroveHandles {

    public static final int LENGTH = 12;

    private static volatile byte[] salt = fresh();

    private GroveHandles() {
    }

    private static byte[] fresh() {
        byte[] bytes = new byte[16];
        new SecureRandom().nextBytes(bytes);
        return bytes;
    }

    /** Every handle given out before is worth nothing from now on. */
    public static void rotate() {
        salt = fresh();
    }

    public static String of(GroveView grove) {
        return of(grove.id());
    }

    public static String of(long id) {
        try {
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            sha.update(salt);
            sha.update(ByteBuffer.allocate(8).putLong(id).array());
            return HexFormat.of().formatHex(sha.digest()).substring(0, LENGTH);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is missing", e);
        }
    }
}
