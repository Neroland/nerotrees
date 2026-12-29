package za.co.neroland.nerotrees.forest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;

import za.co.neroland.nerolandcore.map.MapEvents;
import za.co.neroland.nerotrees.heart.Groves;
import za.co.neroland.nerotrees.item.HintItem;
import za.co.neroland.nerotrees.map.TreeMapLayers;

/** The Ring Lens. On a tree it reads the tree; on the ground it says what roots would find below, and a map keeps that. */
public final class SoilReading extends HintItem {

    public SoilReading(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getClickedFace() != Direction.UP) {
            return InteractionResult.PASS;
        }
        if (!(context.getLevel() instanceof ServerLevel level) || !(context.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.SUCCESS;
        }
        BlockPos pos = context.getClickedPos();
        if (Groves.treeAt(level, pos) != null) {
            return InteractionResult.PASS;
        }
        int x = OreSurvey.chunk(pos.getX());
        int z = OreSurvey.chunk(pos.getZ());
        int ores = ServerForest.INSTANCE.ore(level, x, z);
        if (ores < 0) {
            return InteractionResult.PASS;
        }
        player.sendOverlayMessage(Component.translatable("message.nerotrees.soil." + word(ores)));
        MapEvents.fireMeasured(player.getUUID(), TreeMapLayers.ORE, level.dimension(), x, z, 1);
        return InteractionResult.SUCCESS;
    }

    /** A Veinroot would do well in rich ground. */
    static String word(int ores) {
        return ores >= 32 ? "rich" : ores >= 12 ? "fair" : ores > 0 ? "poor" : "none";
    }
}
