package za.co.neroland.nerotrees.heart;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.grow.Stage;

/**
 * What a feature hears about every tree. Registered once during common init with {@link Groves#listen}, and called on the
 * server thread, in the order of registration. One that throws is reported and the others go on.
 */
public interface HeartListener {

    /**
     * Something a player broke.
     *
     * @param state    what it was
     * @param sneaking whether the player was sneaking
     * @param tool     a copy of what the player held
     */
    record Cut(BlockPos pos, BlockState state, ServerPlayer player, boolean sneaking, ItemStack tool) {
    }

    /** A tree has been loaded, planted or put back. */
    default void joined(HeartBlockEntity tree) {
    }

    /** It is not loaded any more, or gone. Nothing in here may touch the world: chunks unload around it. */
    default void left(HeartBlockEntity tree) {
    }

    /**
     * About every five seconds.
     *
     * @param ticks the time since it last thought; days, when it was not loaded for a while
     */
    default void thinks(HeartBlockEntity tree, long ticks) {
    }

    /** Its blocks have caught up with its growth. */
    default void grew(HeartBlockEntity tree, int from, int to) {
    }

    default void stage(HeartBlockEntity tree, Stage before, Stage now) {
    }

    default void bloomed(HeartBlockEntity tree) {
    }

    default void mood(HeartBlockEntity tree, Mood before, Mood now) {
    }

    /** It was cut, burnt or struck. */
    default void hurt(HeartBlockEntity tree, Diary.Event why) {
    }

    /**
     * A player broke a block of the tree, but not its Heart. Called at the end of that tick: the block is gone and has
     * dropped what it drops.
     *
     * @return true when this feature has dealt with it: nobody else hears of it and the tree is not hurt by it
     */
    default boolean cut(HeartBlockEntity tree, Cut cut) {
        return false;
    }

    /**
     * The Heart is gone and the rest of the body still stands. {@code tree} is not in the world any more, but all it
     * knows can still be read.
     *
     * @param cut who broke it and how, or null when it was not a player
     * @return true when this feature takes over the blocks; otherwise the leaves fall and the wood stays
     */
    default boolean gone(HeartBlockEntity tree, @Nullable Cut cut) {
        return false;
    }

    /**
     * A player used any block of the tree.
     *
     * @param stack what they hold in {@code hand}, or empty: for a bare hand and for an item nobody wanted
     * @return PASS to let others, and the item itself, have a go
     */
    default InteractionResult use(HeartBlockEntity tree, BlockPos pos, BlockState state, ServerPlayer player,
            InteractionHand hand, ItemStack stack) {
        return InteractionResult.PASS;
    }

    /** Whether {@link #use} may want this item. Also asked on the client, so that it shows the use at once. */
    default boolean wants(ItemStack stack) {
        return false;
    }

    /** Whether the tree has all it drinks although there is no water: Frostspires on ice, trees that share roots. */
    default boolean waters(HeartBlockEntity tree) {
        return false;
    }
}
