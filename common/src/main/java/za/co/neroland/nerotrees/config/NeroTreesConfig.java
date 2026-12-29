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

    private static final ConfigValue<Integer> GIFT_SPEED = SCHEMA.intRange(
            "giftSpeedPercent", 100, 1, 10_000, true,
            "how fast gifts ripen, in percent (100 = a day and a half on a content tree)");
    private static final ConfigValue<Integer> ORE_SPEED = SCHEMA.intRange(
            "oreSpeedPercent", 100, 1, 10_000, true,
            "how fast a Veinroot drinks ore, in percent (100 = one block of ore in ten minutes)");
    private static final ConfigValue<Integer> ORE_YIELD = SCHEMA.intRange(
            "oreYieldPercent", 100, 0, 1_000, true,
            "how much a Veinroot makes of one block of ore, in percent (100 = 2 raw iron for a block of iron ore)");
    private static final ConfigValue<Integer> ORE_REFILL = SCHEMA.intRange(
            "oreRefillDays", 3, 0, 1_000, true,
            "after how many days a tree fills one block of spent stone with its ore again; 0 = never");
    private static final ConfigValue<Boolean> HOLD_STRANGERS = SCHEMA.bool(
            "thornguardHoldsStrangers", false, true,
            "whether an elder Thornguard on claimed land also slows players who may not build there");
    private static final ConfigValue<Integer> WILD_ANCESTORS = SCHEMA.intRange(
            "wildAncestorChunks", 48, 0, 1_000, true,
            "how far apart wild Ancestors stand, in chunks: at most one in a square of this side (0 = none, else at "
                    + "least 18). Only new parts of the world change");
    private static final ConfigValue<Boolean> FALL = SCHEMA.bool(
            "treesFall", true, true,
            "whether a tree without a face falls as one when its trunk is cut; sneaking always cuts a single log");
    private static final ConfigValue<Integer> FALL_DAMAGE = SCHEMA.intRange(
            "fallingTreeDamage", 0, 0, 20, true,
            "how much a falling tree hurts whoever it falls on, in half hearts (0 = it only pushes)");
    private static final ConfigValue<Boolean> LINK = SCHEMA.bool(
            "linkModuleEnabled", true, true, "whether players see their own groves in the companion app");
    private static final ConfigValue<Boolean> WALK = SCHEMA.bool(
            "treesWalk", true, true, "whether elders of the species that can walk come to a Wander Bell or Post");
    private static final ConfigValue<Integer> WANDER_REACH = SCHEMA.intRange(
            "wanderReach", 64, 16, 128, true,
            "how far a Wander Bell is heard, and how far apart two Wander Posts can be, in blocks");
    private static final ConfigValue<Integer> WANDER_STAY = SCHEMA.intRange(
            "wanderPostStaySeconds", 300, 10, 86_400, true,
            "how long a tree stays at a Wander Post before it walks to the next one, in seconds");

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

    private static final ConfigValue<Integer> CROP_HELP = SCHEMA.intRange(
            "elderCropBoostPercent", 50, 0, 300, true,
            "how much faster crops grow within 10 blocks of an elder, in percent (0 = no help)");
    private static final ConfigValue<Integer> HEAT_POWER = SCHEMA.intRange(
            "emberpalmEnergyPerTick", 8, 0, 1_000, true,
            "how much Neroland energy a hot Emberpalm gives to machines beside its trunk, each tick; an elder gives "
                    + "twice as much (0 = none)");
    private static final ConfigValue<Integer> SCRUBS = SCHEMA.intRange(
            "airbloomScrubs", 3, 0, 1_000, true,
            "how much NeroTech pollution an Airbloom takes away every five seconds; an elder takes three times as much "
                    + "(0 = none)");
    private static final ConfigValue<Boolean> TERRAFORM = SCHEMA.bool(
            "airbloomTerraforms", true, true,
            "whether an Airbloom makes the ground round it friendlier on Nerospace's airless worlds");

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

    /** 1 for the usual speed. */
    public static float giftSpeed() {
        return GIFT_SPEED.get() / 100F;
    }

    /** 1 for the usual speed. */
    public static float oreSpeed() {
        return ORE_SPEED.get() / 100F;
    }

    public static int oreYield() {
        return ORE_YIELD.get();
    }

    /** 0 for never. */
    public static long oreRefillTicks() {
        return ORE_REFILL.get() * 24_000L;
    }

    public static boolean thornguardHoldsStrangers() {
        return HOLD_STRANGERS.get();
    }

    public static boolean treesFall() {
        return FALL.get();
    }

    public static int fallingTreeDamage() {
        return FALL_DAMAGE.get();
    }

    public static boolean linkModuleEnabled() {
        return LINK.get();
    }

    public static boolean treesWalk() {
        return WALK.get();
    }

    public static int wanderReach() {
        return WANDER_REACH.get();
    }

    public static int wanderPostStay() {
        return WANDER_STAY.get() * 20;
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

    /** How much faster crops grow near an elder, in percent. */
    public static int cropHelp() {
        return CROP_HELP.get();
    }

    public static int emberpalmEnergy() {
        return HEAT_POWER.get();
    }

    public static int airbloomScrubs() {
        return SCRUBS.get();
    }

    public static boolean airbloomTerraforms() {
        return TERRAFORM.get();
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
