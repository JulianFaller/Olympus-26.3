package dev.xylonity.olympus.common.ascent;

import dev.xylonity.olympus.config.OlympusConfig;
import dev.xylonity.olympus.registry.OlympusEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.skeleton.WitherSkeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class Kronos extends WitherSkeleton {
    private final ServerBossEvent bar = new ServerBossEvent(UUID.randomUUID(), getName(),
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
    private final Map<UUID, Vec3> marks = new HashMap<>();
    private int countdown = 100;

    public Kronos(EntityType<? extends WitherSkeleton> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        xpReward = 500;
    }

    public static int summon(ServerPlayer player, boolean confirm) {
        var data = Pantheon.of(player);
        var level = player.level();
        var caller = data.god(player.getUUID());
        if (caller == null || !player.isAlive() || player.isSpectator()) return 0;
        if (Pantheon.step(data.seat(caller)) < 15) {
            player.sendSystemMessage(Component.translatable("ascent.unearned"));
            return 0;
        }
        var finale = data.finale();
        if (finale.contains("active") || finale.getBooleanOr("won", false)) {
            player.sendSystemMessage(Component.translatable("ascent.started", finale.getStringOr("place", "")));
            return 0;
        }
        int count = 0;
        for (God god : God.values()) {
            var seat = data.seat(god);
            if (Pantheon.step(seat) == 15 && level.players().stream().anyMatch(p -> p.isAlive() && !p.isSpectator()
                    && p.getStringUUID().equals(seat.getStringOr("owner", "")) && p.distanceToSqr(player) <= 256)) {
                count++;
            }
        }
        var warning = data.warnings.remove(player.getUUID());
        long now = level.getGameTime();
        if (count < God.values().length && (!confirm || warning == null || warning.count() != count || warning.expires() < now)) {
            data.warnings.put(player.getUUID(), new Pantheon.Warning(count, now + 600));
            var state = new CompoundTag();
            state.putInt("kronosWarning", count);
            PacketDistributor.sendToPlayer(player, new AscentView(state));
            return 0;
        }
        var boss = OlympusEntities.KRONOS.get().create(level, EntitySpawnReason.MOB_SUMMONED);
        if (boss == null) return 0;
        var pos = player.position().add(Vec3.directionFromRotation(0, player.getYRot()).scale(6));
        boss.setPos(pos);
        boss.getAttribute(Attributes.SCALE).setBaseValue(2.2);
        boss.refreshDimensions();
        if (level.getDifficulty() == Difficulty.PEACEFUL || !level.noCollision(boss)
                || level.getBlockState(boss.blockPosition().below()).isAir()) {
            player.sendSystemMessage(Component.translatable("ascent.space"));
            return 0;
        }
        boss.getAttribute(Attributes.MAX_HEALTH).setBaseValue(OlympusConfig.INSTANCE.kronosHealth.get());
        boss.setHealth(boss.getMaxHealth());
        boss.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        boss.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(OlympusConfig.INSTANCE.kronosDamage.get());
        boss.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.NETHERITE_HOE));
        boss.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
        boss.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.CLOCK));
        boss.setTarget(player);
        if (!level.addFreshEntity(boss)) return 0;
        finale.putString("active", boss.getStringUUID());
        finale.putString("place", level.dimension().identifier() + " " + boss.blockPosition().toShortString());
        data.setDirty();
        return 1;
    }

    @Override
    public void remove(RemovalReason reason) {
        bar.removeAllPlayers();
        if (reason == RemovalReason.DISCARDED && level() instanceof ServerLevel level) {
            var data = Pantheon.get(level.getServer());
            if (getStringUUID().equals(data.finale().getStringOr("active", ""))) {
                data.finale().remove("active");
                data.setDirty();
            }
        }
        super.remove(reason);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level) || !isAlive() || isNoAi()) return;
        bar.setProgress(getHealth() / getMaxHealth());
        if (tickCount % 10 == 0) {
            for (var player : level.players()) {
                if (distanceToSqr(player) < 2500) bar.addPlayer(player);
                else bar.removePlayer(player);
            }
        }
        if (--countdown == 50) {
            for (var player : level.players()) {
                if (player.isSpectator() || player.isCreative() || distanceToSqr(player) > 1024) continue;
                marks.put(player.getUUID(), player.position());
                player.sendSystemMessage(Component.translatable("ascent.dodge"), true);
            }
        }
        if (countdown % 4 == 0) {
            for (var pos : marks.values()) {
                for (int i = 0; i < 24; i++) {
                    var point = pos.add(new Vec3(3, 0.15, 0).yRot(i * 0.2618F));
                    level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, point.x, point.y, point.z, 1, 0, 0, 0, 0);
                }
            }
        }
        if (countdown > 0) return;
        for (var player : level.players()) {
            if (!player.isAlive() || player.isSpectator() || player.isCreative()) continue;
            if (marks.values().stream().anyMatch(pos -> player.distanceToSqr(pos) < 9)) {
                player.hurtServer(level, damageSources().mobAttack(this), OlympusConfig.INSTANCE.kronosDamage.get() * 2);
                player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 2));
            }
        }
        marks.clear();
        countdown = getHealth() < getMaxHealth() / 2 ? 80 : 140;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!(level() instanceof ServerLevel level) || !isDeadOrDying()) return;
        bar.removeAllPlayers();
        var data = Pantheon.get(level.getServer());
        if (!getStringUUID().equals(data.finale().getStringOr("active", ""))) return;
        data.finale().putBoolean("won", true);
        data.finale().remove("active");
        data.setDirty();
        level.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("ascent.won"), false);
        spawnAtLocation(level, new ItemStack(Items.NETHER_STAR, 4));
    }
}
