package dev.xylonity.olympus.common.ascent;

import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.common.event.BossHealth;
import dev.xylonity.olympus.common.event.BossScaling;
import dev.xylonity.olympus.common.tartaros.PortalTravel;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import dev.xylonity.olympus.common.effect.InvisibilityOfHadesEffect;
import dev.xylonity.olympus.config.OlympusConfig;
import dev.xylonity.olympus.registry.OlympusEntities;
import dev.xylonity.olympus.registry.OlympusMobEffects;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import dev.xylonity.olympus.registry.OlympusSounds;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class Kronos extends Monster implements GeoEntity, BossScaling.ParticipantBoss {
    private static final DustParticleOptions GOLD = new DustParticleOptions(0xFFCA45, 1.6F);
    private static final DustParticleOptions FROST = new DustParticleOptions(0x76EFFF, 1.5F);
    private static final int CLOCK_INNER = 4;
    private static final int CLOCK_OUTER = 20;
    private static final int RANGE = 40;
    private static final int SWEEP_RADIUS = 9;
    private static final int FRACTURE_RADIUS = 4;
    private static final double BOLT_RADIUS = 2.75;
    private static final double RAY_HALF_WIDTH = 2;
    private static final double WAVE_SPEED = 1.5;
    private static final int WAVE_TICKS = 16;
    private static final int BOLT_INTERVAL = 15;
    private static final int BOLT_COUNT = 3;
    private static final long DAY = 24_000L;
    private static final long RESUMMON_DELAY = 7 * DAY;

    public static long remainingDays(ServerLevel level) {
        long now = level.getOverworldClockTime();
        var data = Pantheon.get(level.getServer());
        var finale = data.finale();
        long ready = finale.getLongOr("nextSummon", now);
        if (ready - now > RESUMMON_DELAY) {
            ready = now + RESUMMON_DELAY;
            finale.putLong("nextSummon", ready);
            data.setDirty();
        }
        return Math.ceilDiv(Math.max(0, ready - now), DAY);
    }

    private enum Attack {
        IDLE("idle", 0), FRACTURE("fracture", 36), SWEEP("sweep", 18), WAVE("wave", 22), RAY("ray", 24),
        STASIS("stasis", 30), STORM("storm", 18), PRISON("prison", 0);

        final RawAnimation animation;
        final int windup;
        final String warning;

        Attack(String name, int windup) {
            this.windup = windup;
            animation = RawAnimation.begin().thenLoop(name);
            warning = "ascent.kronos." + name;
        }
    }

    private static final Attack[] ATTACKS = Attack.values();
    private static final EntityDataAccessor<Integer> CAST = SynchedEntityData.defineId(Kronos.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DIVINE = SynchedEntityData.defineId(Kronos.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bar = new ServerBossEvent(UUID.randomUUID(), getName(),
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
    private final List<Vec3> marks = new ArrayList<>();
    private final List<Vec3> rays = new ArrayList<>();
    private final Set<UUID> waveHit = new HashSet<>();
    private Vec3 origin = Vec3.ZERO;
    private BlockPos clockCenter;
    private Vec3 facing = Vec3.ZERO;
    private int cooldown = 30;
    private int elapsed;
    private int turn;
    private boolean rehearsal;
    private boolean enraged;
    private boolean prisonReady;
    private SoulPrison prison;
    private int auraTicks;

    public Kronos(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        getAttribute(Attributes.SCALE).setBaseValue(2.2);
        refreshDimensions();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(OlympusConfig.INSTANCE.kronosHealth.get());
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(OlympusConfig.INSTANCE.kronosDamage.get());
        setHealth(getMaxHealth());
        xpReward = 500;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MOVEMENT_SPEED, 0.26)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, RANGE);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CAST, 0);
        builder.define(DIVINE, false);
    }

    public boolean isDivine() {
        return entityData.get(DIVINE);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (clockCenter != null) output.putLong("ClockCenter", clockCenter.asLong());
        output.putBoolean("Rehearsal", rehearsal);
        output.putBoolean("Divine", isDivine());
        output.putBoolean("Enraged", enraged);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        clockCenter = input.getLong("ClockCenter").map(BlockPos::of).orElse(null);
        rehearsal = input.getBooleanOr("Rehearsal", false);
        entityData.set(DIVINE, input.getBooleanOr("Divine", false));
        enraged = isDivine() || input.getBooleanOr("Enraged", false);
        prisonReady = enraged;
        if (enraged) bar.setColor(isDivine() ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.RED);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("body", 1, state -> {
            Attack attack = ATTACKS[entityData.get(CAST)];
            return state.setAndContinue(attack == Attack.IDLE && state.isMoving() ? WALK : attack.animation);
        }));
    }

    public static int summon(ServerPlayer player, boolean confirm) {
        if (confirm) return 0; // A confirmation must reference its invitation.
        return KronosInvitation.open(player, player.level().getServer().getPlayerList()::getPlayers);
    }

    static boolean canCall(ServerPlayer player) {
        var data = Pantheon.of(player);
        var caller = data.god(player.getUUID());
        if (caller == null || !player.isAlive() || player.isSpectator()) return false;
        if (!Pantheon.ascended(data.seat(caller))) {
            player.sendSystemMessage(Component.translatable("ascent.unearned"));
            return false;
        }
        if (busy(data)) {
            player.sendSystemMessage(Component.translatable("ascent.started", data.finale().getStringOr("place", "")));
            return false;
        }
        long days = remainingDays(player.level());
        if (days > 0) player.sendSystemMessage(Component.translatable("ascent.kronos.wait", days));
        return days == 0;
    }

    private static boolean busy(Pantheon data) {
        return data.finale().contains("active") || data.afterHours().contains("encounterId") || data.afterHours().contains("victory");
    }

    static int summonDirect(CommandSourceStack source, ServerPlayer player) {
        var data = Pantheon.of(player);
        if (busy(data) || data.invitation != null) {
            source.sendFailure(Component.translatable("ascent.started", data.finale().getStringOr("place", "")));
            return 0;
        }
        var notice = Component.translatable("ascent.invite.test");
        source.sendSuccess(() -> notice, true);
        player.level().getServer().getPlayerList().broadcastSystemMessage(notice, false);
        var site = player.position().add(Vec3.directionFromRotation(0, player.getYRot()).scale(6));
        if (spawn(player, site, List.of(player), true, source::sendFailure) == 0) return 0;
        source.sendSuccess(() -> Component.translatable("ascent.kronos.summoned", data.finale().getStringOr("place", "")), true);
        return 1;
    }

    static Kronos prepare(ServerPlayer player, Vec3 pos, java.util.function.Consumer<Component> failure) {
        var level = player.level();
        var boss = OlympusEntities.KRONOS.get().create(level, EntitySpawnReason.MOB_SUMMONED);
        if (boss == null) return null;
        boss.setPos(pos);
        var floor = boss.blockPosition().below();
        if (level.getDifficulty() == Difficulty.PEACEFUL || level.dimension().identifier().equals(Olympus.of("tartaros"))
                || !level.getWorldBorder().isWithinBounds(boss.getBoundingBox()) || !level.noCollision(boss)
                || level.containsAnyLiquid(boss.getBoundingBox()) || !level.getBlockState(floor).entityCanStandOn(level, floor, boss)) {
            failure.accept(Component.translatable("ascent.space"));
            return null;
        }
        return boss;
    }

    static int spawn(ServerPlayer player, Vec3 site, List<ServerPlayer> participants, boolean rehearsal,
                     java.util.function.Consumer<Component> failure) {
        var data = Pantheon.of(player);
        if (busy(data) || (!rehearsal && !canCall(player))) return 0;
        var level = player.level();
        var boss = prepare(player, site, failure);
        if (boss == null) return 0;
        boss.rehearsal = rehearsal;
        if (rehearsal) boss.setCustomName(Component.translatable("ascent.invite.test"));
        boss.setTarget(player);
        if (!level.addFreshEntity(boss)) return 0;
        for (var participant : participants) BossScaling.contribute(boss, participant);
        data.finale().putString("active", boss.getStringUUID());
        data.finale().putString("place", level.dimension().identifier() + " " + boss.blockPosition().toShortString());
        data.afterHours().putString("encounterId", boss.getStringUUID());
        if (!rehearsal) PortalTravel.started(level);
        data.setDirty();
        return 1;
    }

    private boolean finishEncounter(Pantheon data) {
        // Legacy encounters have only finale.active. New saves must agree on both IDs.
        if (!getStringUUID().equals(data.finale().getStringOr("active", ""))
                || !getStringUUID().equals(data.afterHours().getStringOr("encounterId", getStringUUID()))) return false;
        data.finale().remove("active");
        data.afterHours().remove("encounterId");
        data.setDirty();
        return true;
    }

    @Override
    public void remove(RemovalReason reason) {
        bar.removeAllPlayers();
        if (reason == RemovalReason.DISCARDED && level() instanceof ServerLevel level
                && finishEncounter(Pantheon.get(level.getServer())) && !rehearsal) PortalTravel.aborted(level);
        super.remove(reason);
    }

    @Override
    protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
        if (!rehearsal) super.dropAllDeathLoot(level, source);
    }

    @Override
    public boolean canUsePortal(boolean ignorePassenger) {
        return false;
    }

    DamageSource abilityDamage(ResourceKey<DamageType> type) {
        return new DamageSource(level().registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(type), null, this);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    @Override
    public void tick() {
        super.tick();
        if (!isAlive() || isNoAi()) {
            if (level() instanceof ServerLevel) bar.removeAllPlayers();
            return;
        }
        if (!(level() instanceof ServerLevel level)) {
            if (isDivine()) burningArmor();
            return;
        }
        BossHealth.update(bar, this, "kronos");
        if (tickCount % 10 == 0) {
            for (var player : level.players()) {
                if (distanceToSqr(player) < 2500) bar.addPlayer(player);
                else bar.removePlayer(player);
            }
        }
        if (hasEffect(OlympusMobEffects.PETRIFIED) || hasEffect(OlympusMobEffects.LIGHTNING_STUN)) {
            getNavigation().stop();
            if (prison != null) {
                prison.cancel(this, level);
                prison = null;
                finishAttack();
            } else if (ATTACKS[entityData.get(CAST)] != Attack.IDLE) {
                finishAttack();
            }
            return;
        }
        if (!isDivine() && getHealth() <= getMaxHealth() * 0.15F) {
            entityData.set(DIVINE, true);
            if (!enraged) prisonReady = true;
            enraged = true;
            bar.setColor(BossEvent.BossBarColor.YELLOW);
            playSound(SoundEvents.BEACON_ACTIVATE, 2, 0.6F);
            level.sendParticles(ParticleTypes.FLAME, getX(), getY() + 2.5, getZ(), 160, 1, 1.8, 1, 0.15);
            warn(level, "ascent.kronos.divine");
            cooldown = Math.min(cooldown, OlympusConfig.INSTANCE.kronosEnragedRecoveryTicks.get());
        }
        // A captive cannot dodge a pulse. Restart the full warning after the rescue.
        if (prison != null) {
            if (!prison.tick(this, level)) {
                prison = null;
                finishAttack();
            }
            return;
        }
        if (isDivine()) tickAura(level);
        Attack attack = ATTACKS[entityData.get(CAST)];
        if (attack != Attack.IDLE) {
            cast(level, attack);
            return;
        }
        if (!enraged && getHealth() <= getMaxHealth() / 2) {
            enraged = true;
            prisonReady = true;
            bar.setColor(BossEvent.BossBarColor.RED);
            playSound(SoundEvents.WARDEN_ROAR, 2, 0.75F);
            level.sendParticles(ParticleTypes.FLAME, getX(), getY() + 2, getZ(), 100, 1, 2, 1, 0.12);
            warn(level, "ascent.kronos.rage");
            cooldown = Math.min(cooldown, OlympusConfig.INSTANCE.kronosEnragedRecoveryTicks.get());
        }
        var target = level.players().stream().filter(this::eligible).filter(this::hasLineOfSight)
                .min(Comparator.comparingDouble(p -> distanceToSqr(p))).orElse(null);
        setTarget(target);
        if (target == null || getTarget() != target) {
            getNavigation().stop();
            return;
        }
        getLookControl().setLookAt(target, 30, 30);
        if (--cooldown > 0) {
            if (distanceToSqr(target) <= 9) getNavigation().stop();
            else if (tickCount % 8 == 0) getNavigation().moveTo(target, enraged ? 1.3 : 1);
            return;
        }

        getNavigation().stop();
        if (prisonReady) {
            prisonReady = false;
            if (target.onGround() && !target.isPassenger() && level.players().stream().anyMatch(ally ->
                    ally != target && eligible(ally) && ally.distanceToSqr(target) <= 16 * 16 && ally.hasLineOfSight(target))) {
                prison = new SoulPrison(target);
                auraTicks = 0;
                entityData.set(CAST, Attack.PRISON.ordinal());
                return;
            }
        }
        origin = position();
        facing = target.position().subtract(origin).multiply(1, 0, 1).normalize();
        if (facing.lengthSqr() < 0.5) facing = Vec3.directionFromRotation(0, getYRot());
        attack = switch (turn) {
            case 0 -> Attack.FRACTURE;
            case 1 -> distanceToSqr(target) <= SWEEP_RADIUS * SWEEP_RADIUS ? Attack.SWEEP : Attack.RAY;
            case 2 -> Attack.WAVE;
            case 3 -> Attack.RAY;
            case 4 -> Attack.STASIS;
            default -> Attack.STORM;
        };
        if (attack == Attack.STASIS) clockCenter = BlockPos.containing(origin);
        if (attack == Attack.STORM) prisonReady = true;
        turn = (turn + 1) % (enraged ? 6 : 5);
        if (attack == Attack.FRACTURE || attack == Attack.STORM) {
            markPlayers(level);
        } else if (attack == Attack.RAY) {
            rays.add(facing);
            if (enraged) {
                rays.add(facing.yRot(0.52F));
                rays.add(facing.yRot(-0.52F));
            }
        }
        elapsed = 0;
        entityData.set(CAST, attack.ordinal());
        warn(level, attack == Attack.FRACTURE ? "ascent.dodge" : attack.warning);
        playSound(attack == Attack.RAY ? OlympusSounds.WARNING_RAY.get() : OlympusSounds.WARNING_ATTACK.get(), 2, 0.65F);
    }

    private void markPlayers(ServerLevel level) {
        marks.clear();
        for (var player : level.players()) {
            if (eligible(player) && hasLineOfSight(player)) marks.add(player.position());
        }
    }

    private void burningArmor() {
        Vec3 front = Vec3.directionFromRotation(0, yBodyRot);
        Vec3 shoulder = front.yRot((float) Math.PI / 2).scale(1.38);
        for (int side = -1; side <= 1; side += 2) {
            Vec3 pos = position().add(shoulder.scale(side)).add(0, 4.12, 0);
            level().addParticle(ParticleTypes.FLAME, pos.x + random.nextGaussian() * 0.24, pos.y,
                    pos.z + random.nextGaussian() * 0.24, 0, 0.045 + random.nextDouble() * 0.05, 0);
        }
        Vec3 chest = position().add(front.scale(0.9)).add(0, 2.6 + random.nextDouble(), 0);
        level().addParticle(ParticleTypes.SMALL_FLAME, chest.x, chest.y, chest.z, 0, 0.06, 0);
    }

    private void tickAura(ServerLevel level) {
        var config = OlympusConfig.INSTANCE;
        int radius = config.kronosAuraRadius.get();
        int interval = config.kronosAuraIntervalTicks.get();
        int warningTick = Math.min(20, Math.max(1, interval - 1));
        int remaining = interval - ++auraTicks;
        if (remaining > 0) {
            if (remaining == warningTick) playSound(OlympusSounds.WARNING_FIRE.get(), 2, 0.65F);
            if (remaining % (remaining <= 20 ? 5 : 10) == 0) ring(level, position(), radius, ParticleTypes.SMALL_FLAME);
            return;
        }
        auraTicks = 0;
        playSound(SoundEvents.BLAZE_SHOOT, 2, 0.7F);
        ring(level, position(), radius, ParticleTypes.FLAME);
        for (var player : level.players()) {
            if (!eligible(player) || !hasLineOfSight(player)) continue;
            Vec3 offset = player.position().subtract(position());
            if (Math.abs(offset.y) < 3 && offset.horizontalDistance() <= radius) {
                player.hurtServer(level, abilityDamage(DamageTypes.MOB_ATTACK), config.kronosAuraDamage.get());
                level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1, player.getZ(), 24, 0.4, 0.7, 0.4, 0.06);
            }
        }
    }

    boolean eligible(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.isCreative()
                && !InvisibilityOfHadesEffect.preventsTargeting(player)
                && distanceToSqr(player) <= RANGE * RANGE;
    }

    private void warn(ServerLevel level, String key) {
        for (var player : level.players()) {
            if (eligible(player)) player.sendSystemMessage(Component.translatable(key), true);
        }
    }

    private void cast(ServerLevel level, Attack attack) {
        // Keep both the telegraph and the hit area fixed while the target moves.
        float yaw = (float) Math.toDegrees(Math.atan2(-facing.x, facing.z));
        setYRot(yaw);
        setYHeadRot(yaw);
        setYBodyRot(yaw);
        int time = ++elapsed - attack.windup;
        if (time < 0 || (attack == Attack.STORM && time % BOLT_INTERVAL != 0)) {
            if (elapsed == 1 || time % 5 == 0) telegraph(level, attack);
            return;
        }
        if (attack == Attack.STORM) {
            playSound(SoundEvents.TRIDENT_THUNDER.value(), 1.5F, 1.1F);
            for (var mark : marks) Powers.bolt(level, mark);
        } else if (attack == Attack.STASIS) {
            playSound(SoundEvents.AMETHYST_BLOCK_BREAK, 2, 0.55F);
            ring(level, origin, CLOCK_INNER, ParticleTypes.END_ROD);
        } else if (time == 0) {
            playSound(attack == Attack.SWEEP ? SoundEvents.PLAYER_ATTACK_SWEEP : SoundEvents.WARDEN_SONIC_BOOM, 2, 0.8F);
            for (var mark : marks) {
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, mark.x, mark.y + 1, mark.z, 65, 1.2, 1, 1.2, 0.1);
            }
            for (var ray : rays) {
                for (int i = 1; i <= RANGE; i++) point(level, ParticleTypes.SONIC_BOOM, origin.add(ray.scale(i)).add(0, 1, 0));
            }
            if (attack == Attack.SWEEP) arc(level, ParticleTypes.SWEEP_ATTACK, SWEEP_RADIUS, 1.3);
        }
        if (attack == Attack.WAVE) {
            ring(level, origin, (time + 1) * WAVE_SPEED, ParticleTypes.FLAME);
        }
        float stolen = 0;
        for (var player : level.players()) {
            if (!eligible(player) || !hasLineOfSight(player)) continue;
            Vec3 delta = player.position().subtract(origin);
            double distance = delta.horizontalDistance();
            boolean hit = switch (attack) {
                case STASIS -> Math.abs(delta.y) < 3 && distance > CLOCK_INNER && distance <= CLOCK_OUTER;
                case STORM -> marks.stream().anyMatch(mark -> player.distanceToSqr(mark) < BOLT_RADIUS * BOLT_RADIUS);
                case FRACTURE -> marks.stream().anyMatch(mark -> player.distanceToSqr(mark) < FRACTURE_RADIUS * FRACTURE_RADIUS);
                case SWEEP -> Math.abs(delta.y) < 3 && distance <= SWEEP_RADIUS && delta.dot(facing) >= 0;
                case WAVE -> !waveHit.contains(player.getUUID()) && delta.y > -1 && delta.y < 0.65
                        && distance >= Math.max(0, time * WAVE_SPEED - 0.6) && distance < (time + 1) * WAVE_SPEED;
                case RAY -> Math.abs(delta.y) < 2.5 && rays.stream().anyMatch(ray ->
                        delta.dot(ray) > 0 && Math.abs(delta.x * ray.z - delta.z * ray.x) <= RAY_HALF_WIDTH);
                default -> false;
            };
            if (!hit) continue;
            if (attack == Attack.STASIS) {
                int duration = OlympusConfig.INSTANCE.kronosStasisTicks.get();
                player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, duration, 3));
                player.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, duration, 1));
                level.sendParticles(ParticleTypes.SNOWFLAKE, player.getX(), player.getY() + 1, player.getZ(), 32, 0.4, 0.8, 0.4, 0.03);
                continue;
            }
            float damage = OlympusConfig.INSTANCE.kronosDamage.get() * switch (attack) {
                case STORM -> OlympusConfig.INSTANCE.kronosStormDamageMultiplier.get().floatValue();
                case FRACTURE -> 2F;
                case RAY, SWEEP -> 1.5F;
                default -> 1F;
            };
            if (enraged) damage *= OlympusConfig.INSTANCE.kronosEnragedDamageMultiplier.get().floatValue();
            var source = abilityDamage(attack == Attack.STORM ? DamageTypes.LIGHTNING_BOLT : DamageTypes.MOB_ATTACK);
            float before = player.getHealth();
            if (!player.hurtServer(level, source, damage)) continue;
            if (attack == Attack.WAVE) waveHit.add(player.getUUID());
            if (attack == Attack.SWEEP && player.getHealth() < before) {
                stolen += (before - player.getHealth()) * 0.5F;
                Vec3 soul = player.position().add(0, 1, 0);
                Vec3 path = origin.add(0, 3, 0).subtract(soul);
                for (int i = 0; i < 12; i++) point(level, ParticleTypes.SOUL, soul.add(path.scale(i / 12.0)));
            }
            if (attack == Attack.FRACTURE) player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 2));
            else player.knockback(attack == Attack.SWEEP ? 1.6 : 0.6, -delta.x, -delta.z, source, damage);
        }
        // One healing budget per swing, even when the entire party is hit.
        if (stolen > 0) heal(Math.min(stolen, OlympusConfig.INSTANCE.kronosSoulHealCap.get()));
        if (attack == Attack.STORM && time < (BOLT_COUNT - 1) * BOLT_INTERVAL) {
            markPlayers(level);
            telegraph(level, attack);
            return;
        }
        if (attack == Attack.WAVE && time + 1 < WAVE_TICKS) return;
        finishAttack();
    }

    private void finishAttack() {
        marks.clear();
        rays.clear();
        waveHit.clear();
        entityData.set(CAST, Attack.IDLE.ordinal());
        var config = OlympusConfig.INSTANCE;
        cooldown = enraged ? config.kronosEnragedRecoveryTicks.get() : config.kronosRecoveryTicks.get();
    }

    private void telegraph(ServerLevel level, Attack attack) {
        switch (attack) {
            case STASIS -> clockFace(level);
            case STORM -> marks.forEach(mark -> ring(level, mark, BOLT_RADIUS, ParticleTypes.ELECTRIC_SPARK));
            case FRACTURE -> marks.forEach(mark -> ring(level, mark, FRACTURE_RADIUS, ParticleTypes.SOUL_FIRE_FLAME));
            case SWEEP -> arc(level, ParticleTypes.CRIT, SWEEP_RADIUS, 0.2);
            case WAVE -> ring(level, origin, 4 - 3.0 * elapsed / Attack.WAVE.windup, ParticleTypes.FLAME);
            case RAY -> {
                for (var ray : rays) {
                    Vec3 edge = new Vec3(-ray.z, 0, ray.x).scale(RAY_HALF_WIDTH);
                    for (int i = 1; i <= RANGE; i += 2) {
                        Vec3 center = origin.add(ray.scale(i)).add(0, 0.25, 0);
                        point(level, ParticleTypes.END_ROD, center.add(edge));
                        point(level, ParticleTypes.END_ROD, center.subtract(edge));
                        point(level, FROST, center);
                    }
                }
            }
        }
    }

    private void clockFace(ServerLevel level) {
        playSound(OlympusSounds.WARNING_CLOCK.get(), 2, 0.7F + (float) elapsed / Attack.STASIS.windup);
        ring(level, origin, CLOCK_INNER, GOLD);
        for (int i = 0; i < 12; i++) {
            Vec3 hour = facing.yRot(i * (float) Math.PI / 6);
            for (int r = CLOCK_OUTER - 1; r <= CLOCK_OUTER; r++) {
                point(level, FROST, origin.add(hour.scale(r)).add(0, 0.2, 0));
            }
        }
        Vec3 hand = facing.yRot((float) (2 * Math.PI * elapsed / Attack.STASIS.windup));
        for (int r = CLOCK_INNER + 1; r <= CLOCK_OUTER; r++) {
            point(level, FROST, origin.add(hand.scale(r)).add(0, 0.25, 0));
        }
    }

    private void arc(ServerLevel level, ParticleOptions particle, double radius, double height) {
        for (int i = -12; i <= 12; i++) {
            point(level, particle, origin.add(facing.yRot(i * (float) Math.PI / 24).scale(radius)).add(0, height, 0));
        }
    }

    private static void ring(ServerLevel level, Vec3 center, double radius, ParticleOptions particle) {
        int count = Math.max(24, (int) (radius * 6));
        for (int i = 0; i < count; i++) {
            point(level, particle, center.add(new Vec3(radius, 0.15, 0).yRot((float) (2 * Math.PI * i / count))));
        }
    }

    private static void point(ServerLevel level, ParticleOptions particle, Vec3 pos) {
        level.sendParticles(particle, pos.x, pos.y, pos.z, 1, 0, 0, 0, 0);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!(level() instanceof ServerLevel level) || !isDeadOrDying()) return;
        bar.removeAllPlayers();
        var data = Pantheon.get(level.getServer());
        if (!finishEncounter(data) || rehearsal) return;
        data.finale().putLong("nextSummon", level.getOverworldClockTime() + RESUMMON_DELAY);
        data.finale().remove("won");
        KronosVictory.start(data, level, clockCenter == null ? blockPosition() : clockCenter);
        data.setDirty();
        level.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("ascent.won"), false);
        spawnAtLocation(level, new ItemStack(Items.NETHER_STAR, 4));
    }
}
