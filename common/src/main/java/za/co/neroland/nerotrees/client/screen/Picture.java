package za.co.neroland.nerotrees.client.screen;

import com.mojang.blaze3d.platform.NativeImage;
//? if >=1.21.5 {
import com.mojang.blaze3d.systems.RenderSystem;
//?}

import net.minecraft.client.Minecraft;
//? if >=26.4 {
import net.minecraft.client.gui.GuiPipeline;
//?}
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? if >=1.21.5 && <26.4 {
/*import net.minecraft.client.renderer.RenderPipelines;
*///?}
//? if <26.4 {
/*import net.minecraft.client.renderer.texture.DynamicTexture;
*///?}
//? if >=26.4 {
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
//?}
import net.minecraft.resources.Identifier;

import za.co.neroland.nerotrees.NeroTreesCommon;

/** The texture a picture drawn here is shown with. Only changed when the picture is. */
final class Picture {

    private final Identifier id;

    private final int width;
    private final int height;
    //? if >=26.4 {
    private final NativeImage image;
    private final TextureResources texture;
    //?} else {
    /*private final DynamicTexture texture;
    *///?}

    /** @param name one for each kind of screen: two with the same name cannot be open together */
    Picture(String name, int width, int height) {
        id = Identifier.fromNamespaceAndPath(NeroTreesCommon.MOD_ID, name);
        this.width = width;
        this.height = height;
        //? if >=26.4 {
        image = new NativeImage(width, height, true);
        com.mojang.renderpearl.api.device.GpuDevice device = RenderSystem.getDevice();
        com.mojang.renderpearl.api.textures.GpuTexture gpu = device.createTexture("NeroTrees " + name,
                com.mojang.renderpearl.api.textures.GpuTexture.USAGE_COPY_DST
                        | com.mojang.renderpearl.api.textures.GpuTexture.USAGE_TEXTURE_BINDING,
                com.mojang.renderpearl.api.GpuFormat.RGBA8_UNORM, width, height, 1, 1);
        texture = new TextureResources(gpu, device.createTextureView(gpu), RenderSystem.getSamplerCache()
                .getRepeat(com.mojang.renderpearl.api.textures.FilterMode.NEAREST));
        Minecraft.getInstance().getTextureManager().registerProvider(id, new ExternalTextureProvider(texture));
        //?} else if >=1.21.5 {
        /*texture = new DynamicTexture("NeroTrees " + name, width, height, true);
        Minecraft.getInstance().getTextureManager().register(id, texture);
        *///?} else {
        /*texture = new DynamicTexture(width, height, true);
        Minecraft.getInstance().getTextureManager().register(id, texture);
        *///?}
    }

    /** Shows {@code pixels}, row by row, alpha red green blue. */
    void show(int[] pixels) {
        //? if <26.4 {
        /*NativeImage image = texture.getPixels();
        if (image == null) {
            return;
        }
        *///?}
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = pixels[y * width + x];
                //? if >=1.21.2 {
                image.setPixel(x, y, argb);
                //?} else {
                /*image.setPixelRGBA(x, y, argb & 0xFF00FF00 | argb >> 16 & 0xFF | (argb & 0xFF) << 16);
                *///?}
            }
        }
        //? if >=26.4 {
        image.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), texture.texture());
        //?} else {
        /*texture.upload();
        *///?}
    }

    void blit(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
        //? if >=26.4 {
        graphics.blit(GuiPipeline.TEXTURED, id, x, y, 0F, 0F, w, h, width, height, width, height);
        //?} else if >=1.21.2 {
        /*graphics.blit(RenderPipelines.GUI_TEXTURED, id, x, y, 0F, 0F, w, h, width, height, width, height);
        *///?} else {
        /*graphics.blit(id, x, y, w, h, 0F, 0F, width, height, width, height);
        *///?}
    }

    void close() {
        Minecraft.getInstance().getTextureManager().release(id);
        //? if >=26.4 {
        texture.close();
        image.close();
        //?}
    }
}
