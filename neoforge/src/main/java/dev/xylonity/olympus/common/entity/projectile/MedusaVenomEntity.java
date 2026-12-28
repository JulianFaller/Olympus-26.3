package dev.xylonity.olympus.common.entity.projectile;

import dev.xylonity.olympus.common.entity.GorgonSnakeEntity;
import dev.xylonity.olympus.common.entity.MedusaEntity;
import dev.xylonity.olympus.config.OlympusConfig;
import dev.xylonity.olympus.registry.OlympusEntities;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public final class MedusaVenomEntity extends ThrowableItemProjectile {
    private static final DustParticleOptions VENOM = new DustParticleOptions(0x9CEF42, 1.15F);

    public MedusaVenomEntity(EntityType<? extends MedusaVenomEntity> type, Level level) {
        super(type, level);
    }

    public MedusaVenomEntity(ServerLevel level, MedusaEntity owner) {
        super(OlympusEntities.MEDUSA_VENOM.get(), owner, level, new ItemStack(Items.SLIME_BALL));
    }

    @Override
    protected Item getDefaultItem() {
        return Items.SLIME_BALL;
    }

    @Override
    protected double getDefaultGravity() {
        return 0.05;
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        if (getOwner() instanceof MedusaEntity && (entity instanceof GorgonSnakeEntity || entity instanceof MedusaEntity)) return false;
        return super.canHitEntity(entity);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            for (int i = 0; i < 6; i++) {
                var point = position().subtract(getDeltaMovement().scale(i / 6.0));
                level().addParticle(VENOM, point.x, point.y, point.z, 0, 0, 0);
            }
        } else if (tickCount > 80) {
            discard();
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (!(level() instanceof ServerLevel level) || !(hit.getEntity() instanceof LivingEntity victim)) return;
        var owner = getOwner() instanceof LivingEntity source ? source : null;
        var config = OlympusConfig.INSTANCE;
        if (victim.hurtServer(level, damageSources().mobProjectile(this, owner), config.volleyDamage.get())) {
            victim.addEffect(new MobEffectInstance(MobEffects.POISON, config.poisonTicks.get()), owner);
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level() instanceof ServerLevel level) {
            var point = hit.getLocation();
            level.sendParticles(VENOM, point.x, point.y, point.z, 14, 0.18, 0.18, 0.18, 0.04);
            discard();
        }
    }
}
