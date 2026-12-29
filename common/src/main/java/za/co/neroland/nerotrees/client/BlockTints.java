package za.co.neroland.nerotrees.client;

import java.util.function.IntUnaryOperator;

//? if >=26.1 {
import net.minecraft.client.color.block.BlockTintSource;
//?} else {
/*import net.minecraft.client.color.block.BlockColor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
*///?}
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerotrees.gift.ToneBlock;
import za.co.neroland.nerotrees.gift.Tones;
import za.co.neroland.nerotrees.registry.content.GiftContent;

/** The blocks that take their colour from a number: pods and roots from the metal, chimes from the leaves. */
public final class BlockTints {

    //? if >=26.1 {
    private record Tint(IntUnaryOperator colours) implements BlockTintSource {
        @Override
        public int color(BlockState state) {
            return 0xFF000000 | colours.applyAsInt(state.getValue(ToneBlock.TONE));
        }
    }

    /** Takes the tints, whatever the loader calls it. */
    @FunctionalInterface
    public interface Sink {
        void register(BlockTintSource tint, Block... blocks);
    }
    //?} else {
    /*private record Tint(IntUnaryOperator colours) implements BlockColor {
        @Override
        public int getColor(BlockState state, BlockAndTintGetter level, BlockPos pos, int index) {
            return 0xFF000000 | colours.applyAsInt(state.getValue(ToneBlock.TONE));
        }
    }

    @FunctionalInterface
    public interface Sink {
        void register(BlockColor tint, Block... blocks);
    }
    *///?}

    private BlockTints() {
    }

    public static void register(Sink out) {
        out.register(new Tint(Tones::metal), GiftContent.gift("geode_pod"), GiftContent.VEIN_ROOT.get());
        out.register(new Tint(Tones::chime), GiftContent.gift("crystal_chime"));
    }
}
