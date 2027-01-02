package dev.xylonity.olympus.common.ascent;

import dev.xylonity.olympus.common.tartaros.TideCourse;
import dev.xylonity.olympus.config.OlympusConfig;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

final class TideChase {
    private static final OlympusConfig CONFIG = OlympusConfig.INSTANCE;
    private final ServerBossEvent bar = new ServerBossEvent(UUID.randomUUID(), Component.empty(),
            BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
    private ElderGuardian hunter;
    private int grace;
    private int next;
    private boolean exiting;

    void clear() {
        bar.removeAllPlayers();
        if (hunter != null) hunter.discard();
        hunter = null;
    }

    private void emerge(ServerPlayer p, int progress) {
        next = Math.max(2, Math.min(progress, TideCourse.HATCHES.size() - 1));
        exiting = false;
        grace = CONFIG.tideHeadStartTicks.get();
        var level = p.level();
        hunter = new ElderGuardian(EntityTypes.ELDER_GUARDIAN, level) {
            @Override public boolean shouldBeSaved() { return false; }
            @Override public boolean isPushable() { return false; }
            @Override public void checkDespawn() {}
        };
        hunter.setNoAi(true);
        hunter.setNoGravity(true);
        hunter.setPermanentlyInvulnerable(true);
        hunter.setMoving(true);
        hunter.setCustomName(Component.translatable("ascent.tide.hunter"));
        hunter.setYRot(-90);
        hunter.setYHeadRot(-90);
        hunter.setYBodyRot(-90);
        Vec3 start = next == 2 ? new Vec3(206.5, 103, 0.5)
                : Vec3.atCenterOf(TideCourse.HATCHES.get(next - 1)).add(2, 0, 0);
        hunter.setPos(start.add(0, -hunter.getBbHeight() / 2, 0));
        if (!level.addFreshEntity(hunter)) {
            hunter = null;
            return;
        }
        level.playSound(null, p.blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 0.8F, 0.85F);
        level.sendParticles(ParticleTypes.BUBBLE, start.x, start.y, start.z, 65, 1, 1, 1, 0.12);
    }

    // Approach and leave each hatch straight so the full width of the guardian fits.
    private void swim(ServerPlayer p) {
        var gates = TideCourse.HATCHES;
        Vec3 center = hunter.getBoundingBox().getCenter();
        Vec3 destination = next < gates.size()
                ? Vec3.atCenterOf(gates.get(next)).add(exiting ? 2 : -2, 0, 0)
                : new Vec3(TideCourse.EAST, 104, 0.5);
        Vec3 offset = destination.subtract(center);
        double speed = CONFIG.tideHunterSpeed.get() / 20.0;
        if (center.x >= 248) speed *= 1.15;
        if (p.getX() - center.x > 14) speed *= 1.75;
        Vec3 move = offset.normalize().scale(Math.min(speed, offset.length()));
        float yaw = (float) Math.toDegrees(Math.atan2(-move.x, move.z));
        hunter.setYRot(yaw);
        hunter.setYHeadRot(yaw);
        hunter.setYBodyRot(yaw);
        hunter.setXRot((float) Math.toDegrees(-Math.atan2(move.y, move.horizontalDistance())));
        hunter.setDeltaMovement(Vec3.ZERO);
        hunter.setPos(hunter.position().add(move));
        if (offset.length() <= speed && next < gates.size()) {
            if (exiting) next++;
            exiting = !exiting;
        }
        // The pressure front spans the lane, including the surface above the wreck.
        if (p.tickCount % 2 == 0) {
            p.level().sendParticles(ParticleTypes.BUBBLE, center.x, 102.8, 0.5, 42, 0.12, 1.5, 2.8, 0.06);
            p.level().sendParticles(ParticleTypes.SPLASH, center.x, 106, 0.5, 24, 0.1, 0, 2.8, 0.1);
        }
    }

    boolean caught(ServerPlayer p, int progress, boolean bell, long left) {
        if (hunter != null && hunter.isRemoved()) hunter = null;
        if (hunter == null && (bell || progress >= 2 && p.getX() >= 205)) emerge(p, progress);
        if (hunter != null) {
            if (grace > 0) grace--;
            else swim(p);
            if (grace == 0 && hunter.getX() >= p.getX()) {
                p.level().playSound(null, p.blockPosition(), SoundEvents.ELDER_GUARDIAN_DEATH, SoundSource.HOSTILE, 1, 0.7F);
                p.level().sendParticles(ParticleTypes.SPLASH, p.getX(), p.getY() + 1, p.getZ(), 70, 0.7, 0.5, 0.7, 0.25);
                return true;
            }
        }
        int gap = hunter == null ? Integer.MAX_VALUE : (int) Math.ceil(p.getX() - hunter.getX());
        boolean danger = left <= 100 || grace == 0 && gap <= 5;
        int seconds = (int) ((left + 19) / 20);
        int duration = bell ? CONFIG.bellSeconds.get() : CONFIG.tideSeconds.get();
        bar.setProgress(Math.min(1, left / (duration * 20F)));
        bar.setColor(danger ? BossEvent.BossBarColor.RED : bell ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.BLUE);
        var title = bell ? Component.translatable("ascent.tide.bell", seconds)
                : Component.translatable("ascent.tide.time", progress, TideCourse.HATCHES.size(), seconds);
        if (hunter != null) title.append(grace > 0 ? Component.translatable("ascent.tide.wake", (grace + 19) / 20)
                : Component.translatable("ascent.tide.gap", gap));
        bar.setName(title);
        bar.addPlayer(p);
        if (danger && left % 10 == 0) {
            p.level().playSound(null, p.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 0.8F, 1.25F);
        }
        return false;
    }
}
