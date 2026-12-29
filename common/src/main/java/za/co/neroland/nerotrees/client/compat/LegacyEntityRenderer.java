package za.co.neroland.nerotrees.client.compat;

// Before 1.21.9 an entity renderer draws straight into a MultiBufferSource from render(..), and before 1.21.2 it has no
// render state either. MovingTreeRenderer is written for createRenderState(..), extractRenderState(..) and submit(..); on
// older lines it extends this class, which runs the same steps from render(..). Compiled only below 1.21.9.
//? if >=1.21.2 <1.21.9 {
/*import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;

public abstract class LegacyEntityRenderer<T extends Entity, S extends EntityRenderState> extends EntityRenderer<T, S> {

    protected LegacyEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    public abstract void submit(S state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera);

    @Override
    public void render(S state, PoseStack pose, MultiBufferSource buffers, int light) {
        submit(state, pose, new SubmitNodeCollector(buffers), CameraRenderState.INSTANCE);
    }
}
*///?} else if <1.21.2 {
/*import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

public abstract class LegacyEntityRenderer<T extends Entity, S extends EntityRenderState> extends EntityRenderer<T> {

    protected LegacyEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    public abstract S createRenderState();

    public void extractRenderState(T entity, S state, float partial) {
        state.x = Mth.lerp(partial, entity.xOld, entity.getX());
        state.y = Mth.lerp(partial, entity.yOld, entity.getY());
        state.z = Mth.lerp(partial, entity.zOld, entity.getZ());
    }

    public abstract void submit(S state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera);

    @Override
    public void render(T entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        S state = createRenderState();
        extractRenderState(entity, state, partial);
        submit(state, pose, new SubmitNodeCollector(buffers), CameraRenderState.INSTANCE);
    }

    @Override
    public Identifier getTextureLocation(T entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
*///?}
