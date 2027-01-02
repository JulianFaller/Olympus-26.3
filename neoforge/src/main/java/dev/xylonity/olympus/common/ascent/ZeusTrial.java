package dev.xylonity.olympus.common.ascent;

import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.common.tartaros.TartarosWorld;
import dev.xylonity.olympus.config.OlympusConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.List;

@EventBusSubscriber(modid = Olympus.MOD_ID)
public final class ZeusTrial {
    public static final List<BlockPos> ANCHORS = List.of(new BlockPos(-5, 96, -184),
            new BlockPos(0, 96, -184), new BlockPos(5, 96, -184));
    public static final BlockPos A = new BlockPos(-8, 99, -195);
    public static final BlockPos B = new BlockPos(0, 101, -199);
    public static final BlockPos C = new BlockPos(8, 99, -195);
    public static final BlockPos TIP = new BlockPos(0, 105, -207);
    private static final List<BlockPos> RODS = List.of(A, B, C);
    private static final OlympusConfig CONFIG = OlympusConfig.INSTANCE;
    private static final int FLIGHT = 24;

    public static BlockPos anchor(ServerLevel level) {
        return ANCHORS.get(Math.floorMod(Long.hashCode(level.getSeed()), 3));
    }

    private static boolean inside(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && player.level().dimension() == TartarosWorld.KEY
                && player.position().distanceToSqr(0, 97, -192) <= 35 * 35;
    }

    private static CompoundTag active(ServerPlayer player) {
        if (!inside(player)) return null;
        var data = Pantheon.of(player);
        if (data.god(player.getUUID()) != God.ZEUS || !data.unlocked(God.ZEUS)) return null;
        return data.seat(God.ZEUS);
    }

    private static void charge(ServerPlayer player, CompoundTag seat, int seconds) {
        seat.putLong("stormUntil", player.level().getGameTime() + seconds * 20L);
        Pantheon.of(player).setDirty();
    }

    public static void scan(ServerPlayer player) {
        var seat = active(player);
        if (seat != null && Pantheon.step(seat) == 15
                && anchor(player.level()).closerToCenterThan(player.position(), CONFIG.eagleEyeRadius.get())) {
            charge(player, seat, CONFIG.anchorSeconds.get());
        }
    }

    @SubscribeEvent
    public static void interact(PlayerInteractEvent.RightClickBlock event) {
        if (!event.isCanceled() && event.getEntity() instanceof ServerPlayer player && ANCHORS.contains(event.getPos())) {
            touch(player, event.getPos());
        }
    }

    private static boolean charged(ServerPlayer player, CompoundTag seat) {
        return seat.getLongOr("stormUntil", -1) >= player.level().getGameTime();
    }

    public static void touch(ServerPlayer player, BlockPos pos) {
        var seat = active(player);
        if (seat == null || Pantheon.step(seat) != 15 || !charged(player, seat)
                || !anchor(player.level()).equals(pos) || !pos.closerToCenterThan(player.position(), 5)
                || !player.level().getBlockState(pos).is(Blocks.GILDED_BLACKSTONE)) return;
        seat.remove("stormUntil");
        Trials.advance(player, true);
    }

    public static void hit(ServerPlayer player, BlockPos pos) {
        var seat = active(player);
        if (seat == null || seat.contains("stormArrival") || !player.level().getBlockState(pos).is(Blocks.SEA_LANTERN)) return;
        int step = Pantheon.step(seat);
        if (step == 16 && RODS.contains(pos)) {
            int progress = charged(player, seat) ? seat.getIntOr("progress", 0) : 0;
            if (RODS.indexOf(pos) != progress) {
                reset(player, seat);
                return;
            }
            seat.putInt("progress", progress);
            if (progress == 0) charge(player, seat, CONFIG.conductorSeconds.get());
            Trials.advance(player, false);
            if (progress == 2) charge(player, seat, CONFIG.spireSeconds.get());
        } else if (step == 17 && pos.equals(C)) {
            charge(player, seat, CONFIG.spireSeconds.get());
        } else if (step == 17 && pos.equals(TIP) && charged(player, seat)) {
            seat.putLong("stormArrival", player.level().getGameTime() + FLIGHT);
            Pantheon.of(player).setDirty();
        }
    }

    static void reset(ServerPlayer player, CompoundTag seat) {
        seat.remove("stormUntil");
        seat.remove("stormArrival");
        seat.putInt("progress", 0);
        Pantheon.of(player).setDirty();
    }

    public static void tick(ServerPlayer player, CompoundTag seat) {
        int step = Pantheon.step(seat);
        if (step < 15 || step > 17) return;
        if (!inside(player) || !Pantheon.of(player).unlocked(God.ZEUS)) {
            if (seat.contains("stormUntil")) reset(player, seat);
            return;
        }
        var level = player.level();
        long now = level.getGameTime();
        if (step == 17 && seat.contains("stormArrival")) {
            long left = seat.getLongOr("stormArrival", now) - now;
            Vec3 start = Vec3.atCenterOf(C);
            Vec3 point = start.lerp(Vec3.atCenterOf(TIP), 1 - (double) left / FLIGHT);
            if (left % 4 == 0) {
                net.neoforged.neoforge.network.PacketDistributor.sendToPlayersNear(level, null, point.x, point.y, point.z, 64,
                        new dev.xylonity.olympus.network.payload.LightningBoltPayload(start, point, true));
            }
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, point.x, point.y + 0.6, point.z, 12, 0.2, 0.3, 0.2, 0.08);
            if (left <= 0) {
                reset(player, seat);
                if (level.getBlockState(TIP).is(Blocks.SEA_LANTERN)) Trials.advance(player, true);
            }
            return;
        }
        if (seat.contains("stormUntil") && !charged(player, seat)) reset(player, seat);
        if (now % 4 != 0) return;
        int progress = Math.clamp(seat.getIntOr("progress", 0), 0, 2);
        if (step == 15 && !charged(player, seat)) return;
        BlockPos target = step == 15 ? anchor(level) : step == 16 ? RODS.get(progress) : charged(player, seat) ? TIP : C;
        String label = step == 15 ? "⚡" : step == 17 && charged(player, seat) ? "▲" : "ABC".substring(RODS.indexOf(target), RODS.indexOf(target) + 1);
        long seconds = Math.max(0, (seat.getLongOr("stormUntil", now) - now + 19) / 20);
        player.sendOverlayMessage(Component.literal(label + (seconds > 0 ? " · " + seconds + " s" : "")));
        Vec3 center = Vec3.atCenterOf(target).add(0, 1, 0);
        level.sendParticles(player, ParticleTypes.ELECTRIC_SPARK, true, true, center.x, center.y, center.z, 12, 0.25, 0.4, 0.25, 0.03);
        if (step == 17 && charged(player, seat)) {
            for (int i = 0; i <= 16; i++) {
                Vec3 p = Vec3.atCenterOf(A).lerp(Vec3.atCenterOf(C), i / 16.0);
                level.sendParticles(player, ParticleTypes.END_ROD, true, true, p.x, p.y + 1, p.z, 1, 0, 0, 0, 0);
            }
        }
    }

    private ZeusTrial() {}
}
