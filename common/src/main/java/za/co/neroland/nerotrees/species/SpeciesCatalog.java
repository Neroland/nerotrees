package za.co.neroland.nerotrees.species;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.google.gson.JsonParseException;

import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.NeroTreesCommon;

/**
 * Every species there is. The server reads the data packs when somebody first asks and again after a reload; a client
 * gets the same texts from its server. A catalog never changes, so any thread may read one.
 */
public final class SpeciesCatalog {

    public static final String FOLDER = "nerotrees/species";
    private static final String END = ".json";
    /** More species than this are ignored. */
    public static final int MOST = 256;

    /** A species' id and the text of its file, as they are sent. */
    public record Source(Identifier id, String text) {
    }

    private static final SpeciesCatalog NONE = new SpeciesCatalog(null, List.of());
    private static volatile SpeciesCatalog server = NONE;
    private static volatile SpeciesCatalog client = NONE;

    private final @Nullable ResourceManager from;
    private final List<Source> sources;
    private final Map<Identifier, Species> byId;

    private SpeciesCatalog(@Nullable ResourceManager from, List<Source> all) {
        this.from = from;
        List<Source> good = new ArrayList<>();
        Map<Identifier, Species> read = new TreeMap<>();
        for (Source source : all) {
            try {
                if (read.size() < MOST && read.putIfAbsent(source.id(),
                        SpeciesParser.parse(source.id(), source.text())) == null) {
                    good.add(source);
                }
            } catch (JsonParseException e) {
                NeroTreesCommon.LOGGER.warn("[NeroTrees] Species {} is left out: {}", source.id(), e.getMessage());
            }
        }
        this.sources = List.copyOf(good);
        this.byId = Collections.unmodifiableMap(read);
    }

    /** Made from texts, for a client and for tests. */
    public static SpeciesCatalog of(List<Source> sources) {
        return new SpeciesCatalog(null, sources);
    }

    /** The server's. Safe from any thread, also while a world is generated. */
    public static SpeciesCatalog of(MinecraftServer running) {
        ResourceManager now = running.getResourceManager();
        SpeciesCatalog known = server;
        return known.from == now ? known : load(now);
    }

    private static synchronized SpeciesCatalog load(ResourceManager now) {
        if (server.from != now) {
            List<Source> found = new ArrayList<>();
            for (Map.Entry<Identifier, Resource> file : now.listResources(FOLDER, id -> id.getPath().endsWith(END))
                    .entrySet()) {
                String path = file.getKey().getPath();
                String name = path.substring(FOLDER.length() + 1, path.length() - END.length());
                try (BufferedReader reader = file.getValue().openAsReader()) {
                    StringBuilder text = new StringBuilder();
                    for (int c = reader.read(); c >= 0 && text.length() <= SpeciesParser.LONGEST; c = reader.read()) {
                        text.append((char) c);
                    }
                    found.add(new Source(Identifier.fromNamespaceAndPath(file.getKey().getNamespace(), name),
                            text.toString()));
                } catch (IOException e) {
                    NeroTreesCommon.LOGGER.warn("[NeroTrees] Species {} could not be read", file.getKey());
                }
            }
            server = new SpeciesCatalog(now, found);
        }
        return server;
    }

    /** The right one for this side. */
    public static SpeciesCatalog of(Level level) {
        MinecraftServer running = level.getServer();
        return running == null ? client : of(running);
    }

    public static SpeciesCatalog client() {
        return client;
    }

    /** Client only: what the server sent, or nothing after leaving it. */
    public static void setClient(@Nullable List<Source> sent) {
        client = sent == null ? NONE : of(sent);
    }

    /** The server has stopped. */
    public static void forget() {
        server = NONE;
    }

    public @Nullable Species get(Identifier id) {
        return byId.get(id);
    }

    public Collection<Species> all() {
        return byId.values();
    }

    public Collection<Identifier> ids() {
        return byId.keySet();
    }

    public List<Source> sources() {
        return sources;
    }
}
