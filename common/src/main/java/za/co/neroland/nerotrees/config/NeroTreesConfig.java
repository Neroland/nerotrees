package za.co.neroland.nerotrees.config;

import za.co.neroland.nerolandcore.config.ConfigManager;
import za.co.neroland.nerolandcore.config.ConfigSchema;
import za.co.neroland.nerolandcore.config.ConfigValue;

import za.co.neroland.nerotrees.NeroTreesCommon;

/**
 * NeroTrees config schema, built on Neroland Core's config framework (file {@code config/nerotrees.properties},
 * hot-reloadable via {@code /neroland config reload}). Registered once from {@link NeroTreesCommon#init()},
 * before anything else; every other subsystem reads it, including telemetry's opt-out flag.
 *
 * <p><b>POPIA/GDPR:</b> {@code telemetryEnabled} is deliberately <b>not</b> server-authoritative: anonymous
 * crash reporting is a per-client opt-out that a server must never force on or off.
 */
public final class NeroTreesConfig {

    public static final ConfigSchema SCHEMA =
            ConfigSchema.create(NeroTreesCommon.MOD_ID, "NeroTrees configuration.");

    private static final ConfigValue<Boolean> TELEMETRY = SCHEMA.bool(
            "telemetryEnabled", true, false,
            "send anonymous, NeroTrees-only crash reports (Sentry, EU servers) - ON by default. Sends the "
                    + "stack trace, mod/MC/loader/OS/Java versions and your other installed mods' ids "
                    + "and versions; never your IP, username, UUID, position, world data or chat; file paths "
                    + "are scrubbed of your account name. Set false to opt out of all of it (takes effect "
                    + "on restart). See PRIVACY.md");

    private static final ConfigValue<Integer> GROWTH_SPEED = SCHEMA.intRange(
            "growthSpeedPercent", 100, 1, 10_000, true,
            "how fast living trees grow, in percent (100 = an elder after 30 days of good care)");
    private static final ConfigValue<Integer> BLOCKS_PER_TICK = SCHEMA.intRange(
            "growthBlocksPerTick", 40, 1, 400, true,
            "the most blocks all living trees together may change in one tick; lower it on a slow server");
    private static final ConfigValue<Integer> CATCH_UP = SCHEMA.intRange(
            "catchUpDays", 7, 0, 100, true,
            "how many days a tree makes up for when its part of the world was not loaded");

    private static final ConfigValue<Integer> WILD_ANCESTORS = SCHEMA.intRange(
            "wildAncestorChunks", 48, 0, 1_000, true,
            "how far apart wild Ancestors stand, in chunks: at most one in a square of this side (0 = none, else at "
                    + "least 18). Only new parts of the world change");

    private static final ConfigValue<Integer> WILD = SCHEMA.intRange(
            "wildTreeOneInChunks", 6, 0, 1_000, true,
            "how rare living trees are in new forest chunks: about one in this many (0 = none). Only new parts of the "
                    + "world change");
    private static final ConfigValue<Boolean> LEAF_GIFTS = SCHEMA.bool(
            "ordinaryLeafGifts", true, true,
            "small gifts from the leaves of ordinary trees, such as more apples from oak; false turns all of them off");

    private static final ConfigValue<Integer> GROVE_RETENTION = SCHEMA.intRange(
            "groveRetentionDays", 365, 1, 3_650, true,
            "how many days a Grovekeeper's Stone stays its owner's after they were last online; then the stone is "
                    + "nobody's and the player id is deleted");

    private NeroTreesConfig() {
    }

    /**
     * Whether anonymous NeroTrees-only crash reporting is on (default true, opt-out). Read once at bootstrap by
     * {@code NeroTreesTelemetry.init()}; changes take effect on restart.
     */
    public static boolean isTelemetryEnabled() {
        return TELEMETRY.get();
    }

    /** 1 for the usual speed. */
    public static float growthSpeed() {
        return GROWTH_SPEED.get() / 100F;
    }

    public static int growthBlocksPerTick() {
        return BLOCKS_PER_TICK.get();
    }

    public static long catchUpTicks() {
        return CATCH_UP.get() * 24_000L;
    }

    /** New forest chunks for each wild tree; 0 is none. */
    public static int wildTreeOneIn() {
        return WILD.get();
    }

    public static boolean leafGifts() {
        return LEAF_GIFTS.get();
    }

    public static int groveRetentionDays() {
        return GROVE_RETENTION.get();
    }

    /** Registers the schema with Core's ConfigManager. Called once from common init. */
    public static void init() {
        ConfigManager.register(SCHEMA);
    }

    /** The side of the square that has at most one wild Ancestor, in chunks; 0 is none. */
    public static int wildAncestorChunks() {
        return WILD_ANCESTORS.get();
    }
}
