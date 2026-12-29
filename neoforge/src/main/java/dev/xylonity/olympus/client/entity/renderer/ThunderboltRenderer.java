package dev.xylonity.olympus.client.entity.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.xylonity.olympus.common.entity.projectile.ThunderboltEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ThrownItemRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Quaternionf;

public final class ThunderboltRenderer extends EntityRenderer<ThunderboltEntity, ThunderboltRenderer.State> {
    private final ItemModelResolver models;

    public static final class State extends ThrownItemRenderState {
        final Quaternionf direction = new Quaternionf();
    }

    public ThunderboltRenderer(EntityRendererProvider.Context context) {
        super(context);
        models = context.getItemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ThunderboltEntity entity, State state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        var velocity = entity.getDeltaMovement();
        state.direction.identity();
        if (velocity.lengthSqr() > 0.00001) {
            state.direction.rotationTo(0, 1, 0, (float) velocity.x, (float) velocity.y, (float) velocity.z);
        }
        models.updateForNonLiving(state.item, entity.getItem(), ItemDisplayContext.NONE, entity);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        pose.rotate(state.direction);
        state.item.submit(pose, collector, 0xf000f0, OverlayTexture.NO_OVERLAY, state.outlineColor);
        pose.popPose();
        super.submit(state, pose, collector, camera);
    }
}
