package za.co.neroland.nerotrees.client;

import java.util.Locale;
import java.util.function.Consumer;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

import za.co.neroland.nerolandcore.client.notify.HudNotification;
import za.co.neroland.nerolandcore.client.notify.NeroNotifications;

import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.client.screen.HollowScreen;
import za.co.neroland.nerotrees.client.screen.ReadingScreen;
import za.co.neroland.nerotrees.client.screen.SettingsScreen;
import za.co.neroland.nerotrees.client.screen.TenderScreen;
import za.co.neroland.nerotrees.move.MovingTree;
import za.co.neroland.nerotrees.network.ClientSink;
import za.co.neroland.nerotrees.network.MovePayload;
import za.co.neroland.nerotrees.network.NoticePayload;
import za.co.neroland.nerotrees.network.SpeciesPayload;
import za.co.neroland.nerotrees.registry.ModMenus;
import za.co.neroland.nerotrees.registry.content.MoveContent;
import za.co.neroland.nerotrees.rings.Reading;
import za.co.neroland.nerotrees.species.SpeciesCatalog;

/** Everything NeroTrees does on a client. Each loader's client setup calls this; only a physical client loads it. */
public final class TreeClient {

    private TreeClient() {
    }

    /** The settings screen opens at the next tick: the chat closes after its command, and would close it too. */
    private static boolean opening;

    /** Once, while the client starts. Features add their {@link TreeLayer}s here. */
    public static void init() {
        TreeSettings.load();
        ClientTrees.layer(new OreSap());
        ClientTrees.layer((tree, ticks, out) -> tree.face.draw(tree, ticks, out));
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

            @Override
            public void reading(Reading reading, boolean standing) {
                ReadingScreen.open(reading, standing);
            }
        });
        MovingTree.watch(MovingTrees::tick);
    }

    /** Makes the screen of a menu; the same as Minecraft's own, which is not public on every version. */
    @FunctionalInterface
    public interface ScreenMaker<M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> {
        S create(M menu, Inventory inventory, Component title);
    }

    /** Takes the screens, whatever the loader calls it. */
    public interface Screens {
        <M extends AbstractContainerMenu, S extends Screen & MenuAccess<M>> void register(MenuType<M> type,
                ScreenMaker<M, S> screen);
    }

    public static void screens(Screens out) {
        out.register(ModMenus.ROOT_HOLLOW.get(), HollowScreen::new);
        out.register(ModMenus.GROVE_TENDER.get(), TenderScreen::new);
    }

    /** At the end of every client tick. */
    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (!minecraft.isPaused()) {
            ClientTrees.tick(minecraft);
            MovingTrees.tick(minecraft);
        }
        if (opening) {
            opening = false;
            SettingsScreen.open();
        }
    }

    /** The commands of this client alone. They never share the server's own root, which they would hide. */
    public static <S> void commands(CommandDispatcher<S> dispatcher) {
        LiteralArgumentBuilder<S> distance = TreeClient.<S>word("distance");
        for (int percent : TreeSettings.DISTANCES) {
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
                .then(TreeClient.<S>word("leaves")
                        .then(set("on", settings -> settings.setLeaves(true)))
                        .then(set("off", settings -> settings.setLeaves(false))))
                .then(TreeClient.<S>word("settings").executes(context -> {
                    opening = true;
                    return 1;
                }))
                .then(distance));
    }

    private static <S> LiteralArgumentBuilder<S> word(String word) {
        return LiteralArgumentBuilder.literal(word);
    }

    private static <S> LiteralArgumentBuilder<S> set(String word, Consumer<TreeSettings> change) {
        return TreeClient.<S>word(word).executes(context -> {
            TreeSettings.change(change);
            say(Component.translatable("nerotrees.client.settings", on(TreeSettings.reducedMotion()),
                    on(TreeSettings.leaves()), on(TreeSettings.faces()), TreeSettings.distance()));
            return 1;
        });
    }

    private static Component on(boolean now) {
        return Component.translatable(now ? "nerotrees.client.on" : "nerotrees.client.off");
    }

    private static void say(Component text) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.sendSystemMessage(text);
        }
    }
}
