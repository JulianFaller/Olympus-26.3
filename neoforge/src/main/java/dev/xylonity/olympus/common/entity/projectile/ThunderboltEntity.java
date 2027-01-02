package dev.xylonity.olympus.common.entity.projectile;

import dev.xylonity.olympus.common.event.AbilityTargets;

import dev.xylonity.olympus.common.ascent.Powers;
import dev.xylonity.olympus.common.ascent.Relics;
import dev.xylonity.olympus.common.item.ability.BidentMinionAbility;
import dev.xylonity.olympus.config.OlympusConfig;
import dev.xylonity.olympus.registry.OlympusDamageTypes;
import dev.xylonity.olympus.registry.OlympusEntities;
import dev.xylonity.olympus.registry.OlympusItems;
import dev.xylonity.olympus.registry.OlympusSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class ThunderboltEntity extends ThrowableItemProjectile {
    private Vec3 origin;

    public ThunderboltEntity(EntityType<? extends ThunderboltEntity> type, Level level) {
        super(type, level);
    }

    public ThunderboltEntity(Level level, LivingEntity owner, ItemStack stack) {
        super(OlympusEntities.THUNDERBOLT.get(), owner, level, stack);
        origin = position();
    }

    @Override
    protected Item getDefaultItem() {
        return OlympusItems.THUNDERBOLT.get();
    }

    @Override
    public boolean canUsePortal(boolean ignorePassenger) {
        return false;
    }

    private boolean outOfRange() {
        int range = OlympusConfig.INSTANCE.relicRange.get();
        return origin == null || position().distanceToSqr(origin) > range * range;
    }

    @Override
    public void tick() {
        super.tick();
        if (isRemoved()) return;
        if (level().isClientSide()) {
            for (int i = 0; i < 5; i++) {
                Vec3 point = position().subtract(getDeltaMovement().scale(i * 0.2));
                level().addParticle(ParticleTypes.ELECTRIC_SPARK, point.x, point.y, point.z, 0, 0, 0);
            }
        } else if (outOfRange() || tickCount >= 80) {
            discard();
        }
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        if (!super.canHitEntity(entity) || !entity.isAlive() || !(getOwner() instanceof ServerPlayer player)) return false;
        if (entity instanceof ServerPlayer opponent) {
            return !opponent.isCreative() && !opponent.isSpectator() && opponent.canHarmPlayer(player)
                    && AbilityTargets.allowed(player, opponent, OlympusConfig.INSTANCE.thunderboltFriendlyFire);
        }
        return entity instanceof Mob mob && !BidentMinionAbility.isMinion(mob)
                && AbilityTargets.allowed(player, mob, OlympusConfig.INSTANCE.thunderboltFriendlyFire);
    }

    @Override
    protected void onHit(HitResult hit) {
        if (!(level() instanceof ServerLevel serverLevel)) return;
        if (getOwner() instanceof ServerPlayer player && player.level() == serverLevel
                && !outOfRange() && Relics.allowed(player, getItem())) {
            Vec3 point = hit.getLocation();
            if (hit instanceof net.minecraft.world.phys.BlockHitResult block) {
                dev.xylonity.olympus.common.ascent.ZeusTrial.hit(player, block.getBlockPos());
            }
            Powers.bolt(player, point);
            serverLevel.playSound(null, point.x, point.y, point.z, OlympusSounds.ZEUS_BRACERS_LIGHTNING_STRIKE.get(),
                    SoundSource.PLAYERS, 1, 1);
            if (hit instanceof EntityHitResult target) {
                var config = OlympusConfig.INSTANCE;
                int damage = (target.getEntity() instanceof ServerPlayer ? config.thunderboltPlayerDamage : config.thunderboltDamage).get();
                if (damage > 0) target.getEntity().hurtServer(serverLevel, player.damageSources().source(OlympusDamageTypes.LIGHTNING, player),
                        damage);
            }
        }
        discard();
    }
}
