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
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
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

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class HydraEntity extends Monster implements GeoEntity, BossScaling.ParticipantBoss {
    private static final OlympusConfig CONFIG = OlympusConfig.INSTANCE;
    private static final EntityDataAccessor<Integer> HEADS = SynchedEntityData.defineId(HydraEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CAST = SynchedEntityData.defineId(HydraEntity.class, EntityDataSerializers.INT);
    private static final int INITIAL_HEADS = 3;
    private static final int MAX_HEADS = 6;
    private static final int IDLE = 0, VENOM = 1, SWEEP = 2;
    private static final double SWEEP_RADIUS = 6.5;
    private static final double POOL_RADIUS = 2.25;
    private static final DustParticleOptions POISON = new DustParticleOptions(0xAFF736, 1.5F);
    private static final DustParticleOptions TAIL = new DustParticleOptions(0xFFA537, 1.4F);
    private static final RawAnimation[] MOTION = {loop("idle"), loop("venom"), loop("sweep"), loop("walk"), loop("bite")};
    private static final RawAnimation[] CROWNS = {loop("one"), loop("two"), loop("three"), loop("four"), loop("five"), loop("six")};
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bar = new ServerBossEvent(UUID.randomUUID(), getDisplayName(),
            BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.PROGRESS);
    private final List<Vec3> pools = new ArrayList<>();
    private final List<Integer> wounds = new ArrayList<>();
    private int peakHeads = INITIAL_HEADS;
    private int cooldown = 35;
    private int windup;
    private boolean sweepNext;

    public HydraEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        syncMaxHealth();
        getAttribute(Attributes.ARMOR).setBaseValue(CONFIG.hydraArmor.get());
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(CONFIG.hydraDamage.get());
        getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(CONFIG.hydraRange.get());
        setHealth(headCount() * headHealth());
        xpReward = 125;
    }

    public float headHealth() {
        return getMaxHealth() / peakHeads;
    }

    private void syncMaxHealth() {
        var maxHealth = getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null) maxHealth.setBaseValue(peakHeads * Math.max(1.0F, CONFIG.hydraHealth.get() / (float) INITIAL_HEADS));
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MOVEMENT_SPEED, 0.235)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.STEP_HEIGHT, 1.2);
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
        controllers.add(new AnimationController<>("motion", 2, state -> {
            int cast = entityData.get(CAST);
            return state.setAndContinue(MOTION[cast != IDLE ? cast : isSwinging() ? 4 : state.isMoving() ? 3 : IDLE]);
        }));
        controllers.add(new AnimationController<>("heads", 0, state ->
                state.setAndContinue(CROWNS[Math.clamp(headCount() - 1, 0, CROWNS.length - 1)])));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(HEADS, INITIAL_HEADS);
        builder.define(CAST, IDLE);
    }

    public int headCount() {
        return entityData.get(HEADS);
    }

    public int openWounds() {
        return wounds.size();
    }

    @Override
    public void heal(float amount) {
        if (amount > 0 && isAlive()) {
            setHealth(Math.min(headCount() * headHealth(), getHealth() + amount));
        }
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("HydraHeads", headCount());
        output.putInt("HydraPeakHeads", peakHeads);
        output.putIntArray("HydraWounds", wounds.stream().mapToInt(Integer::intValue).toArray());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        bar.setName(getDisplayName());
        int heads = Math.clamp(input.getIntOr("HydraHeads", INITIAL_HEADS), 1, MAX_HEADS);
        entityData.set(HEADS, heads);
        peakHeads = Math.clamp(input.getIntOr("HydraPeakHeads", Math.max(INITIAL_HEADS, heads)),
                Math.max(INITIAL_HEADS, heads), MAX_HEADS);
        syncMaxHealth();
        float maxForHeads = heads * headHealth();
        setHealth(Math.clamp(input.getFloatOr("Health", maxForHeads), 0.0F, maxForHeads));
        wounds.clear();
        int maxTicks = CONFIG.hydraRegrowTicks.get();
        var savedWounds = input.getIntArray("HydraWounds");
        if (savedWounds.isPresent()) {
            for (int ticks : savedWounds.get()) {
                if (wounds.size() >= MAX_HEADS) break;
                int clamped = Math.clamp(ticks, 0, maxTicks);
                if (clamped > 0) wounds.add(clamped);
            }
        } else {
            int legacyRegrow = Math.clamp(input.getIntOr("HydraRegrowth", 0), 0, maxTicks);
            if (legacyRegrow > 0) wounds.add(legacyRegrow);
        }
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return !effect.is(MobEffects.POISON) && super.canBeAffected(effect);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENDER_DRAGON_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WARDEN_DEATH;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1, true) {
            @Override
            protected boolean canPerformAttack(LivingEntity target) {
                return windup == 0 && super.canPerformAttack(target);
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

    public float clampHeadDamage(DamageSource source, float damage) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || headCount() <= 1 || damage <= 0.0F) {
            return damage;
        }
        float minHealth = (headCount() - 1) * headHealth();
        if (getHealth() - damage <= minHealth) {
            float capped = Math.max(0.0F, getHealth() - minHealth);
            if (level() instanceof ServerLevel level) {
                severHead(level, source.is(DamageTypeTags.IS_FIRE) || isOnFire());
            }
            return capped;
        }
        return damage;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        boolean hit = super.hurtServer(level, source, damage);
        if (hit && isAlive() && !wounds.isEmpty() && (source.is(DamageTypeTags.IS_FIRE) || isOnFire())) {
            cauterize(level);
        }
        return hit;
    }

    @Override
    public void tick() {
        boolean burning = isOnFire();
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (tickCount % 10 == 0) {
            for (var player : List.copyOf(bar.getPlayers())) {
                if (player.isRemoved() || player.level() != level || !isAlive() || isNoAi() || distanceToSqr(player) > 2304) {
                    bar.removePlayer(player);
                }
            }
            if (isAlive() && !isNoAi()) {
                for (var player : level.players()) {
                    if (distanceToSqr(player) <= 2304) bar.addPlayer(player);
                }
            }
        }
        if (!isAlive()) {
            if (windup > 0) resetCast();
            bar.setProgress(0.0F);
            return;
        }
        boolean onFire = burning || isOnFire();
        if (!wounds.isEmpty()) {
            if (onFire) {
                cauterize(level);
            } else {
                int regrownCount = 0;
                for (int i = wounds.size() - 1; i >= 0; i--) {
                    int remaining = wounds.get(i) - 1;
                    if (remaining <= 0) {
                        wounds.remove(i);
                        regrownCount++;
                    } else {
                        wounds.set(i, remaining);
                    }
                }
                for (int i = 0; i < regrownCount; i++) regrowHeads(level);
                if (!wounds.isEmpty() && tickCount % 5 == 0) {
                    level.sendParticles(ParticleTypes.ANGRY_VILLAGER, getX(), getEyeY(), getZ(), 3, 0.8, 0.4, 0.8, 0.01);
                }
            }
        }
        while (headCount() > 1 && getHealth() <= (headCount() - 1) * headHealth()) {
            severHead(level, onFire);
        }
        BossHealth.update(bar, this, Integer.toString(peakHeads));
        if (isNoAi() || hasEffect(OlympusMobEffects.PETRIFIED) || hasEffect(OlympusMobEffects.LIGHTNING_STUN)
                || !(getTarget() instanceof Player target) || !eligible(target)) {
            if (windup > 0) resetCast();
            return;
        }
        if (windup == 0) {
            if (--cooldown > 0 || !hasLineOfSight(target)) return;
            boolean sweep = sweepNext && distanceTo(target) <= SWEEP_RADIUS + 1;
            sweepNext = !sweep;
            entityData.set(CAST, sweep ? SWEEP : VENOM);
            windup = sweep ? 18 : 26;
            playSound(sweep ? SoundEvents.WARDEN_ROAR : SoundEvents.ENDER_DRAGON_SHOOT, 1.6F, 0.85F);
            if (!sweep) {
                pools.add(target.position());
                for (int i = 1; i < headCount(); i++) {
                    double angle = 2 * Math.PI * (i - 1) / (headCount() - 1) + getYRot() * Math.PI / 180;
                    pools.add(target.position().add(3.6 * Math.cos(angle), 0, 3.6 * Math.sin(angle)));
                }
            }
        }
        getNavigation().stop();
        setDeltaMovement(0, getDeltaMovement().y, 0);
        getLookControl().setLookAt(target, 45, 45);
        boolean sweep = entityData.get(CAST) == SWEEP;
        if (windup % 3 == 0) {
            if (sweep) ring(level, position(), SWEEP_RADIUS, TAIL);
            else for (Vec3 pool : pools) ring(level, pool, POOL_RADIUS, POISON);
        }
        if (--windup > 0) return;
        playSound(sweep ? SoundEvents.PLAYER_ATTACK_SWEEP : SoundEvents.GENERIC_SPLASH, 2, 0.7F);
        for (var pool : pools) level.sendParticles(POISON, pool.x, pool.y + 0.6, pool.z, 42, 1, 0.6, 1, 0.1);
        for (var player : level.players()) {
            if (!eligible(player)) continue;
            if (sweep ? distanceTo(player) > SWEEP_RADIUS : pools.stream().noneMatch(p -> p.distanceTo(player.position()) <= POOL_RADIUS)) continue;
            if (!hasLineOfSight(player)) continue;
            int damage = sweep ? CONFIG.hydraDamage.get() : CONFIG.hydraVenomDamage.get();
            var source = damageSources().mobAttack(this);
            if (!player.hurtServer(level, source, damage)) continue;
            if (sweep) player.knockback(1.9, getX() - player.getX(), getZ() - player.getZ(), source, damage);
            else player.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 1), this);
        }
        resetCast();
    }

    private void resetCast() {
        entityData.set(CAST, IDLE);
        pools.clear();
        windup = 0;
        cooldown = CONFIG.hydraAttackInterval.get();
    }

    private boolean eligible(Player player) {
        return player.isAlive() && !player.isCreative() && !player.isSpectator() && canAttack(player)
                && distanceTo(player) <= CONFIG.hydraRange.get();
    }

    private void severHead(ServerLevel level, boolean cauterized) {
        if (headCount() <= 1) return;
        entityData.set(HEADS, headCount() - 1);
        level.sendParticles(ParticleTypes.CRIT, getX(), getEyeY(), getZ(), 35, 1.0, 0.4, 1.0, 0.2);
        if (cauterized) {
            cauterize(level);
        } else {
            if (wounds.size() < MAX_HEADS) wounds.add(CONFIG.hydraRegrowTicks.get());
            announce(level, "wound", SoundEvents.WARDEN_HURT);
        }
    }

    private void regrowHeads(ServerLevel level) {
        int current = headCount();
        int next = Math.min(MAX_HEADS, current + 2);
        int added = next - current;
        if (added > 0) {
            entityData.set(HEADS, next);
            if (next > peakHeads) {
                peakHeads = next;
                syncMaxHealth();
            }
            setHealth(Math.min(next * headHealth(), getHealth() + added * headHealth()));
        } else {
            heal(CONFIG.hydraRegrowHeal.get());
        }
        announce(level, "regrown", SoundEvents.ENDER_DRAGON_GROWL);
        level.sendParticles(POISON, getX(), getEyeY(), getZ(), 50, 1.1, 0.5, 0.9, 0.06);
    }

    private void cauterize(ServerLevel level) {
        wounds.clear();
        announce(level, "seared", SoundEvents.FIRE_EXTINGUISH);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getEyeY(), getZ(), 30, 0.8, 0.35, 0.8, 0.05);
    }

    private void announce(ServerLevel level, String message, SoundEvent sound) {
        playSound(sound, 1.7F, 0.9F);
        for (var player : level.players()) {
            if (eligible(player)) player.sendOverlayMessage(Component.translatable("olympus.hydra." + message));
        }
    }

    private static void ring(ServerLevel level, Vec3 center, double radius, DustParticleOptions particle) {
        int count = (int) (radius * 8);
        for (int i = 0; i < count; i++) {
            double angle = i * 2 * Math.PI / count;
            level.sendParticles(particle, center.x + radius * Math.cos(angle), center.y + 0.2,
                    center.z + radius * Math.sin(angle), 1, 0, 0, 0, 0);
        }
    }
}
