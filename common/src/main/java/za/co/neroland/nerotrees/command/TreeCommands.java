package za.co.neroland.nerotrees.command;

import java.util.Arrays;
import java.util.Locale;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
//? if >=1.21.11 {
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;
//?}
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.command.CommandArguments;

import za.co.neroland.nerotrees.NeroTreesCommon;
import za.co.neroland.nerotrees.grow.Stage;
import za.co.neroland.nerotrees.grove.Rootweb;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.heart.TreeData;
import za.co.neroland.nerotrees.registry.content.SpeciesContent;
import za.co.neroland.nerotrees.species.SpeciesCatalog;

/**
 * {@code /nerotrees}, for operators: {@code grow <stage>} and {@code info} for the tree you look at, and
 * {@code plant <species> <stage>} where you look. Nothing here logs a player or a place.
 */
public final class TreeCommands {

    private static final double REACH = 48;

    private TreeCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(operators(Commands.literal(NeroTreesCommon.MOD_ID))
                .then(Commands.literal("info").executes(TreeCommands::info))
                .then(Commands.literal("gallery").executes(TreeGallery::build)
                        .then(Commands.literal("clear").executes(TreeGallery::clear)))
                .then(Commands.literal("grow").then(stage().executes(TreeCommands::grow)))
                .then(Commands.literal("plant").then(Commands.argument("species", CommandArguments.word())
                        .suggests(CommandArguments.suggest((c, builder) -> {
                            SpeciesContent.SPECIES.stream().filter(id -> id.startsWith(builder.getRemainingLowerCase()))
                                    .forEach(builder::suggest);
                            return builder.buildFuture();
                        }))
                        .then(stage().executes(TreeCommands::plant)))));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> stage() {
        return Commands.argument("stage", CommandArguments.word()).suggests(
                CommandArguments.suggest((c, builder) -> {
                    Arrays.stream(Stage.values()).map(Stage::id)
                            .filter(id -> id.startsWith(builder.getRemainingLowerCase())).forEach(builder::suggest);
                    return builder.buildFuture();
                }));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> operators(
            LiteralArgumentBuilder<CommandSourceStack> node) {
        //? if >=1.21.11 {
        return node.requires(Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)));
        //?} else {
        /*return node.requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS));
        *///?}
    }

    private static int info(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        HeartBlockEntity tree = looksAt(c);
        if (tree == null) {
            return fail(c, "nerotrees.command.no_tree");
        }
        TreeData data = tree.data();
        c.getSource().sendSuccess(() -> Component.translatable("nerotrees.command.info",
                Component.translatable("species." + data.species.getNamespace() + "." + data.species.getPath()),
                stageName(data.stage), data.day(), data.shown / 10,
                Component.translatable("nerotrees.mood." + data.mood.id()), Math.round(data.water),
                Math.round(data.hurt), Rootweb.of(tree).size()), false);
        return 1;
    }

    private static int grow(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        HeartBlockEntity tree = looksAt(c);
        Stage stage = stageOf(c);
        if (tree == null || stage == null) {
            return fail(c, tree == null ? "nerotrees.command.no_tree" : "nerotrees.command.no_stage");
        }
        if (stage.ordinal() <= tree.data().stage.ordinal()) {
            return fail(c, "nerotrees.command.older");
        }
        tree.setStage(stage);
        tree.growNow();
        za.co.neroland.nerotrees.ancestor.Openings.now(tree);
        c.getSource().sendSuccess(() -> Component.translatable("nerotrees.command.grown", stageName(stage)), true);
        return 1;
    }

    private static int plant(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        ServerLevel level = c.getSource().getLevel();
        Identifier species = Identifier.fromNamespaceAndPath(NeroTreesCommon.MOD_ID,
                StringArgumentType.getString(c, "species").toLowerCase(Locale.ROOT));
        Stage stage = stageOf(c);
        if (SpeciesCatalog.of(level.getServer()).get(species) == null || stage == null) {
            return fail(c, stage == null ? "nerotrees.command.no_stage" : "nerotrees.command.no_species");
        }
        BlockPos at = player.pick(REACH, 1, false) instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
                ? hit.getBlockPos().relative(hit.getDirection()) : null;
        if (at == null || !level.getBlockState(at).canBeReplaced() || Groves.place(level, at,
                TreeData.at(species, level.getRandom().nextLong(), stage), true) == null) {
            return fail(c, "nerotrees.command.no_room");
        }
        c.getSource().sendSuccess(() -> Component.translatable("nerotrees.command.planted",
                Component.translatable("species." + species.getNamespace() + "." + species.getPath()),
                stageName(stage)), true);
        return 1;
    }

    private static @Nullable HeartBlockEntity looksAt(CommandContext<CommandSourceStack> c)
            throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        return player.pick(REACH, 1, false) instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
                ? Groves.treeAt(c.getSource().getLevel(), hit.getBlockPos()) : null;
    }

    private static @Nullable Stage stageOf(CommandContext<CommandSourceStack> c) {
        String name = StringArgumentType.getString(c, "stage");
        return Arrays.stream(Stage.values()).filter(stage -> stage.id().equalsIgnoreCase(name)).findFirst().orElse(null);
    }

    private static Component stageName(Stage stage) {
        return Component.translatable("nerotrees.stage." + stage.id());
    }

    private static int fail(CommandContext<CommandSourceStack> c, String key) {
        c.getSource().sendFailure(Component.translatable(key));
        return 0;
    }
}
