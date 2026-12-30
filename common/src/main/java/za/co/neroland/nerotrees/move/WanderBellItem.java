package za.co.neroland.nerotrees.move;

import java.util.Optional;
import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerolandcore.protection.ClaimChecks;

import za.co.neroland.nerotrees.config.NeroTreesConfig;
import za.co.neroland.nerotrees.grove.GroveGuard;
import za.co.neroland.nerotrees.heart.HeartBlockEntity;
import za.co.neroland.nerotrees.network.NoticePayload;
import za.co.neroland.nerotrees.network.TreeNetwork;
import za.co.neroland.nerotrees.progression.TreeMilestones;
import za.co.neroland.nerotrees.registry.ModDataComponents;

/** Calls the nearest elder that can walk. Rung at a Wander Post, and then at another, it joins the two. */
public class WanderBellItem extends Item {

    private static final int RESTS = 40;
    /** A tree this near has come already. */
    private static final int NEAR = 8;

    public WanderBellItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
            Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.translatable("item.nerotrees.wander_bell.tooltip").withStyle(ChatFormatting.GRAY));
    }

    //? if >=1.21.2 {
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ring(level, player, player.getItemInHand(hand));
        return InteractionResult.SUCCESS;
    }
    //?} else {
    /*@Override
    public net.minecraft.world.InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ring(level, player, player.getItemInHand(hand));
        return net.minecraft.world.InteractionResultHolder.success(player.getItemInHand(hand));
    }
    *///?}

    private static void ring(Level level, Player player, ItemStack bell) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer ringer) {
            sound(server, ringer.blockPosition(), 0.8F);
            rest(ringer, bell);
            call(server, ringer);
        }
    }

    private static void rest(ServerPlayer player, ItemStack bell) {
        //? if >=1.21.2 {
        player.getCooldowns().addCooldown(bell, RESTS);
        //?} else {
        /*player.getCooldowns().addCooldown(bell.getItem(), RESTS);
        *///?}
    }

    private static void sound(ServerLevel level, BlockPos at, float pitch) {
        level.playSound(null, at, SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1, pitch);
        level.playSound(null, at, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, pitch);
    }

    /** Calls the nearest one to where the player stands. */
    static void call(ServerLevel level, ServerPlayer ringer) {
        BlockPos here = ringer.blockPosition();
        HeartBlockEntity tree = Walking.nearest(level, here, NEAR, NeroTreesConfig.wanderReach());
        if (tree == null) {
            tell(ringer, Refusal.NOBODY.key());
            return;
        }
        if (!GroveGuard.mayTouch(ringer, level, tree.getBlockPos())) {
            tell(ringer, "notice.nerotrees.walk.not_yours");
            return;
        }
        new Walking.Call(level, tree, under(level, here), pos -> !ClaimChecks.active() || ClaimChecks.mayInteract(ringer, level, pos))
                .ringer(ringer).arrives(at -> TreeMilestones.record(ringer, TreeMilestones.FIRST_WALK)).go();
    }

    /** The ground below somebody who flies or stands in a crown. */
    private static BlockPos under(ServerLevel level, BlockPos here) {
        BlockPos.MutableBlockPos pos = here.mutable();
        while (!level.isOutsideBuildHeight(pos.getY() - 1)) {
            BlockState below = level.getBlockState(pos.move(Direction.DOWN));
            if (!below.getFluidState().isEmpty() || Handling.solid(level, pos, below) && !below.is(BlockTags.LEAVES)) {
                return pos.above().immutable();
            }
        }
        return here;
    }

    static void tell(ServerPlayer player, String key) {
        TreeNetwork.send(player, new NoticePayload("", key));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        BlockPos pos = context.getClickedPos();
        if (!(context.getLevel().getBlockEntity(pos) instanceof WanderPostBlockEntity post)) {
            return InteractionResult.PASS;
        }
        if (context.getLevel() instanceof ServerLevel level && context.getPlayer() instanceof ServerPlayer player) {
            rest(player, context.getItemInHand());
            sound(level, pos, 1.2F);
            tell(player, "notice.nerotrees.post." + join(level, player, post, context.getItemInHand()));
        }
        return InteractionResult.SUCCESS;
    }

    private static String join(ServerLevel level, ServerPlayer player, WanderPostBlockEntity post, ItemStack bell) {
        BlockPos pos = post.getBlockPos();
        if (ClaimChecks.active() && !ClaimChecks.mayInteract(player, level, pos)) {
            return "claimed";
        }
        Optional<GlobalPos> first = ModDataComponents.post(bell);
        ModDataComponents.setPost(bell, Optional.empty());
        if (first.isEmpty() || !first.get().dimension().equals(level.dimension()) || first.get().pos().equals(pos)
                || !level.isLoaded(first.get().pos())
                || !(level.getBlockEntity(first.get().pos()) instanceof WanderPostBlockEntity other)) {
            ModDataComponents.setPost(bell, Optional.of(GlobalPos.of(level.dimension(), pos)));
            return "first";
        }
        if (!other.getBlockPos().closerThan(pos, NeroTreesConfig.wanderReach())) {
            return "far";
        }
        if (ClaimChecks.active() && !ClaimChecks.mayInteract(player, level, other.getBlockPos())) {
            return "claimed";
        }
        other.join(level, post, player);
        return "joined";
    }
}
