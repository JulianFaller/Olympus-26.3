package dev.xylonity.olympus.common.event;

import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.config.OlympusConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.List;
import java.util.UUID;

/** A boss owns its roster, so separate encounters never share contributions or bonuses. */
@EventBusSubscriber(modid = Olympus.MOD_ID)
public final class BossScaling {
    public interface ParticipantBoss {}

    private static final String ROSTER = "olympus:participants";
    private static final Identifier BONUS = Olympus.of("encounter_health");

    private BossScaling() {}

    public static double healthMultiplier(int size) {
        return 1 + Math.max(0, size - 1) * OlympusConfig.INSTANCE.bossHealthPerPlayer.get();
    }

    public static double damageMultiplier(int size) {
        var config = OlympusConfig.INSTANCE;
        return 1 + Math.min(config.bossDamageCap.get(), Math.max(0, size - 1) * config.bossDamagePerPlayer.get());
    }

    private static boolean present(Mob boss, ServerPlayer player) {
        int radius = OlympusConfig.INSTANCE.bossParticipationRadius.get();
        return player.level() == boss.level() && player.isAlive() && !player.isRemoved() && !player.isSpectator()
                && boss.distanceToSqr(player) <= radius * radius;
    }

    public static void contribute(Mob boss, ServerPlayer player) {
        if (!(boss instanceof ParticipantBoss) || !boss.isAlive() || !present(boss, player)) return;
        var data = boss.getPersistentData();
        if (!data.contains(ROSTER)) data.put(ROSTER, new CompoundTag());
        var roster = data.getCompoundOrEmpty(ROSTER);
        var entry = new CompoundTag();
        entry.putLong("last", boss.level().getGameTime());
        roster.put(player.getStringUUID(), entry);
        resize(boss, roster.size());
    }

    @SubscribeEvent
    public static void tick(EntityTickEvent.Pre event) {
        if (event.getEntity() instanceof Mob boss && boss instanceof ParticipantBoss && boss.tickCount % 10 == 0
                && boss.level() instanceof ServerLevel level && boss.isAlive()) {
            refresh(boss, level, level.getGameTime());
        }
    }

    public static void refresh(Mob boss, ServerLevel level, long now) {
        var data = boss.getPersistentData();
        if (!data.contains(ROSTER)) return;
        var roster = data.getCompoundOrEmpty(ROSTER);
        long grace = 20L * OlympusConfig.INSTANCE.bossGraceSeconds.get();
        for (String id : List.copyOf(roster.keySet())) {
            var entry = roster.getCompoundOrEmpty(id);
            if (level.getPlayerByUUID(UUID.fromString(id)) instanceof ServerPlayer player && present(boss, player)) {
                entry.remove("left");
            } else {
                if (!entry.contains("left")) entry.putLong("left", now);
                if (now - entry.getLongOr("left", now) >= grace) roster.remove(id);
            }
        }
        resize(boss, roster.size());
        if (roster.isEmpty()) data.remove(ROSTER);
    }

    private static void resize(Mob boss, int size) {
        var health = boss.getAttribute(Attributes.MAX_HEALTH);
        var modifier = health.getModifier(BONUS);
        double bonus = healthMultiplier(size) - 1;
        if ((modifier == null ? 0 : modifier.amount()) == bonus) return;
        float fraction = boss.getHealth() / boss.getMaxHealth();
        if (bonus == 0) health.removeModifier(BONUS);
        else health.addOrReplacePermanentModifier(new AttributeModifier(BONUS, bonus,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        boss.setHealth(fraction * boss.getMaxHealth());
    }

    // Only lift Minecraft's 1024 cap for this modifier; never change the shared registry attribute.
    public static float cappedHealth(LivingEntity boss, float vanilla) {
        var attribute = boss.getAttribute(Attributes.MAX_HEALTH);
        var modifier = attribute.getModifier(BONUS);
        return modifier == null ? vanilla : Math.max(vanilla, (float) (attribute.getBaseValue() * (1 + modifier.amount())));
    }

    @SubscribeEvent
    public static void hit(LivingDamageEvent.Post event) {
        if (event.getHealthDamage() > 0 && event.getEntity() instanceof Mob boss && boss instanceof ParticipantBoss
                && event.getSource().getEntity() instanceof ServerPlayer player) contribute(boss, player);
    }

    // One point of application for direct hits, projectiles and area attacks attributed to the boss.
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void damage(LivingIncomingDamageEvent event) {
        if (event.getSource().getEntity() instanceof Mob boss && boss instanceof ParticipantBoss) {
            int size = boss.getPersistentData().getCompoundOrEmpty(ROSTER).size();
            if (size > 1) event.setAmount((float) (event.getAmount() * damageMultiplier(size)));
        }
    }

    @SubscribeEvent
    public static void regeneration(MobEffectEvent.Added event) {
        if (event.getEntity() instanceof ServerPlayer fighter && event.getEffectSource() instanceof ServerPlayer healer
                && event.getEffectInstance().is(MobEffects.REGENERATION)) support(fighter, healer);
    }

    public static void support(ServerPlayer fighter, ServerPlayer healer) {
        if (fighter == healer || fighter.isSpectator() || !fighter.isAlive()) return;
        var area = fighter.getBoundingBox().inflate(OlympusConfig.INSTANCE.bossParticipationRadius.get());
        for (var boss : fighter.level().getEntitiesOfClass(Mob.class, area, mob -> mob instanceof ParticipantBoss)) {
            if (present(boss, fighter) && boss.getPersistentData().getCompoundOrEmpty(ROSTER).contains(fighter.getStringUUID())) {
                contribute(boss, healer);
            }
        }
    }
}
