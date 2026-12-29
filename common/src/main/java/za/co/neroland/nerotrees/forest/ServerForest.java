package za.co.neroland.nerotrees.forest;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import za.co.neroland.nerotrees.ancestor.Below;
import za.co.neroland.nerotrees.config.NeroTreesConfig;
import za.co.neroland.nerotrees.gift.Gifts;
import za.co.neroland.nerotrees.grove.GroveGuard;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.roots.Roots;
import za.co.neroland.nerotrees.species.Species;

/** The trees of the running server. Server thread only; it never loads a chunk. */
public final class ServerForest implements ForestSource {

    public static final ServerForest INSTANCE = new ServerForest();

    /** The rooms of an Ancestor lie at most this far from its trunk. */
    private static final int ROOMS = 64;

    private final RoomVisits visits = new RoomVisits();
    private final Map<ServerLevel, OreSurvey> surveys = new IdentityHashMap<>();
    private @Nullable MinecraftServer server;

    private ServerForest() {
    }

    void started(MinecraftServer now) {
        stopped();
        server = now;
        GroveHandles.rotate();
    }

    void stopped() {
        server = null;
        visits.clear();
        surveys.clear();
        Below.forget();
    }

    void forget(UUID player) {
        visits.forget(player);
    }

    /** Remembers which rooms the players stand in. */
    void walk(MinecraftServer in) {
        java.util.Set<UUID> online = new java.util.HashSet<>();
        for (ServerPlayer player : in.getPlayerList().getPlayers()) {
            online.add(player.getUUID());
            ServerLevel level = (ServerLevel) player.level();
            for (HeartBlockEntity tree : Groves.near(level, player.blockPosition(), ROOMS)) {
                if (player.getY() < tree.getBlockPos().getY()) {
                    for (RoomView room : rooms(tree)) {
                        if (room.holds(player.getX(), player.getY(), player.getZ())) {
                            visits.visited(player.getUUID(), name(level), room);
                        }
                    }
                }
            }
        }
        visits.only(online);
    }

    private static List<RoomView> rooms(HeartBlockEntity tree) {
        List<Roots.Place> places = Below.rooms(tree);
        if (places.isEmpty()) {
            return List.of();
        }
        BlockPos at = tree.getBlockPos();
        return places.stream().map(p -> new RoomView(at.asLong(), p.number(), p.kind(), at.getX() + Math.round(p.x()),
                at.getZ() + Math.round(p.z()), Math.max(1, Math.round(p.radius())), at.getY() + p.floor(),
                at.getY() + p.floor() + Math.max(1, Math.round(p.height())))).toList();
    }

    private static String name(ServerLevel level) {
        return level.dimension().identifier().toString();
    }

    private @Nullable ServerLevel level(String dimension) {
        if (server != null) {
            for (ServerLevel level : server.getAllLevels()) {
                if (name(level).equals(dimension)) {
                    return level;
                }
            }
        }
        return null;
    }

    private static TreeView view(ServerLevel level, HeartBlockEntity tree) {
        int[] gifts = Gifts.count(level, tree);
        BlockPos at = tree.getBlockPos();
        Species species = tree.species();
        return new TreeView(tree.data().species.toString(),
                species == null ? "map.nerotrees.tree" : species.nameKey(), tree.data().stage, tree.data().mood, gifts[0],
                gifts[1], at.getX(), at.getY(), at.getZ());
    }

    @Override
    public boolean linkEnabled() {
        return NeroTreesConfig.linkModuleEnabled();
    }

    @Override
    public List<GroveView> groves() {
        if (server == null) {
            return List.of();
        }
        List<GroveView> out = new ArrayList<>();
        for (GroveGuard.Kept stone : GroveGuard.kept()) {
            out.add(new GroveView(stone.id(), name(stone.level()), stone.pos().getX(), stone.pos().getY(),
                    stone.pos().getZ(), stone.open(), stone.owner(),
                    stone.trees().stream().map(tree -> view(stone.level(), tree)).toList()));
        }
        return out;
    }

    @Override
    public List<TreeView> trees(String dimension) {
        ServerLevel level = level(dimension);
        if (level == null) {
            return List.of();
        }
        return Groves.all(level).stream().filter(tree -> tree.data().stage.ordinal() >= Stage.MATURE.ordinal()
                && !GroveGuard.closed(level, tree.getBlockPos())).map(tree -> view(level, tree)).toList();
    }

    @Override
    public List<RoomView> visited(UUID player, String dimension) {
        return visits.of(player, dimension);
    }

    @Override
    public int ore(String dimension, int chunkX, int chunkZ) {
        ServerLevel level = level(dimension);
        return level == null ? -1 : ore(level, chunkX, chunkZ);
    }

    int ore(ServerLevel level, int chunkX, int chunkZ) {
        return surveys.computeIfAbsent(level, l -> new OreSurvey()).at(level, chunkX, chunkZ);
    }
}
