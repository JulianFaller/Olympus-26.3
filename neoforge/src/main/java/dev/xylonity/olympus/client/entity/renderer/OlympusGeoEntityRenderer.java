package dev.xylonity.olympus.client.entity.renderer;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.registry.OlympusAttachments;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

public class OlympusGeoEntityRenderer<T extends LivingEntity & GeoAnimatable> extends GeoEntityRenderer<T, EntityRenderState> {

    private static final Identifier PETRIFIED_TEXTURE = Olympus.of("textures/entity/petrified.png");
    private static final DataTicket<Boolean> PETRIFIED = DataTicket.create("olympus_petrified", Boolean.class);

    public OlympusGeoEntityRenderer(final EntityRendererProvider.Context context, final EntityType<? extends T> entityType) {
        super(context, entityType);
    }

    public OlympusGeoEntityRenderer(final EntityRendererProvider.Context context, final GeoModel<T> model) {
        super(context, model);
    }

    @Override
    public void addRenderData(final T animatable, final @Nullable Void relatedObject, final EntityRenderState renderState, final float partialTick) {
        ((GeoRenderState) renderState).addGeckolibData(PETRIFIED, Boolean.TRUE.equals(animatable.getExistingDataOrNull(OlympusAttachments.PETRIFIED)));
    }

    @Override
    public RenderType getRenderType(final EntityRenderState renderState, final Identifier texture) {
        if (!renderState.isInvisible && Boolean.TRUE.equals(((GeoRenderState) renderState).getGeckolibData(PETRIFIED))) {
            return RenderTypes.entityCutout(PETRIFIED_TEXTURE);
        }

        return super.getRenderType(renderState, texture);
    }

}
