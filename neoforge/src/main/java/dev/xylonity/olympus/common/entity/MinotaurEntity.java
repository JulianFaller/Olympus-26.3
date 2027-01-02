package dev.xylonity.olympus.common.entity;

import dev.xylonity.olympus.common.event.BossHealth;
import dev.xylonity.olympus.common.event.BossScaling;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import dev.xylonity.olympus.config.OlympusConfig;
import dev.xylonity.olympus.registry.OlympusBlocks;
import dev.xylonity.olympus.registry.OlympusMobEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import org.jspecify.annotations.Nullable;

import java.util.List;

public final class MinotaurEntity extends Monster implements GeoEntity, BossScaling.ParticipantBoss {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation ATTACK = RawAnimation.begin().thenLoop("attack");
    private static final RawAnimation CHARGE = RawAnimation.begin().thenLoop("charge");

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("movement", 3, state ->
                state.setAndContinue(isSprinting() ? CHARGE : isSwinging() ? ATTACK : state.isMoving() ? WALK : IDLE)));
    }

    private final ServerBossEvent bar = new ServerBossEvent(java.util.UUID.randomUUID(), getDisplayName(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
    private int cooldown = 50;
    private int charge;
    private Vec3 direction = Vec3.ZERO;

    public MinotaurEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(OlympusConfig.INSTANCE.minotaurHealth.get());
        setHealth(getMaxHealth());
        xpReward = 50;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.ATTACK_DAMAGE, 8).add(Attributes.ARMOR, 6)
                .add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1, true) {
            @Override
            protected boolean canPerformAttack(net.minecraft.world.entity.LivingEntity target) {
                // A normal hit would give the victim damage immunity just before impact.
                return charge == 0 && super.canPerformAttack(target);
            }
        });
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
        bar.setName(getDisplayName());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        bar.setName(getDisplayName());
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    @Override
    public void die(DamageSource source) {
        bar.removeAllPlayers();
        super.die(source);
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        bar.removeAllPlayers();
        super.remove(reason);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        BossHealth.update(bar, this, "2");
        if (tickCount % 10 == 0) {
            for (ServerPlayer player : List.copyOf(bar.getPlayers())) {
                if (player.isRemoved() || player.level() != level || !isAlive() || isNoAi() || distanceToSqr(player) >= 900) {
                    bar.removePlayer(player);
                }
            }
            if (isAlive() && !isNoAi()) {
                for (ServerPlayer player : level.players()) {
                    if (distanceToSqr(player) < 900) bar.addPlayer(player);
                }
            }
        }
        if (!isAlive() || isNoAi() || hasEffect(OlympusMobEffects.PETRIFIED) || hasEffect(OlympusMobEffects.LIGHTNING_STUN)) {
            charge = 0;
            setSprinting(false);
            return;
        }
        var target = getTarget();
        if (charge == 0) {
            setSprinting(false);
            if (--cooldown > 0 || target == null || distanceToSqr(target) < 16 || !hasLineOfSight(target)) return;
            direction = target.position().subtract(position()).multiply(1, 0, 1).normalize();
            charge = 32;
            cooldown = getHealth() < getMaxHealth() / 2 ? 40 : 80;
            playSound(SoundEvents.RAVAGER_ROAR, 1, 0.7F);
        }
        getNavigation().stop();
        float yaw = (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
        setSprinting(true);
        if (--charge >= 12) {
            setDeltaMovement(0, getDeltaMovement().y, 0);
            level.sendParticles(ParticleTypes.ANGRY_VILLAGER, getX(), getY() + 2.8, getZ(), 1, 0.4, 0.2, 0.4, 0);
            return;
        }
        if (OlympusConfig.INSTANCE.minotaurBreakWalls.get() && EventHooks.canEntityGrief(level, this)) {
            for (BlockPos pos : BlockPos.betweenClosed(getBoundingBox().move(direction))) {
                if (level.getBlockState(pos).is(OlympusBlocks.CRACKED_PENTELIC_MARBLE_BRICK.get())) {
                    level.destroyBlock(pos, false, this);
                }
            }
        }
        setDeltaMovement(direction.scale(0.95).add(0, getDeltaMovement().y, 0));
        for (Player victim : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(0.5))) {
            if (victim.isCreative() || victim.isSpectator() || !hasLineOfSight(victim)) continue;
            var source = damageSources().mobAttack(this);
            float damage = OlympusConfig.INSTANCE.minotaurChargeDamage.get();
            if (victim.hurtServer(level, source, damage)) victim.knockback(1.5, -direction.x, -direction.z, source, damage);
            charge = 0;
        }
    }
}
