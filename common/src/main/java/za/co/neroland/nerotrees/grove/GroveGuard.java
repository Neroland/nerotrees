package za.co.neroland.nerotrees.grove;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

import it.unimi.dsi.fastutil.longs.LongSet;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.protection.ClaimChecks;

import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.HeartListener;

/**
 * What a Grovekeeper's Stone does: nobody but its owner cuts the trees around it or takes from them. It knows the loaded
 * stones, and asks the store whose they are. Strangers are never told who the owner is.
 */
public final class GroveGuard implements HeartListener {

    /** A stone looks after the trees whose Heart is this near. */
    public static final int REACH = 24;
    private static final int HEIGHT = 32;
    /** Two owners' stones stand at least this far apart, so that no tree belongs to both. */
    private static final int APART = 2 * REACH;
    private static final int SWEEP = 12_000;
    /** The same player is told once in this many ticks. */
    private static final int TELLS_AFTER = 40;

    private static final Map<ServerLevel, Map<BlockPos, GrovekeepersStoneBlockEntity>> STONES = new IdentityHashMap<>();
    private static final Map<Player, Long> TOLD = new WeakHashMap<>();
    private static int age;

    static void joined(ServerLevel level, GrovekeepersStoneBlockEntity stone) {
        STONES.computeIfAbsent(level, l -> new java.util.LinkedHashMap<>()).put(stone.getBlockPos().immutable(), stone);
    }

    static void left(ServerLevel level, GrovekeepersStoneBlockEntity stone) {
        Map<BlockPos, GrovekeepersStoneBlockEntity> here = STONES.get(level);
        if (here != null) {
            here.remove(stone.getBlockPos(), stone);
        }
    }

    private static List<GrovekeepersStoneBlockEntity> near(ServerLevel level, BlockPos pos, int reach) {
        Map<BlockPos, GrovekeepersStoneBlockEntity> here = STONES.get(level);
        if (here == null || here.isEmpty()) {
            return List.of();
        }
        List<GrovekeepersStoneBlockEntity> out = new ArrayList<>();
        here.forEach((at, stone) -> {
            int x = at.getX() - pos.getX();
            int z = at.getZ() - pos.getZ();
            if (x * x + z * z <= reach * reach && Math.abs(at.getY() - pos.getY()) <= HEIGHT) {
                out.add(stone);
            }
        });
        return out;
    }

    /** A loaded stone that belongs to somebody. The owner decides who may see it and is never shown, logged or sent. */
    public record Kept(ServerLevel level, BlockPos pos, long id, boolean open, UUID owner) {

        public List<HeartBlockEntity> trees() {
            return Groves.near(level, pos, REACH).stream()
                    .filter(tree -> Math.abs(tree.getBlockPos().getY() - pos.getY()) <= HEIGHT).toList();
        }
    }

    /** Every loaded stone that has an owner. */
    public static List<Kept> kept() {
        List<Kept> out = new ArrayList<>();
        STONES.forEach((level, here) -> here.forEach((pos, stone) -> {
            UUID owner = stone.owner(level);
            if (owner != null) {
                out.add(new Kept(level, pos, stone.id(), stone.open(), owner));
            }
        }));
        return out;
    }

    /** Whether somebody's stone keeps strangers away from the Heart at {@code pos}. */
    public static boolean closed(ServerLevel level, BlockPos pos) {
        return near(level, pos, REACH).stream().anyMatch(stone -> !stone.open() && stone.owner(level) != null);
    }

    /** Whether the stone with this number still belongs to {@code owner}, loaded or not. */
    public static boolean keeps(net.minecraft.server.MinecraftServer server, long stone, UUID owner) {
        return owner.equals(GroveRecords.owner(server, stone));
    }

    /** Whose stone looks after a Heart at {@code pos}, or null. For access only: never show, log or send it. */
    public static @Nullable UUID ownerOf(ServerLevel level, BlockPos pos) {
        for (GrovekeepersStoneBlockEntity stone : near(level, pos, REACH)) {
            UUID owner = stone.owner(level);
            if (owner != null) {
                return owner;
            }
        }
        return null;
    }

    private static boolean above(ServerPlayer player) {
        //? if >=1.21.11 {
        return player.getAbilities().instabuild || player.permissions().hasPermission(
                net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER);
        //?} else {
        /*return player.getAbilities().instabuild || player.hasPermissions(2);
        *///?}
    }

    static boolean owns(ServerPlayer player, GrovekeepersStoneBlockEntity stone, ServerLevel level) {
        UUID owner = stone.owner(level);
        return owner == null || owner.equals(player.getUUID()) || above(player);
    }

    /** Whether this player may cut, move or change the tree whose Heart is at {@code heart}. */
    public static boolean mayTouch(ServerPlayer player, ServerLevel level, BlockPos heart) {
        return near(level, heart, REACH).stream().allMatch(stone -> owns(player, stone, level));
    }

    /** Whether they may use it and pick what it bears: also a guest, when the owner lets them. */
    public static boolean mayPick(ServerPlayer player, ServerLevel level, BlockPos heart) {
        return near(level, heart, REACH).stream().allMatch(stone -> stone.open() || owns(player, stone, level));
    }

    /** For a machine: adds the numbers of the stones around {@code pos} that this player may pass. */
    public static void passes(ServerPlayer player, ServerLevel level, BlockPos pos, LongSet out) {
        near(level, pos, APART).stream().filter(stone -> stone.id() != 0 && owns(player, stone, level))
                .forEach(stone -> out.add(stone.id()));
    }

    /** For a machine: whether it may fell the tree at {@code heart} with the numbers it knows. */
    public static boolean mayPass(ServerLevel level, BlockPos heart, LongSet known) {
        return near(level, heart, REACH).stream()
                .allMatch(stone -> stone.owner(level) == null || known.contains(stone.id()));
    }

    /** Why this player may not put a stone here, as a text key, or null. */
    static @Nullable String refusal(ServerPlayer player, ServerLevel level, BlockPos pos) {
        if (ClaimChecks.isProtected(level, pos) && !ClaimChecks.mayInteract(player, level, pos)) {
            return "nerotrees.stone.claimed";
        }
        return near(level, pos, APART).stream().allMatch(stone -> owns(player, stone, level)) ? null
                : "nerotrees.stone.near";
    }

    static int trees(ServerLevel level, BlockPos pos) {
        return (int) Groves.near(level, pos, REACH).stream()
                .filter(tree -> Math.abs(tree.getBlockPos().getY() - pos.getY()) <= HEIGHT).count();
    }

    /** Says it over the hotbar, but not again and again. */
    public static void tell(ServerPlayer player, String key) {
        long now = player.level().getGameTime();
        Long last = TOLD.get(player);
        if (last == null || now < last || now - last >= TELLS_AFTER) {
            TOLD.put(player, now);
            player.sendOverlayMessage(Component.translatable(key));
        }
    }

    // What it refuses.

    @Override
    public InteractionResult use(HeartBlockEntity tree, BlockPos pos, BlockState state, ServerPlayer player,
            InteractionHand hand, ItemStack stack) {
        if (tree.getLevel() instanceof ServerLevel level && !mayPick(player, level, tree.getBlockPos())) {
            tell(player, "nerotrees.stone.refused");
            return InteractionResult.FAIL;
        }
        return InteractionResult.PASS;
    }

    public static float breakSpeed(BlockState state, Player player, BlockGetter world, BlockPos pos) {
        if (!(world instanceof ServerLevel level) || !(player instanceof ServerPlayer who)
                || near(level, pos, REACH + 16).isEmpty()) {
            return 1;
        }
        HeartBlockEntity tree = Groves.treeAt(level, pos, state);
        if (tree == null || mayTouch(who, level, tree.getBlockPos())) {
            return 1;
        }
        tell(who, "nerotrees.stone.refused");
        return 0;
    }

    public static void tick(MinecraftServer server) {
        if (++age % SWEEP == 0) {
            GroveRecords.sweep(server);
        }
    }

    public static void forget() {
        STONES.clear();
        TOLD.clear();
    }
}
