package dev.xylonity.olympus.mixins;

import dev.xylonity.olympus.common.event.BossScaling;
import dev.xylonity.olympus.registry.OlympusAttachments;
import dev.xylonity.olympus.registry.OlympusItems;
import dev.xylonity.olympus.registry.OlympusMobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    @Inject(method = "getMaxHealth", at = @At("RETURN"), cancellable = true)
    private void olympus$encounterHealth(CallbackInfoReturnable<Float> callback) {
        if ((Object) this instanceof BossScaling.ParticipantBoss && callback.getReturnValueF() >= 1024F) {
            callback.setReturnValue(BossScaling.cappedHealth((LivingEntity) (Object) this, callback.getReturnValueF()));
        }
    }

    @Inject(method = "canBeSeenAsEnemy", at = @At("HEAD"), cancellable = true)
    private void olympus$hideEntitiesWithHadesInvisibility(final CallbackInfoReturnable<Boolean> callback) {
        final LivingEntity entity = (LivingEntity) (Object) this;
        if (entity.hasEffect(OlympusMobEffects.INVISIBILITY_OF_HADES)) {
            callback.setReturnValue(false);
        }

    }

    // Mob effects themselves are not normally sent to every tracking client.
    @Inject(method = "updateDirtyEffects", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;updateGlowingStatus()V"))
    private void olympus$syncStoneAppearance(CallbackInfo callback) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (entity.level().isClientSide()) return;
        boolean stone = entity.hasEffect(OlympusMobEffects.PETRIFIED);
        if (stone != Boolean.TRUE.equals(entity.getExistingDataOrNull(OlympusAttachments.PETRIFIED))) {
            if (stone) entity.setData(OlympusAttachments.PETRIFIED, true);
            else entity.removeData(OlympusAttachments.PETRIFIED);
        }
        boolean hadesInvisible = entity.hasEffect(OlympusMobEffects.INVISIBILITY_OF_HADES);
        if (hadesInvisible != Boolean.TRUE.equals(entity.getExistingDataOrNull(OlympusAttachments.HADES_INVISIBLE))) {
            if (hadesInvisible) entity.setData(OlympusAttachments.HADES_INVISIBLE, true);
            else entity.removeData(OlympusAttachments.HADES_INVISIBLE);
        }
    }

    @Inject(method = "canGlide(Z)Z", at = @At("HEAD"), cancellable = true)
    private void olympus$disableIcarusWingsInWater(boolean isNeoForgeConnection, CallbackInfoReturnable<Boolean> callback) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (entity.isInWater() && entity.getItemBySlot(EquipmentSlot.CHEST).is(OlympusItems.ICARUS_WINGS.get())) {
            callback.setReturnValue(false);
        }
    }

    @Inject(method = "isImmobile", at = @At("HEAD"), cancellable = true)
    private void olympus$petrified(final CallbackInfoReturnable<Boolean> callback) {
        if (((LivingEntity) (Object) this).hasEffect(OlympusMobEffects.PETRIFIED)) callback.setReturnValue(true);
    }

    @ModifyVariable(method = "travel", at = @At("HEAD"), argsOnly = true)
    private Vec3 olympus$stopMovementWhileStunned(final Vec3 input) {
        final LivingEntity entity = (LivingEntity) (Object) this;
        if (!entity.hasEffect(OlympusMobEffects.LIGHTNING_STUN) && !entity.hasEffect(OlympusMobEffects.PETRIFIED)) {
            return input;
        }

        final Vec3 movement = entity.getDeltaMovement();
        entity.setDeltaMovement(0.0D, movement.y, 0.0D);

        return Vec3.ZERO;
    }

}
