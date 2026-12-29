package dev.xylonity.olympus.client.entity.renderer;

import dev.xylonity.olympus.registry.OlympusEntities;
import dev.xylonity.olympus.common.entity.CerberusEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

public final class CerberusRenderer extends OlympusGeoEntityRenderer<CerberusEntity> {
    public CerberusRenderer(EntityRendererProvider.Context context) {
        super(context, OlympusEntities.CERBERUS.get());
    }
}
