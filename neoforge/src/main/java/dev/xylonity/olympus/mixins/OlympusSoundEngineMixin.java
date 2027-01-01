package dev.xylonity.olympus.mixins;

import dev.xylonity.olympus.client.ClientPreferences;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SoundEngine.class)
public abstract class OlympusSoundEngineMixin {
    @Shadow
    private float calculateVolume(float volume, SoundSource source) {
        throw new AssertionError();
    }

    @Redirect(
            method = "play(Lnet/minecraft/client/resources/sounds/SoundInstance;)Lnet/minecraft/client/sounds/SoundEngine$PlayResult;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/sounds/SoundEngine;calculateVolume(FLnet/minecraft/sounds/SoundSource;)F")
    )
    private float olympus$scalePlayVolume(SoundEngine self, float volume, SoundSource source, SoundInstance instance) {
        float calculated = calculateVolume(volume, source);
        return volume > 1.0F ? ClientPreferences.volume(instance.getIdentifier(), calculated) : calculated;
    }

    @Inject(method = "calculateVolume(Lnet/minecraft/client/resources/sounds/SoundInstance;)F", at = @At("RETURN"), cancellable = true)
    private void olympus$scaleInstanceVolume(SoundInstance instance, CallbackInfoReturnable<Float> result) {
        if (instance.getVolume() > 1.0F) {
            float calculated = result.getReturnValueF();
            float adjusted = ClientPreferences.volume(instance.getIdentifier(), calculated);
            if (calculated != adjusted) result.setReturnValue(adjusted);
        }
    }
}
