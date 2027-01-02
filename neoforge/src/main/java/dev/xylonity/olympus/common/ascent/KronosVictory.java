package dev.xylonity.olympus.common.ascent;

import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.common.tartaros.PortalTravel;
import dev.xylonity.olympus.common.tartaros.TartarosCycle;
import dev.xylonity.olympus.network.payload.TimeEffectPayload;
import dev.xylonity.olympus.registry.OlympusSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** The clock outlives the dying entity. Resume an interrupted ceremony using saved game time. */
@EventBusSubscriber(modid = Olympus.MOD_ID)
public final class KronosVictory {
    private static final int STRIKE = 60;

    static void start(Pantheon data, ServerLevel level, BlockPos center) {
        var clock = new CompoundTag();
        clock.putString("dimension", level.dimension().identifier().toString());
        clock.putLong("center", center.asLong());
        clock.putLong("start", level.getGameTime());
        data.afterHours().put("victory", clock);
        data.afterHours().putBoolean("kronosDefeated", true);
        data.setDirty();
        tick(level.getServer(), data, level.getGameTime());
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        var server = event.getServer();
        var data = Pantheon.get(server);
        if (data.afterHours().contains("victory")) tick(server, data, server.overworld().getGameTime());
    }

    public static void tick(MinecraftServer server, Pantheon data, long now) {
        var clock = data.afterHours().getCompoundOrEmpty("victory");
        String dimension = clock.getStringOr("dimension", "");
        for (var level : server.getAllLevels()) {
            if (!level.dimension().identifier().toString().equals(dimension)) continue;
            var center = BlockPos.of(clock.getLongOr("center", 0));
            var origin = Vec3.atBottomCenterOf(center);
            long start = clock.getLongOr("start", now);
            long age = now - start;
            if (age < 80) {
                data.clockViewers.removeIf(id -> {
                    var player = level.getPlayerByUUID(id);
                    return player == null || player.distanceToSqr(origin) > 128 * 128;
                });
                for (var player : level.players()) {
                    if (player.distanceToSqr(origin) <= 128 * 128 && data.clockViewers.add(player.getUUID())) {
                        PacketDistributor.sendToPlayer(player, new TimeEffectPayload(start, Olympus.of("victory"),
                                level.dimension().identifier(), origin, new Vec3(0, 0, -1), start, start + 80, TartarosCycle.Phase.OPEN));
                    }
                }
            }
            if (age < 48 && age % 4 == 0 && clock.getLongOr("last", -1) != age) {
                clock.putLong("last", age);
                level.playSound(null, center, OlympusSounds.WARNING_CLOCK.get(), SoundSource.HOSTILE, 3, 0.6F + age / 60F);
            }
            if (age >= STRIKE && !clock.getBooleanOr("struck", false)) {
                clock.putBoolean("struck", true);
                level.playSound(null, center, OlympusSounds.TIME_BELL.get(), SoundSource.HOSTILE, 5, 0.8F);
                for (var player : level.players()) {
                    if (player.distanceToSqr(origin) <= 128 * 128) player.sendOverlayMessage(Component.translatable("ascent.invite.strike"));
                }
                PortalTravel.won(level, center);
                data.setDirty();
            }
            if (age >= 80) {
                data.afterHours().remove("victory");
                data.clockViewers.clear();
                data.setDirty();
            }
            return;
        }
        // The encounter dimension was removed with a data pack. Offer the migration fallback.
        data.afterHours().remove("victory");
        data.afterHours().putBoolean("legacyPortal", true);
        data.clockViewers.clear();
        data.setDirty();
    }
}
