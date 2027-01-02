package dev.xylonity.olympus.common.ascent;

import dev.xylonity.olympus.common.event.AbilityTargets;

import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.common.item.ability.BidentMinionAbility;
import dev.xylonity.olympus.config.OlympusConfig;
import dev.xylonity.olympus.network.payload.LightningBoltPayload;
import dev.xylonity.olympus.registry.OlympusAttachments;
import dev.xylonity.olympus.registry.OlympusItems;
import dev.xylonity.olympus.registry.OlympusDamageTypes;
import dev.xylonity.olympus.registry.OlympusSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.List;

@EventBusSubscriber(modid = Olympus.MOD_ID)
public final class Powers {
    private static final int EAGLE_EYE_TICKS = 200;
    private static final OlympusConfig CONFIG = OlympusConfig.INSTANCE;
    private static final AttributeModifier RAGE = new AttributeModifier(Olympus.of("rage"), 0.6, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

    private static List<LivingEntity> enemies(ServerPlayer player, int radius, boolean storm) {
        return player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius), target -> {
            if (!target.isAlive() || target.distanceToSqr(player) > radius * radius) return false;
            if (target instanceof ServerPlayer) return !storm && AbilityTargets.allowed(player, target, false);
            return target instanceof Mob mob && mob instanceof Enemy && !BidentMinionAbility.isMinion(mob)
                    && (storm ? AbilityTargets.allowed(player, mob, CONFIG.stormFriendlyFire) : !mob.isAlliedTo(player));
        });
    }

    public static void bolt(ServerPlayer player, Vec3 end) {
        bolt(player.level(), end);
    }

    static void bolt(ServerLevel level, Vec3 end) {
        PacketDistributor.sendToPlayersNear(level, null, end.x, end.y, end.z, 80,
                new LightningBoltPayload(end.add(0, 40, 0), end, true));
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                end.x, end.y + 0.15, end.z, 22, 0.35, 0.24, 0.35, 0.18);
    }

    // Render strikes independently of mob spawns. Only targeted bolts deal damage,
    // so the storm cannot start fires, transform villagers or harm other players.
    static void stormPulse(ServerPlayer player, long elapsed) {
        int radius = CONFIG.zeusStormRadius.get();
        var level = player.level();
        var random = level.getRandom();
        double angle = Math.toRadians(player.getYRot()) + elapsed * 0.08;
        for (int i = 0; i < 3; i++) {
            double theta = angle + i * Math.PI * 2 / 3 + (random.nextDouble() - 0.5) * 0.45;
            double distance = radius * Math.sqrt(0.08 + 0.92 * random.nextDouble());
            Vec3 point = player.position().add(-Math.sin(theta) * distance, 0, Math.cos(theta) * distance);
            var ground = level.clip(new ClipContext(point.add(0, 2, 0), point.add(0, -6, 0),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, player));
            Vec3 impact = ground.getType() == HitResult.Type.MISS ? point : ground.getLocation();
            bolt(player, impact);
            if (i == 0) level.playSound(null, impact.x, impact.y, impact.z,
                    OlympusSounds.ZEUS_BRACERS_LIGHTNING_STRIKE.get(), SoundSource.PLAYERS, 0.85F, 0.85F + random.nextFloat() * 0.3F);
        }
        if (elapsed % 20 != 0) return;
        var lightning = level.damageSources().source(OlympusDamageTypes.LIGHTNING, player);
        for (var mob : enemies(player, radius, true)) {
            if (!player.hasLineOfSight(mob)) continue;
            bolt(player, mob.getEyePosition());
            mob.hurtServer(level, lightning, CONFIG.ultimateDamage.get());
        }
    }

    @SubscribeEvent
    public static void relic(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isSpectator()) return;
        var stack = event.getItemStack();
        if (!stack.is(OlympusItems.EAGLE_EYE_OF_ZEUS.get())) return;
        if (!Relics.allowed(player, stack) || player.getCooldowns().isOnCooldown(stack)) return;
        ZeusTrial.scan(player);
        int marked = 0;
        for (var target : enemies(player, CONFIG.eagleEyeRadius.get(), false)) {
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, EAGLE_EYE_TICKS));
            if (!target.hasEffect(MobEffects.GLOWING)) continue;
            marked++;
            target.setData(OlympusAttachments.EAGLE_EYE_UNTIL, player.level().getGameTime() + EAGLE_EYE_TICKS);
        }
        player.sendOverlayMessage(Component.translatable("ascent.marked", marked));
        player.getCooldowns().addCooldown(stack, CONFIG.relicCooldown.get() * 20);
    }

    public static int cast(ServerPlayer player, God god, boolean ultimate) {
        var data = Pantheon.of(player);
        var seat = data.seat(god);
        if (Pantheon.step(seat) < (ultimate ? God.ASCENT : 3)) {
            player.sendSystemMessage(Component.translatable("ascent.unearned"), true);
            return 0;
        }
        String key = ultimate ? "ultimate" : "gift";
        long now = player.level().getGameTime();
        long left = seat.getLongOr(key, 0) - now;
        if (left > 0) {
            player.sendSystemMessage(Component.translatable("ascent.cooldown", (left + 19) / 20), true);
            return 0;
        }
        if (!ultimate) {
            var effect = switch (god) {
                case ZEUS -> MobEffects.SLOW_FALLING;
                case POSEIDON -> MobEffects.NIGHT_VISION;
                case HADES -> MobEffects.ABSORPTION;
                case ARES -> MobEffects.RESISTANCE;
            };
            player.addEffect(new MobEffectInstance(effect, god == God.POSEIDON ? 800 : 240));
        } else {
            long until = now + CONFIG.ultimateDuration.get() * 20L;
            switch (god) {
                case ZEUS -> {
                    seat.putLong("stormStart", now);
                    seat.putLong("storm", now + CONFIG.zeusStormSeconds.get() * 20L);
                    stormPulse(player, 0);
                }
                case ARES -> {
                    seat.putLong("rage", until);
                    seat.putLong("limit", until + CONFIG.ultimateDuration.get() * 20L);
                }
                case POSEIDON -> data.waves.add(new Tsunami(player));
                case HADES -> {
                    int count = CONFIG.hadesArmyCount.get();
                    int durationTicks = CONFIG.hadesArmySeconds.get() * 20;
                    long expiresAt = now + durationTicks;
                    double[] radii = {2.2, 1.4, 0.7};
                    var army = new CompoundTag();
                    int spawned = 0;
                    for (int i = 0; i < count; i++) {
                        var minion = EntityTypes.ZOMBIE.create(player.level(), EntitySpawnReason.MOB_SUMMONED);
                        if (minion == null) continue;
                        minion.setBaby(true);
                        double angle = i * (Math.PI * 2.0 / count);
                        boolean placed = false;
                        for (double radius : radii) {
                            double x = player.getX() + Math.cos(angle) * radius;
                            double z = player.getZ() + Math.sin(angle) * radius;
                            minion.setPos(x, player.getY(), z);
                            if (player.level().noCollision(minion)) {
                                placed = true;
                                break;
                            }
                        }
                        if (!placed) {
                            minion.setPos(player.getX(), player.getY(), player.getZ());
                        }
                        minion.setCanPickUpLoot(false);
                        minion.setCustomName(Component.translatable("ascent.guard"));
                        minion.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, durationTicks + 40, 0, true, false));
                        BidentMinionAbility.bindTemporary(minion, player, expiresAt);
                        if (player.level().addFreshEntity(minion)) {
                            army.putBoolean(minion.getStringUUID(), true);
                            spawned++;
                        }
                    }
                    if (spawned > 0) {
                        seat.put("army", army);
                    }
                    if (spawned == 0) {
                        player.sendSystemMessage(Component.translatable("ascent.space"));
                        return 0;
                    }
                }
            }
        }
        seat.putLong(key, now + 20L * (ultimate ? CONFIG.ultimateCooldown.get() : CONFIG.blessingCooldown.get()));
        data.setDirty();
        player.sendSystemMessage(god.reward(ultimate ? 4 : 0), true);
        return 1;
    }

    static void extendRage(ServerPlayer player, CompoundTag seat) {
        long end = seat.getLongOr("rage", 0);
        if (end > player.level().getGameTime()) {
            seat.putLong("rage", Math.min(end + 40, seat.getLongOr("limit", end)));
            Pantheon.of(player).setDirty();
        }
    }

    @SubscribeEvent
    public static void drain(LivingDamageEvent.Post event) {
        if (event.getSource().getDirectEntity() instanceof ServerPlayer player && event.getEntity() instanceof Enemy
                && !BidentMinionAbility.isMinion(event.getEntity())
                && player.getAttribute(Attributes.ATTACK_SPEED).hasModifier(RAGE.id()) && event.getHealthDamage() > 0) {
            player.heal(event.getHealthDamage() * 0.25F);
        }
    }

    static void clearRage(ServerPlayer player) {
        if (player.getAttribute(Attributes.ATTACK_SPEED).hasModifier(RAGE.id())) {
            player.getAttribute(Attributes.ATTACK_SPEED).removeModifier(RAGE.id());
            player.getAttribute(Attributes.ATTACK_DAMAGE).removeModifier(RAGE.id());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void blockKronosShield(LivingShieldBlockEvent event) {
        if (event.getDamageSource().getEntity() instanceof Kronos) {
            event.setBlocked(false);
        }
    }

    @SubscribeEvent
    public static void tickWaves(ServerTickEvent.Post event) {
        var data = Pantheon.get(event.getServer());
        data.waves.removeIf(wave -> !wave.tick());
    }

    static void tick(ServerPlayer player, God god, CompoundTag seat) {
        long now = player.level().getGameTime();
        if (god == God.ARES) {
            boolean active = seat.getLongOr("rage", 0) > now;
            for (var type : List.of(Attributes.ATTACK_SPEED, Attributes.ATTACK_DAMAGE)) {
                var attribute = player.getAttribute(type);
                if (active && !attribute.hasModifier(RAGE.id())) attribute.addTransientModifier(RAGE);
                if (!active && attribute.hasModifier(RAGE.id())) attribute.removeModifier(RAGE.id());
            }
        }
        if (god == God.ZEUS && seat.getLongOr("storm", 0) > now) {
            long elapsed = now - seat.getLongOr("stormStart", now);
            if (elapsed > 0 && elapsed % 10 == 0) stormPulse(player, elapsed);
        }
        if (Pantheon.ascended(seat) && !seat.getBooleanOr("hidden", false) && player.tickCount % 10 == 0) {
            var particle = switch (god) {
                case ZEUS -> ParticleTypes.ELECTRIC_SPARK;
                case POSEIDON -> ParticleTypes.FALLING_WATER;
                case HADES -> ParticleTypes.SOUL;
                case ARES -> ParticleTypes.FLAME;
            };
            player.level().sendParticles(particle, player.getX(), player.getY() + 1, player.getZ(), 2, 0.42, 0.6, 0.42, 0.015);
        }
    }
}
