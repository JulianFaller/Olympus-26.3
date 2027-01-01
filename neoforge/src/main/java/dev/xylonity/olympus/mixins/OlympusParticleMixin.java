package dev.xylonity.olympus.mixins;

import dev.xylonity.olympus.client.ClientPreferences;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ParticleEngine.class)
public abstract class OlympusParticleMixin {
    @Inject(method = "createParticle", at = @At("HEAD"), cancellable = true)
    private void olympus$filter(ParticleOptions options, double x, double y, double z, double dx, double dy, double dz,
                                CallbackInfoReturnable<Particle> result) {
        if (!ClientPreferences.allowParticle(options)) result.setReturnValue(null);
    }
}
