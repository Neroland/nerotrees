package za.co.neroland.nerotrees.client;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;

/** The two calls that differ between versions. */
final class Vertices {

    private Vertices() {
    }

    static void put(VertexConsumer out, float x, float y, float z, int colour, float u, float v, int light, int overlay,
            float nx, float ny, float nz) {
        //? if >=1.21 {
        out.addVertex(x, y, z, colour, u, v, overlay, light, nx, ny, nz);
        //?} else {
        /*out.vertex(x, y, z, ((colour >> 16 & 0xFF) + 0.5F) / 255.0F, ((colour >> 8 & 0xFF) + 0.5F) / 255.0F,
                ((colour & 0xFF) + 0.5F) / 255.0F, ((colour >>> 24) + 0.5F) / 255.0F, u, v,
                overlay, light, nx, ny, nz);
        *///?}
    }

    static int light(ClientLevel level, BlockPos pos) {
        //? if >=26.2 {
        return net.minecraft.util.LightCoordsUtil.getLightCoords(level, pos);
        //?} else if >=26.1 {
        /*return net.minecraft.client.renderer.LevelRenderer.getLightCoords(level, pos);
        *///?} else {
        /*return net.minecraft.client.renderer.LevelRenderer.getLightColor(level, pos);
        *///?}
    }
}
