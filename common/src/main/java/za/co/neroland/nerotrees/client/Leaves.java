package za.co.neroland.nerotrees.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerotrees.client.mesh.SwayMesh;
import za.co.neroland.nerotrees.heart.Dress;

/** The pictures of leaves and strands, straight from the block textures. */
final class Leaves {

    private Leaves() {
    }

    static TextureAtlas atlas() {
        //? if >=26.4 {
        return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(net.minecraft.data.AtlasIds.BLOCKS);
        //?} else {
        /*return (TextureAtlas) Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_BLOCKS);
        *///?}
    }

    /** By their usual names: {@code <leaves>_<tone>}, {@code <strand>} and {@code <strand>_end}. */
    static TextureAtlasSprite sprite(Dress dress, SwayMesh.Picture picture) {
        BlockState state = picture.strand() ? dress.strand(picture.graft()) : dress.leaf(picture.graft(), picture.tone());
        Identifier block = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        String end = picture.strand() ? picture.end() ? "_end" : "" : "_" + picture.tone();
        return atlas().getSprite(Identifier.fromNamespaceAndPath(block.getNamespace(), "block/" + block.getPath() + end));
    }
}
