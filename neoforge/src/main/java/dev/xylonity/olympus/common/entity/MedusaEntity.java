package dev.xylonity.olympus.common.entity;

import dev.xylonity.olympus.common.event.BossHealth;
import dev.xylonity.olympus.common.event.BossScaling;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import dev.xylonity.olympus.common.effect.PetrifiedEffect;
import dev.xylonity.olympus.common.entity.projectile.MedusaVenomEntity;
import dev.xylonity.olympus.config.OlympusConfig;
import dev.xylonity.olympus.registry.OlympusEntities;
import dev.xylonity.olympus.registry.OlympusMobEffects;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.UUID;

public final class MedusaEntity extends Monster implements GeoEntity, BossScaling.ParticipantBoss {
    private static final OlympusConfig CONFIG = OlympusConfig.INSTANCE;
    private static final EntityDataAccessor<Integer> CAST = SynchedEntityData.defineId(MedusaEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> ENRAGED = SynchedEntityData.defineId(MedusaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final DustParticleOptions VENOM = new DustParticleOptions(0x75FF47, 1.25F);
    private static final int IDLE = 0, GAZE = 1, VOLLEY = 2, BROOD = 3, SWEEP = 4;
    private static final RawAnimation[] ANIMATIONS = {
            loop("idle"), loop("gaze"), loop("volley"), loop("brood"), loop("sweep"), loop("walk"), loop("strike")
    };
    private static final RawAnimation MASK = loop("mask");
    private static final RawAnimation BROKEN = loop("broken");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bar = new ServerBossEvent(UUID.randomUUID(), getDisplayName(),
            BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.PROGRESS);
    private int cooldown = 35;
    private int remaining;
    private int nextCast = GAZE;

    public MedusaEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(CONFIG.medusaHealth.get());
        getAttribute(Attributes.ARMOR).setBaseValue(CONFIG.medusaArmor.get());
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(CONFIG.medusaDamage.get());
        getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(CONFIG.medusaRange.get());
        setHealth(getMaxHealth());
        xpReward = 100;
    }

    private static RawAnimation loop(String name) {
        return RawAnimation.begin().thenLoop(name);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("body", 2, state -> {
            int cast = entityData.get(CAST);
            return state.setAndContinue(ANIMATIONS[cast != IDLE ? cast : isSwinging() ? 6 : state.isMoving() ? 5 : IDLE]);
        }));
        controllers.add(new AnimationController<>("mask", 0, state -> state.setAndContinue(isEnraged() ? BROKEN : MASK)));
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MOVEMENT_SPEED, 0.26)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CAST, IDLE);
        builder.define(ENRAGED, false);
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    public boolean isEnraged() {
        return entityData.get(ENRAGED);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("MaskBroken", isEnraged());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        bar.setName(getDisplayName());
        if (input.getBooleanOr("MaskBroken", false)) breakMask();
    }

    private void breakMask() {
        entityData.set(ENRAGED, true);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.34);
        bar.setColor(BossEvent.BossBarColor.PURPLE);
        cooldown = Math.min(cooldown, 20);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1, true) {
            @Override
            protected boolean canPerformAttack(LivingEntity target) {
                return remaining == 0 && super.canPerformAttack(target);
            }
        });
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void setCustomName(@Nullable Component name) {
        super.setCustomName(name);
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

    private boolean eligible(Player player) {
        return player.isAlive() && !player.isSpectator() && !player.isCreative() && canAttack(player)
                && distanceToSqr(player) <= CONFIG.medusaRange.get() * CONFIG.medusaRange.get();
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        BossHealth.update(bar, this, "2");
        if (tickCount % 10 == 0) {
            for (var player : List.copyOf(bar.getPlayers())) {
                if (player.isRemoved() || player.level() != level || !isAlive() || isNoAi() || distanceToSqr(player) > 1600) {
                    bar.removePlayer(player);
                }
            }
            if (isAlive() && !isNoAi()) {
                for (var player : level.players()) {
                    if (distanceToSqr(player) <= 1600) bar.addPlayer(player);
                }
            }
        }
        if (!isAlive() || isNoAi() || hasEffect(OlympusMobEffects.PETRIFIED) || hasEffect(OlympusMobEffects.LIGHTNING_STUN)) {
            if (remaining > 0 || entityData.get(CAST) != IDLE) finishCast();
            return;
        }
        if (!isEnraged() && getHealth() <= getMaxHealth() * 0.5F) {
            breakMask();
            playSound(SoundEvents.AMETHYST_BLOCK_BREAK, 2, 0.65F);
            level.sendParticles(ParticleTypes.CRIT, getX(), getEyeY(), getZ(), 45, 0.45, 0.4, 0.45, 0.4);
        }
        if (!(getTarget() instanceof Player target) || !eligible(target)) {
            if (remaining > 0) finishCast();
            return;
        }
        if (remaining == 0) {
            if (--cooldown > 0 || !hasLineOfSight(target)) return;
            int cast = nextCast;
            nextCast = cast == SWEEP ? GAZE : cast + 1;
            if (cast == BROOD && CONFIG.broodSize.get() == 0) cast = VOLLEY;
            if (cast == SWEEP && distanceTo(target) > CONFIG.tailRadius.get() + 1) cast = VOLLEY;
            entityData.set(CAST, cast);
            remaining = switch (cast) {
                case GAZE -> CONFIG.gazeWarningTicks.get();
                case BROOD -> 20;
                default -> 14;
            };
            playSound(switch (cast) {
                case GAZE -> SoundEvents.WARDEN_SONIC_CHARGE;
                case BROOD -> SoundEvents.EVOKER_PREPARE_SUMMON;
                default -> SoundEvents.SILVERFISH_AMBIENT;
            }, 1.5F, 1.25F);
        }

        getNavigation().stop();
        setDeltaMovement(0, getDeltaMovement().y, 0);
        getLookControl().setLookAt(target, 45, 45);
        int cast = entityData.get(CAST);
        if (cast == GAZE) warnGaze(level);
        if (cast == SWEEP && remaining % 3 == 0) ring(level, CONFIG.tailRadius.get());
        if (--remaining > 0) return;
        switch (cast) {
            case GAZE -> {
                for (var player : level.players()) {
                    if (eligible(player) && isLookingAtMe(player, 0.1, false, false, getEyeY())) {
                        PetrifiedEffect.apply(level, this, player, CONFIG.petrifyTicks.get());
                    }
                }
            }
            case VOLLEY -> {
                if (hasLineOfSight(target)) volley(level, target);
            }
            case BROOD -> summonSnakes(level);
            case SWEEP -> sweep(level);
        }
        finishCast();
    }

    private void finishCast() {
        entityData.set(CAST, IDLE);
        remaining = 0;
        cooldown = CONFIG.attackIntervalTicks.get() * (isEnraged() ? 2 : 3) / 3;
    }

    private void warnGaze(ServerLevel level) {
        if (remaining % 10 == 0 || remaining == CONFIG.gazeWarningTicks.get()) {
            for (var player : level.players()) {
                if (eligible(player) && hasLineOfSight(player)) {
                    player.sendOverlayMessage(Component.translatable("olympus.medusa.look_away").withStyle(net.minecraft.ChatFormatting.GREEN));
                }
            }
        }
        Vec3 front = getLookAngle().multiply(1, 0, 1).normalize();
        Vec3 eyes = getEyePosition().add(front.scale(0.52));
        for (int side : new int[]{-1, 1}) {
            level.sendParticles(VENOM, eyes.x + side * front.z * 0.19, eyes.y, eyes.z - side * front.x * 0.19,
                    3, 0.035, 0.04, 0.035, 0);
        }
    }

    private void volley(ServerLevel level, Player target) {
        var aim = target.getEyePosition().subtract(getEyePosition());
        double distance = aim.length();
        aim = aim.add(target.getDeltaMovement().scale(Math.min(10, distance / 2.2)))
                .add(0, 0.005 * distance * distance - 0.35, 0);
        int width = isEnraged() ? 2 : 1;
        for (int i = -width; i <= width; i++) {
            var venom = new MedusaVenomEntity(level, this);
            var shot = aim.yRot(i * 0.13F);
            venom.shoot(shot.x, shot.y, shot.z, 2.2F, 0.45F);
            level.addFreshEntity(venom);
        }
        playSound(SoundEvents.LLAMA_SPIT, 1.4F, 0.85F);
    }

    private void summonSnakes(ServerLevel level) {
        int count = CONFIG.broodSize.get();
        int nearby = level.getEntitiesOfClass(GorgonSnakeEntity.class, getBoundingBox().inflate(32)).size();
        for (int i = 0; i < count && nearby < count * 2; i++) {
            double angle = 2 * Math.PI * i / count;
            var pos = blockPosition().offset((int) Math.round(2 * Math.cos(angle)), 0, (int) Math.round(2 * Math.sin(angle)));
            var type = OlympusEntities.GORGON_SNAKE.get();
            if (!level.getBlockState(pos.below()).isSolid() || !level.noCollision(type.getDimensions().makeBoundingBox(Vec3.atBottomCenterOf(pos)))) continue;
            var snake = type.spawn(level, pos, EntitySpawnReason.MOB_SUMMONED);
            if (snake != null) {
                snake.bind(this);
                nearby++;
            }
        }
    }

    private void ring(ServerLevel level, double radius) {
        for (int i = 0; i < 32; i++) {
            double angle = Math.PI * i / 16;
            level.sendParticles(VENOM, getX() + radius * Math.cos(angle), getY() + 0.2,
                    getZ() + radius * Math.sin(angle), 1, 0, 0, 0, 0);
        }
    }

    private void sweep(ServerLevel level) {
        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, 0.65F);
        for (var player : level.players()) {
            if (!eligible(player) || distanceTo(player) > CONFIG.tailRadius.get() || !hasLineOfSight(player)) continue;
            var source = damageSources().mobAttack(this);
            int damage = CONFIG.tailDamage.get();
            if (player.hurtServer(level, source, damage)) {
                player.knockback(1.7, getX() - player.getX(), getZ() - player.getZ(), source, damage);
            }
        }
    }
}
