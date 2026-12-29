package za.co.neroland.nerotrees.grove;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
//? if <1.20.5 {
/*import net.minecraft.world.InteractionHand;
*///?}
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerotrees.block.MachineBlock;
import za.co.neroland.nerotrees.progression.TreeMilestones;

/** The Grovekeeper's Stone: the trees around it belong to whoever placed it. Open, guests may pick from them. */
public class GrovekeepersStoneBlock extends MachineBlock implements EntityBlock {

    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

    public GrovekeepersStoneBlock(BlockBehaviour.Properties properties) {
        super(properties, OPEN);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(OPEN);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GrovekeepersStoneBlockEntity(pos, state);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        if (context.getLevel() instanceof ServerLevel level && context.getPlayer() instanceof ServerPlayer player) {
            String refusal = GroveGuard.refusal(player, level, context.getClickedPos());
            if (refusal != null) {
                player.sendOverlayMessage(Component.translatable(refusal));
                return null;
            }
        }
        return super.getStateForPlacement(context);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        super.setPlacedBy(level, pos, state, by, stack);
        if (by instanceof ServerPlayer player && level.getBlockEntity(pos) instanceof GrovekeepersStoneBlockEntity stone) {
            stone.claim(player);
            TreeMilestones.record(player, TreeMilestones.FIRST_GROVE);
            say(player, "nerotrees.stone.yours", (ServerLevel) level, pos);
        }
    }

    private static void say(ServerPlayer player, String key, ServerLevel level, BlockPos pos) {
        player.sendOverlayMessage(Component.translatable(key, GroveGuard.trees(level, pos)));
    }

    /** A click by the owner lets guests in or keeps them out; nobody's stone becomes the stone of whoever asks. */
    private InteractionResult touch(BlockState state, Level world, BlockPos pos, Player who) {
        if (!(world instanceof ServerLevel level) || !(who instanceof ServerPlayer player)
                || !(level.getBlockEntity(pos) instanceof GrovekeepersStoneBlockEntity stone)) {
            return InteractionResult.SUCCESS;
        }
        if (stone.owner(level) == null) {
            String refusal = GroveGuard.refusal(player, level, pos);
            if (refusal != null) {
                player.sendOverlayMessage(Component.translatable(refusal));
                return InteractionResult.FAIL;
            }
            stone.claim(player);
            TreeMilestones.record(player, TreeMilestones.FIRST_GROVE);
            say(player, "nerotrees.stone.yours", level, pos);
        } else if (GroveGuard.owns(player, stone, level)) {
            boolean open = !state.getValue(OPEN);
            level.setBlock(pos, state.setValue(OPEN, open), Block.UPDATE_ALL);
            say(player, open ? "nerotrees.stone.open" : "nerotrees.stone.closed", level, pos);
        } else {
            GroveGuard.tell(player, "nerotrees.stone.refused");
            return InteractionResult.FAIL;
        }
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1, 0.8F);
        return InteractionResult.SUCCESS;
    }

    //? if >=1.20.5 {
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        return touch(state, level, pos, player);
    }
    //?} else {
    /*@Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        return hand == InteractionHand.MAIN_HAND && player.getItemInHand(hand).isEmpty() ? touch(state, level, pos, player)
                : InteractionResult.PASS;
    }
    *///?}

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter world, BlockPos pos) {
        if (world instanceof ServerLevel level && player instanceof ServerPlayer who
                && level.getBlockEntity(pos) instanceof GrovekeepersStoneBlockEntity stone
                && !GroveGuard.owns(who, stone, level)) {
            GroveGuard.tell(who, "nerotrees.stone.refused");
            return 0;
        }
        return super.getDestroyProgress(state, player, world, pos);
    }

    // From 1.21.5 the block entity does this by itself.
    //? if <1.21.5 {
    /*@Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel server
                && level.getBlockEntity(pos) instanceof GrovekeepersStoneBlockEntity stone) {
            stone.release(server);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
    *///?}
}
