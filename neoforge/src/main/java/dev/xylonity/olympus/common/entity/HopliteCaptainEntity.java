package dev.xylonity.olympus.common.entity;

import dev.xylonity.olympus.common.event.BossHealth;
import dev.xylonity.olympus.common.event.BossScaling;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

public final class HopliteCaptainEntity extends CursedHopliteEntity implements BossScaling.ParticipantBoss {
    private final ServerBossEvent bar = new ServerBossEvent(java.util.UUID.randomUUID(), getDisplayName(),
            BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        BossHealth.update(bar, this, "1");
        if (tickCount % 10 == 0) {
            for (var player : level.players()) {
                if (isAlive() && !isNoAi() && distanceToSqr(player) < 900) bar.addPlayer(player);
                else bar.removePlayer(player);
            }
        }
    }

    @Override
    public void stopSeenByPlayer(net.minecraft.server.level.ServerPlayer player) {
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

    public HopliteCaptainEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level, true);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MOVEMENT_SPEED, 0.29)
                .add(Attributes.FOLLOW_RANGE, 32).add(Attributes.ARMOR, 11)
                .add(Attributes.ATTACK_KNOCKBACK, 1.1).add(Attributes.KNOCKBACK_RESISTANCE, 0.65);
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }
}
