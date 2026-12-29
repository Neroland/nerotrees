package za.co.neroland.nerotrees.client;

import java.util.Locale;
import java.util.function.Consumer;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.nerolandcore.client.notify.HudNotification;
import za.co.neroland.nerolandcore.client.notify.NeroNotifications;

import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.move.MovingTree;
import za.co.neroland.nerotrees.network.ClientSink;
import za.co.neroland.nerotrees.network.MovePayload;
import za.co.neroland.nerotrees.network.NoticePayload;
import za.co.neroland.nerotrees.network.SpeciesPayload;
import za.co.neroland.nerotrees.registry.content.MoveContent;
import za.co.neroland.nerotrees.species.SpeciesCatalog;

/** Everything NeroTrees does on a client. Each loader's client setup calls this; only a physical client loads it. */
public final class TreeClient {

    private static final int[] DISTANCES = {0, 50, 75, 100, 150, 200};

    private TreeClient() {
    }

    /** Once, while the client starts. Features add their {@link TreeLayer}s here. */
    public static void init() {
        TreeSettings.load();
        ClientSink.Holder.install(new ClientSink() {
            @Override
            public void species(SpeciesPayload payload) {
                SpeciesCatalog.setClient(payload.species());
            }

            @Override
            public void move(MovePayload payload) {
                MovingTrees.told(payload);
            }

            @Override
            public void notice(NoticePayload payload) {
                NeroNotifications.post(HudNotification.builder(NeroTreesCommon.MOD_ID)
                        .title(Component.translatable(payload.title().isEmpty() ? "itemGroup.nerotrees" : payload.title()))
                        .body(Component.translatable(payload.text())).icon(new ItemStack(MoveContent.WANDER_BELL.get()))
                        .accent(0xFF7BE08A).collapseKey(payload.title() + payload.text()).build());
            }
        });
        MovingTree.watch(MovingTrees::tick);
    }

    /** At the end of every client tick. */
    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (!minecraft.isPaused()) {
            ClientTrees.tick(minecraft);
            MovingTrees.tick(minecraft);
        }
    }

    /** The commands of this client alone. They never share the server's own root, which they would hide. */
    public static <S> void commands(CommandDispatcher<S> dispatcher) {
        LiteralArgumentBuilder<S> distance = TreeClient.<S>word("distance");
        for (int percent : DISTANCES) {
            distance.then(set(Integer.toString(percent), settings -> settings.setDistance(percent)));
        }
        dispatcher.register(TreeClient.<S>word(NeroTreesCommon.MOD_ID + "-client")
                .then(TreeClient.<S>word("timing").executes(context -> {
                    ClientTrees.Timing last = ClientTrees.timing();
                    say(Component.translatable("nerotrees.client.timing",
                            String.format(Locale.ROOT, "%.3f", last.millis()), last.trees(), last.quads() * 4,
                            last.frames()));
                    return 1;
                }))
                .then(TreeClient.<S>word("reduced-motion")
                        .then(set("on", settings -> settings.setReducedMotion(true)))
                        .then(set("off", settings -> settings.setReducedMotion(false))))
                .then(TreeClient.<S>word("faces")
                        .then(set("on", settings -> settings.setFaces(true)))
                        .then(set("off", settings -> settings.setFaces(false))))
                .then(distance));
    }

    private static <S> LiteralArgumentBuilder<S> word(String word) {
        return LiteralArgumentBuilder.literal(word);
    }

    private static <S> LiteralArgumentBuilder<S> set(String word, Consumer<TreeSettings> change) {
        return TreeClient.<S>word(word).executes(context -> {
            TreeSettings.change(change);
            say(Component.translatable("nerotrees.client.settings",
                    Component.translatable(TreeSettings.reducedMotion() ? "nerotrees.client.on" : "nerotrees.client.off"),
                    Component.translatable(TreeSettings.faces() ? "nerotrees.client.on" : "nerotrees.client.off"), TreeSettings.distance()));
            return 1;
        });
    }

    private static void say(Component text) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.sendSystemMessage(text);
        }
    }
}
