package dev.xylonity.olympus.test;

import dev.xylonity.olympus.common.ascent.KronosInvitation;
import dev.xylonity.olympus.common.ascent.KronosVictory;
import dev.xylonity.olympus.common.ascent.Pantheon;

import com.mojang.authlib.GameProfile;
import dev.xylonity.olympus.common.event.BossScaling;
import dev.xylonity.olympus.config.OlympusConfig;
import dev.xylonity.olympus.registry.OlympusEntities;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class BossTests {
    public static void invite(GameTestHelper h, List<ServerPlayer> players, int size) {
        var caller = players.getFirst();
        var data = Pantheon.of(caller);
        // GameTest players belong to the level, not to the connected client list.
        var online = new ArrayList<>(players);
        int result = KronosInvitation.open(caller, () -> online);
        if (size == 1) {
            h.assertTrue(result == 1, "Solo play needs only the caller");
            return;
        }
        h.assertTrue(result == 0 && KronosInvitation.pending(data) != null && !data.finale().contains("active"), "Wait for everyone");
        if (size == 3) {
            online.subList(1, online.size()).clear();
            KronosInvitation.refresh(data);
            h.assertTrue(data.finale().contains("active") && KronosInvitation.pending(data) == null,
                    "Last required participant left before start");
            return;
        }
        var old = KronosInvitation.pending(data);
        var ally = players.get(1);
        KronosInvitation.reply(ally, old, false);
        h.assertTrue(KronosInvitation.pending(data) == null && !data.finale().contains("nextSummon"), "Cancellation has no cost");
        KronosInvitation.open(caller, () -> players);
        var id = KronosInvitation.pending(data);
        h.assertTrue(KronosInvitation.reply(ally, old, true) == 0, "Expired confirmation ignored");
        var pos = ally.position();
        ally.setPos(pos.add(40, 0, 0));
        h.assertTrue(KronosInvitation.reply(ally, id, true) == 0, "Cannot confirm remotely");
        ally.setPos(pos);
        for (int i = 1; i < size; i++) {
            result = KronosInvitation.reply(players.get(i), id, true);
            h.assertTrue(result == (i == size - 1 ? 1 : 0), "Spawn only after last confirmation");
        }
        h.assertTrue(KronosInvitation.reply(ally, id, true) == 0 && KronosInvitation.pending(data) == null, "Duplicate ignored");
    }

    public static void strike(GameTestHelper h) {
        var level = h.getLevel();
        var data = Pantheon.get(level.getServer());
        h.assertTrue(data.defeated() && data.afterHours().contains("victory"), "Won before final strike");
        KronosVictory.tick(level.getServer(), data, level.getGameTime() + 60);
        h.assertTrue(data.afterHours().getCompoundOrEmpty("victory").getBooleanOr("struck", false), "13th strike");
        KronosVictory.tick(level.getServer(), data, level.getGameTime() + 80);
        h.assertTrue(!data.afterHours().contains("victory"), "Clock disappears after wave");
    }

    public static void run(GameTestHelper h) {
        var level = h.getLevel();
        var spawn = h.absoluteVec(new Vec3(8, 70, 8));
        var boss = OlympusEntities.KRONOS.get().create(level, EntitySpawnReason.COMMAND);
        var other = OlympusEntities.KRONOS.get().create(level, EntitySpawnReason.COMMAND);
        boss.setPos(spawn);
        other.setPos(spawn);
        boss.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        boss.setHealth(500);
        var players = new ArrayList<ServerPlayer>();
        for (int i = 1; i <= 7; i++) {
            var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "Fighter" + i));
            player.setGameMode(GameType.SURVIVAL);
            player.setPos(spawn.add(i, 0, 0));
            level.addNewPlayer(player);
            players.add(player);
            if (i == 2) BossScaling.support(players.getFirst(), player);
            else BossScaling.contribute(boss, player);
            BossScaling.contribute(boss, player);
            h.assertTrue(Math.abs(boss.getMaxHealth() - (1000 + (i - 1) * 650)) < 0.01, "Health for " + i);
            h.assertTrue(boss.getHealth() == boss.getMaxHealth() / 2, "Half health retained");
            h.assertTrue(Math.abs(BossScaling.damageMultiplier(i) - (1 + Math.min(5, i - 1) * 0.08)) < 0.001, "Damage cap");
        }
        h.assertTrue(other.getMaxHealth() == OlympusConfig.INSTANCE.kronosHealth.get(), "Independent arena");
        for (var source : List.of(boss.damageSources().mobAttack(boss), boss.damageSources().trident(other, boss),
                new net.minecraft.world.damagesource.DamageSource(level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE).getOrThrow(net.minecraft.world.damagesource.DamageTypes.LIGHTNING_BOLT), null, boss))) {
            var hit = new LivingIncomingDamageEvent(players.getFirst(), new DamageContainer(source, 10));
            BossScaling.damage(hit);
            h.assertTrue(Math.abs(hit.getAmount() - 14) < 0.01, "Single bonus for melee, projectile or pulse");
        }
        var save = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        boss.saveWithoutId(save);
        other.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), save.buildResult()));
        h.assertTrue(other.getMaxHealth() == 4900 && other.getHealth() == 2450, "Reload group with correct fraction");
        long now = level.getGameTime();
        players.get(1).setGameMode(GameType.SPECTATOR);
        players.get(2).setHealth(0);
        players.get(3).discard();
        for (int i = 4; i < players.size(); i++) players.get(i).setPos(spawn.add(100, 0, 0));
        BossScaling.refresh(other, level, now);
        BossScaling.refresh(other, level, now + 599);
        h.assertTrue(other.getMaxHealth() == 4900, "Grace after death, withdrawal, spectator and disconnect");
        players.get(4).setPos(spawn);
        BossScaling.refresh(other, level, now + 600);
        h.assertTrue(other.getMaxHealth() == 1650 && other.getHealth() == 825, "Return within grace");
        players.get(4).setPos(spawn.add(100, 0, 0));
        BossScaling.refresh(other, level, now + 601);
        BossScaling.refresh(other, level, now + 1201);
        h.assertTrue(other.getMaxHealth() == 1000 && other.getHealth() == 500, "Solo restored");
        players.forEach(ServerPlayer::discard);
        h.succeed();
    }
}
