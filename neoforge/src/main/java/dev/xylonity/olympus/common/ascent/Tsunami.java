package dev.xylonity.olympus.common.ascent;

import dev.xylonity.olympus.common.event.AbilityTargets;

import dev.xylonity.olympus.common.item.ability.BidentMinionAbility;
import dev.xylonity.olympus.config.OlympusConfig;
import dev.xylonity.olympus.network.payload.TsunamiPayload;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import dev.xylonity.olympus.registry.OlympusSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.network.PacketDistributor;
import java.lang.ref.WeakReference;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class Tsunami {
    private final TsunamiPayload wave;
    private final ServerLevel level;
    private final UUID casterId;
    private final WeakReference<ServerPlayer> casterRef;
    private final long start;
    private final Set<UUID> hit = new HashSet<>();

    public Tsunami(ServerPlayer player) {
        level = player.level();
        casterId = player.getUUID();
        casterRef = new WeakReference<>(player);
        start = level.getGameTime();
        Vec3 origin = player.position();
        Vec3 forward = Vec3.directionFromRotation(0, player.getYRot());
        Vec3 from = origin.add(0, 1.1, 0);
        Vec3 end = from.add(forward.scale(OlympusConfig.INSTANCE.ultimateRadius.get()));
        double range = from.distanceTo(clip(from, end).getLocation());
        wave = new TsunamiPayload(origin, forward, range);
        PacketDistributor.sendToPlayersNear(level, null, origin.x, origin.y, origin.z, 64 + range, wave);
        level.playSound(null, player.blockPosition(), OlympusSounds.WAVE.get(), SoundSource.PLAYERS, 2, 0.6F);
    }

    private HitResult clip(Vec3 from, Vec3 end) {
        return level.clip(new ClipContext(from, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
    }

    public boolean tick() {
        ServerPlayer caster = level.getServer().getPlayerList().getPlayer(casterId);
        if (caster == null) {
            ServerPlayer ref = casterRef.get();
            if (ref != null && !ref.isRemoved()) caster = ref;
        }
        return tickInternal(caster);
    }

    public boolean tick(ServerPlayer player) {
        return tickInternal(player);
    }

    private boolean tickInternal(ServerPlayer caster) {
        long age = level.getGameTime() - start;
        if (age > Math.ceil(wave.range() * 2)) return false;
        double distance = wave.distance(age);
        double width = wave.halfWidth(distance);
        Vec3 center = wave.origin().add(wave.forward().scale(distance));
        AABB area = new AABB(center.add(0, -0.5, 0), center.add(0, wave.height(distance), 0)).inflate(width, 0, width);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, area)) {
            if (!(mob instanceof Enemy) || !mob.isAlive() || (caster != null
                    && !AbilityTargets.allowed(caster, mob, OlympusConfig.INSTANCE.tsunamiFriendlyFire))
                    || BidentMinionAbility.isMinion(mob) || hit.contains(mob.getUUID())) continue;
            Vec3 offset = mob.position().subtract(wave.origin());
            double along = offset.dot(wave.forward());
            double radius = mob.getBbWidth() / 2;
            if (along < 0 || along > wave.range() + radius || Math.abs(along - distance) > 0.6 + radius
                    || Math.abs(offset.dot(wave.side())) > width + radius) continue;
            if (clip(wave.origin().add(0, 1.1, 0), mob.getBoundingBox().getCenter()).getType() != HitResult.Type.MISS) continue;
            var source = caster != null ? caster.damageSources().playerAttack(caster) : level.damageSources().drown();
            if (!mob.hurtServer(level, source, OlympusConfig.INSTANCE.ultimateDamage.get() * 2)) continue;
            hit.add(mob.getUUID());
            double scale = 1.0 - Math.clamp(mob.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0.0, 1.0);
            if (scale > 0.0) {
                mob.setDeltaMovement(wave.forward().scale(2 * scale).add(0, 0.75 * scale, 0));
                mob.needsSync = true;
            }
            level.sendParticles(ParticleTypes.SPLASH, mob.getX(), mob.getY() + 1, mob.getZ(), 45, 0.7, 0.8, 0.7, 0.2);
        }
        if (distance < wave.range()) return true;
        level.playSound(null, center.x, center.y, center.z, OlympusSounds.SPLASH.get(), SoundSource.PLAYERS, 2, 0.7F);
        return false;
    }
}
