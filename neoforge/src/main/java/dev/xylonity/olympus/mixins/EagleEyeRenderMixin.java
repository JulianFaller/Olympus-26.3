package dev.xylonity.olympus.mixins;

import dev.xylonity.olympus.config.OlympusConfig;
import dev.xylonity.olympus.registry.OlympusAttachments;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EagleEyeRenderMixin {

    // Vanilla scales render distance by entity size, hiding small mobs before the edge of the scan.
    @Inject(method = "shouldRenderAtSqrDistance", at = @At("RETURN"), cancellable = true)
    private void olympus$showMarkedEnemy(double distanceSquared, CallbackInfoReturnable<Boolean> result) {
        if (result.getReturnValueZ()) return;
        Entity entity = (Entity) (Object) this;
        if (!entity.isCurrentlyGlowing()) return;
        Long until = entity.getExistingDataOrNull(OlympusAttachments.EAGLE_EYE_UNTIL);
        if (until == null || until <= entity.level().getGameTime()) return;
        int radius = OlympusConfig.INSTANCE.eagleEyeRadius.get();
        if (distanceSquared <= radius * radius) result.setReturnValue(true);
    }
}
