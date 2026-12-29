package za.co.neroland.nerotrees.client;

import java.util.function.LongPredicate;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.multiplayer.ClientLevel;
//? if >=26.1 {
import net.minecraft.client.renderer.block.BlockAndTintGetter;
//?}
import net.minecraft.core.BlockPos;
//? if >=26.1 {
import net.minecraft.world.level.CardinalLighting;
//?} else {
/*import net.minecraft.world.level.BlockAndTintGetter;
*///?}
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;

/**
 * A tree with nothing around it, but in the light of the place where it stood. What was in the ground gets the light it
 * comes into.
 */
final class Pieces implements BlockAndTintGetter {

    private static final int BESIDE = 6;

    private final ClientLevel level;
    private final Long2ObjectMap<BlockState> blocks;
    private final int floor;
    private final int sky;
    private final int lamp;
    /** What the block that is being drawn does not stay beside. */
    private LongPredicate apart = pos -> false;

    Pieces(ClientLevel level, BlockPos heart, Long2ObjectMap<BlockState> blocks) {
        this.level = level;
        this.blocks = blocks;
        this.floor = heart.getY() + 1;
        int mostSky = 0;
        int mostLamp = 0;
        for (int x = -BESIDE; x <= BESIDE; x += BESIDE) {
            for (int z = -BESIDE; z <= BESIDE; z += BESIDE) {
                for (int y = 1; y <= 3; y += 2) {
                    BlockPos at = heart.offset(x, y, z);
                    mostSky = Math.max(mostSky, level.getBrightness(LightLayer.SKY, at));
                    mostLamp = Math.max(mostLamp, level.getBrightness(LightLayer.BLOCK, at));
                }
            }
        }
        sky = mostSky;
        lamp = mostLamp;
    }

    void apart(LongPredicate from) {
        apart = from;
    }

    @Override
    public int getBrightness(LightLayer layer, BlockPos pos) {
        int here = level.getBrightness(layer, pos);
        return pos.getY() > floor ? here : Math.max(here, layer == LightLayer.SKY ? sky : lamp);
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        BlockState state = blocks.get(pos.asLong());
        return state == null || apart.test(pos.asLong()) ? Blocks.AIR.defaultBlockState() : state;
    }

    @Override
    public FluidState getFluidState(BlockPos pos) {
        return getBlockState(pos).getFluidState();
    }

    @Override
    public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
        return null;
    }

    //? if >=26.1 {
    @Override
    public CardinalLighting cardinalLighting() {
        return level.cardinalLighting();
    }
    //?} else {
    /*@Override
    public float getShade(net.minecraft.core.Direction side, boolean shade) {
        return level.getShade(side, shade);
    }
    *///?}

    @Override
    public int getBlockTint(BlockPos pos, ColorResolver colour) {
        return level.getBlockTint(pos, colour);
    }

    @Override
    public LevelLightEngine getLightEngine() {
        return level.getLightEngine();
    }

    @Override
    public int getHeight() {
        return level.getHeight();
    }

    @Override
    //? if >=1.21.2 {
    public int getMinY() {
    //?} else {
    /*public int getMinBuildHeight() {
    *///?}
        return level.getMinY();
    }
}
