package dev.xylonity.olympus.common.entity;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import dev.xylonity.olympus.common.item.ability.BidentMinionAbility;
import dev.xylonity.olympus.config.OlympusConfig;
import dev.xylonity.olympus.registry.OlympusMobEffects;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.EnumSet;

public class CursedHopliteEntity extends Monster implements GeoEntity {
    private static final EntityDataAccessor<Boolean> PHALANX = SynchedEntityData.defineId(CursedHopliteEntity.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation MARCH = RawAnimation.begin().thenLoop("march");
    private static final RawAnimation THRUST = RawAnimation.begin().thenLoop("thrust");
    private static final RawAnimation BRACE = RawAnimation.begin().thenLoop("brace");
    private static final RawAnimation CARRY = RawAnimation.begin().thenLoop("carry");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public CursedHopliteEntity(EntityType<? extends Monster> type, Level level) {
        this(type, level, false);
    }

    protected CursedHopliteEntity(EntityType<? extends Monster> type, Level level, boolean captain) {
        super(type, level);
        var config = OlympusConfig.INSTANCE;
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(captain ? config.captainHealth.get() : config.hopliteHealth.get());
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(captain ? config.captainDamage.get() : config.hopliteDamage.get());
        setHealth(getMaxHealth());
        xpReward = captain ? 24 : 7;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MOVEMENT_SPEED, 0.26)
                .add(Attributes.FOLLOW_RANGE, 28).add(Attributes.ARMOR, 6).add(Attributes.KNOCKBACK_RESISTANCE, 0.3);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("movement", 2, state -> state.setAndContinue(state.isMoving() ? MARCH : IDLE)));
        controllers.add(new AnimationController<>("arms", 1, state ->
                state.setAndContinue(isSwinging() ? THRUST : isInPhalanx() ? BRACE : CARRY)));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PHALANX, false);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
            EntitySpawnReason reason, SpawnGroupData group) {
        if (reason == EntitySpawnReason.STRUCTURE) {
            setPersistenceRequired();
            setHomeTo(blockPosition(), 15);
        }
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SpearGoal());
        goalSelector.addGoal(2, new MoveTowardsRestrictionGoal(this, 1));
        goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    private boolean incapacitated() {
        return hasEffect(OlympusMobEffects.PETRIFIED) || hasEffect(OlympusMobEffects.LIGHTNING_STUN);
    }

    public boolean isInPhalanx() {
        return entityData.get(PHALANX) && !incapacitated();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        Vec3 origin = source.getSourcePosition();
        if (isInPhalanx() && !isSwinging() && origin != null && !source.is(DamageTypeTags.BYPASSES_SHIELD)
                && Vec3.directionFromRotation(0, yBodyRot).dot(origin.subtract(position()).horizontal().normalize()) > 0.5) {
            damage *= 1 - OlympusConfig.INSTANCE.phalanxReduction.get() / 100F;
            playSound(SoundEvents.SHIELD_BLOCK.value(), 0.8F, 0.85F);
        }
        return super.hurtServer(level, source, damage);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.WITHER_SKELETON_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SKELETON_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WITHER_SKELETON_DEATH;
    }

    private final class SpearGoal extends Goal {
        private int nextMove;
        private int nextStrike;

        private SpearGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            var target = getTarget();
            return target != null && target.isAlive() && canAttack(target) && !incapacitated();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            setAggressive(true);
            nextMove = 0;
        }

        @Override
        public void stop() {
            setAggressive(false);
            entityData.set(PHALANX, false);
            getNavigation().stop();
        }

        @Override
        public void tick() {
            var target = getTarget();
            if (target == null || incapacitated()) return;
            getLookControl().setLookAt(target, 35, 35);
            if (tickCount >= nextMove) {
                nextMove = tickCount + 7;
                advance(target);
            }
            if (getNavigation().isDone() && hasLineOfSight(target)) {
                lookAt(target, 35, 35);
                setYBodyRot(getYRot());
            }
            if (tickCount >= nextStrike && distanceToSqr(target) <= 6.25 && hasLineOfSight(target)) {
                nextStrike = tickCount + 26;
                swingForAttack(InteractionHand.MAIN_HAND);
                playSound(SoundEvents.SPEAR_ATTACK.value(), 0.8F, 0.9F);
                doHurtTarget(getServerLevel(CursedHopliteEntity.this), target);
            }
        }

        private void advance(LivingEntity target) {
            var line = level().getEntitiesOfClass(CursedHopliteEntity.class, getBoundingBox().inflate(3, 1, 3),
                    ally -> ally != CursedHopliteEntity.this && ally.isAlive() && !ally.isNoAi() && !ally.incapacitated()
                            && ally.getTarget() == target && hasLineOfSight(ally)
                            && BidentMinionAbility.isMinion(ally) == BidentMinionAbility.isMinion(CursedHopliteEntity.this));
            entityData.set(PHALANX, !line.isEmpty());
            if (!line.isEmpty() && line.size() <= 2 && distanceToSqr(target) < 64 && hasLineOfSight(target)) {
                // Use a shared approach vector, then spread the rank perpendicular to it.
                line.add(CursedHopliteEntity.this);
                line.sort(Comparator.comparingInt(CursedHopliteEntity::getId));
                Vec3 middle = Vec3.ZERO;
                for (var member : line) middle = middle.add(member.position());
                Vec3 normal = middle.scale(1.0 / line.size()).subtract(target.position()).horizontal().normalize();
                double offset = (line.indexOf(CursedHopliteEntity.this) - (line.size() - 1) / 2.0) * 1.15;
                Vec3 slot = target.position().add(normal.scale(1.55)).add(-normal.z * offset, 0, normal.x * offset);
                if (distanceToSqr(slot) < 0.6) {
                    getNavigation().stop();
                    return;
                }
                if (getNavigation().moveTo(slot.x, slot.y, slot.z, 1)) return;
            }
            getNavigation().moveTo(target, 1.05);
        }
    }
}
