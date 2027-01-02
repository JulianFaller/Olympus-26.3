package dev.xylonity.olympus.common.ascent;

import dev.xylonity.olympus.common.event.BossScaling;
import dev.xylonity.olympus.config.OlympusConfig;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/** A channelled attack. No blocks or persistent effects remain when the boss stops ticking. */
final class SoulPrison {
    private static final int RESCUE_TICKS = 20;
    private static final double REACH = 2.5;
    private final ServerPlayer captive;
    private final Vec3 center;
    private int remaining;
    private UUID rescuer;
    private int progress;

    SoulPrison(ServerPlayer captive) {
        this.captive = captive;
        center = captive.position();
        remaining = OlympusConfig.INSTANCE.kronosPrisonSeconds.get() * 20;
        captive.level().playSound(null, captive.getX(), captive.getY(), captive.getZ(), SoundEvents.CHAIN_PLACE, SoundSource.HOSTILE, 2, 0.6F);
    }

    void cancel(Kronos boss, ServerLevel level) {
        release(boss, level, false);
    }

    boolean tick(Kronos boss, ServerLevel level) {
        if (captive.level() != level || captive.isRemoved() || !boss.eligible(captive)) {
            return false;
        }
        if (captive.isPassenger()) {
            captive.stopRiding();
        }
        boolean hasAlly = false;
        ServerPlayer helper = null;
        for (var player : level.players()) {
            if (player == captive || player.isRemoved() || !boss.eligible(player)
                    || player.distanceToSqr(center) > 16 * 16 || !player.hasLineOfSight(captive)) continue;
            hasAlly = true;
            if (player.isShiftKeyDown() && player.distanceToSqr(center) <= REACH * REACH) {
                if (helper == null || player.getUUID().equals(rescuer)) helper = player;
            }
        }
        if (!hasAlly) return release(boss, level, false);

        if (captive.distanceToSqr(center) > 0.25) {
            captive.setDeltaMovement(Vec3.ZERO);
            if (level.noBlockCollision(captive, captive.getBoundingBox().move(center.subtract(captive.position())))) {
                captive.teleportTo(center.x, center.y, center.z);
            } else {
                captive.hurtServer(level, boss.abilityDamage(DamageTypes.MOB_ATTACK), OlympusConfig.INSTANCE.kronosPrisonDamage.get());
                return release(boss, level, true);
            }
        }
        if (helper == null || !helper.getUUID().equals(rescuer)) progress = 0;
        rescuer = helper == null ? null : helper.getUUID();
        if (helper != null && ++progress >= RESCUE_TICKS) {
            BossScaling.contribute(boss, helper);
            return release(boss, level, false);
        }
        if (remaining % 5 == 0) {
            drawBars(level);
            var prompt = Component.translatable("ascent.kronos.rescue", captive.getName(), (remaining + 19) / 20, progress * 5);
            for (var player : level.players()) {
                if (boss.eligible(player)) player.sendSystemMessage(prompt, true);
            }
        }
        if (--remaining > 0) return true;
        captive.hurtServer(level, boss.abilityDamage(DamageTypes.MOB_ATTACK), OlympusConfig.INSTANCE.kronosPrisonDamage.get());
        return release(boss, level, true);
    }

    private boolean release(Kronos boss, ServerLevel level, boolean expired) {
        level.playSound(null, center.x, center.y, center.z, SoundEvents.CHAIN_BREAK, SoundSource.HOSTILE, 2, expired ? 0.5F : 1.5F);
        level.sendParticles(expired ? ParticleTypes.SOUL : ParticleTypes.TOTEM_OF_UNDYING,
                center.x, center.y + 1, center.z, 42, 0.5, 0.8, 0.5, 0.12);
        var message = Component.translatable(expired ? "ascent.kronos.expired" : "ascent.kronos.freed", captive.getName());
        for (var player : level.players()) {
            if (boss.eligible(player)) player.sendSystemMessage(message, true);
        }
        return false;
    }

    private void drawBars(ServerLevel level) {
        for (int i = 0; i < 8; i++) {
            Vec3 bar = center.add(new Vec3(0.95, 0.1, 0).yRot(i * (float) Math.PI / 4));
            for (int j = 0; j <= 4; j++) {
                level.sendParticles(i * RESCUE_TICKS < progress * 8 ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.SOUL_FIRE_FLAME,
                        bar.x, bar.y + j * 0.5, bar.z, 1, 0, 0, 0, 0);
            }
        }
    }
}
