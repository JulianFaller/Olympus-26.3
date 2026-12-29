package dev.xylonity.olympus.client.entity.renderer;

import com.geckolib.renderer.GeoEntityRenderer;
import dev.xylonity.olympus.common.ascent.Kronos;
import dev.xylonity.olympus.registry.OlympusEntities;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.core.BlockPos;

public final class KronosRenderer extends GeoEntityRenderer<Kronos, EntityRenderState> {
    public KronosRenderer(EntityRendererProvider.Context context) {
        super(context, OlympusEntities.KRONOS.get());
    }

    @Override
    public int getRenderColor(Kronos boss, Void relatedObject, float partialTick) {
        return boss.isDivine() ? 0xFFFFA752 : super.getRenderColor(boss, relatedObject, partialTick);
    }

    @Override
    protected int getBlockLightLevel(Kronos boss, BlockPos pos) {
        return boss.isDivine() ? 15 : super.getBlockLightLevel(boss, pos);
    }
}
