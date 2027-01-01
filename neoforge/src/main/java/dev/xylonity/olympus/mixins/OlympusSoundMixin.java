package dev.xylonity.olympus.mixins;

import dev.xylonity.olympus.client.ClientPreferences;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractSoundInstance.class)
public abstract class OlympusSoundMixin {
    @Shadow public abstract Identifier getIdentifier();

    @Inject(method = "getVolume", at = @At("RETURN"), cancellable = true)
    private void olympus$volume(CallbackInfoReturnable<Float> result) {
        float original = result.getReturnValueF();
        if (original > 1.0F) return;
        float adjusted = ClientPreferences.volume(getIdentifier(), original);
        if (original != adjusted) result.setReturnValue(adjusted);
    }
}
