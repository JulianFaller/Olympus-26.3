package dev.xylonity.olympus.mixins;

import dev.xylonity.olympus.common.event.BossScaling;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// LivingHealEvent does not retain the owner of the thrown potion.
@Mixin(targets = "net.minecraft.world.effect.HealOrHarmMobEffect")
public abstract class HealOrHarmMobEffectMixin {
    @Inject(method = "applyInstantaneousEffect", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;heal(F)V"))
    private void olympus$creditHealer(ServerLevel level, Entity source, Entity owner, LivingEntity target,
                                       int amplification, double scale, CallbackInfo callback) {
        if (owner instanceof ServerPlayer healer && target instanceof ServerPlayer fighter
                && fighter.getHealth() < fighter.getMaxHealth() && scale * (4 << amplification) >= 0.5) {
            BossScaling.support(fighter, healer);
        }
    }
}
