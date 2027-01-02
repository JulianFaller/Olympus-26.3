package dev.xylonity.olympus.common.ascent;

import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.common.tartaros.TartarosSentinel;
import dev.xylonity.olympus.common.tartaros.TartarosWorld;
import dev.xylonity.olympus.common.tartaros.TideCourse;
import dev.xylonity.olympus.config.OlympusConfig;
import dev.xylonity.olympus.registry.OlympusEntities;
import dev.xylonity.olympus.registry.OlympusItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.List;

@EventBusSubscriber(modid = Olympus.MOD_ID)
public final class RegionTrials {
    private static final OlympusConfig CONFIG = OlympusConfig.INSTANCE;
    private static final BlockPos RING = new BlockPos(186, 96, 0);
    public static final BlockPos BELL = TideCourse.BELL;
    public static final List<BlockPos> CELLS = List.of(new BlockPos(-6, 96, 192),
            new BlockPos(0, 96, 192), new BlockPos(6, 96, 192));
    private static final BlockPos WATCH = new BlockPos(-177, 96, 0);
    public static final BlockPos FLAG = new BlockPos(-184, 96, 0);
    private static final BlockPos GAP = new BlockPos(-192, 96, 0);

    public static BlockPos start(God god) {
        return switch (god) {
            case POSEIDON -> RING;
            case HADES -> CELLS.getFirst();
            case ARES -> WATCH;
            default -> throw new IllegalArgumentException();
        };
    }

    private static boolean inside(ServerPlayer p, God god) {
        return p.isAlive() && !p.isSpectator() && p.level().dimension() == TartarosWorld.KEY
                && start(god).closerToCenterThan(p.position(), god == God.HADES ? 160 : god == God.POSEIDON ? 120 : 40) && Pantheon.of(p).unlocked(god);
    }

    @SubscribeEvent
    public static void interact(PlayerInteractEvent.RightClickBlock event) {
        if (!event.isCanceled() && event.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND
                && event.getEntity() instanceof ServerPlayer p && p.level().dimension() == TartarosWorld.KEY) touch(p, event.getPos());
    }

    private static void begin(ServerPlayer p, CompoundTag seat, int seconds) {
        seat.putLong("attempt", p.level().getGameTime() + seconds * 20L);
        Pantheon.of(p).setDirty();
        p.level().playSound(null, p.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 0.8F, 0.7F);
    }

    public static void touch(ServerPlayer p, BlockPos pos) {
        var data = Pantheon.of(p);
        var god = data.god(p.getUUID());
        if (god == null || god == God.ZEUS || !inside(p, god) || !pos.closerToCenterThan(p.position(), 5)) return;
        var seat = data.seat(god);
        int step = Pantheon.step(seat);
        if (step < 15 || step > 17) return;
        var state = p.level().getBlockState(pos);
        switch (god) {
            case POSEIDON -> {
                if (step <= 16 && pos.equals(RING) && state.is(Blocks.GILDED_BLACKSTONE)) {
                    if (step == 15) Trials.advance(p, true);
                    seat.putInt("progress", 0);
                    data.volley.clear();
                    data.chase.clear();
                    begin(p, seat, CONFIG.tideSeconds.get());
                } else if (step == 17 && pos.equals(BELL) && state.is(Blocks.BELL)
                        && seat.getLongOr("attempt", -1) >= p.level().getGameTime()) {
                    reset(p, god, seat);
                    Trials.advance(p, true);
                }
            }
            case HADES -> {
                if (step == 17) {
                    data.prison.collect(p, seat, pos);
                    return;
                }
                data.prison.returnFromGate(p, pos);
                int cell = CELLS.indexOf(pos);
                if (cell < 0 || !state.is(Blocks.CRYING_OBSIDIAN)) return;
                data.prison.free(p, seat, cell);
            }
            case ARES -> {
                if (step == 15 && pos.equals(WATCH) && state.is(Blocks.LODESTONE)) {
                    data.raid.start(p);
                } else if (step == 15) {
                    data.raid.build(p, pos);
                } else if (pos.equals(FLAG) && state.is(Blocks.GILDED_BLACKSTONE)) {
                    if (step == 16 || step == 17 && !seat.contains("hold")) {
                        reset(p, god, seat);
                        begin(p, seat, CONFIG.chargeSeconds.get());
                        if (step == 17) spawnLeader(p, seat);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            var data = Pantheon.of(p);
            var god = data.god(p.getUUID());
            if (god == God.HADES && Pantheon.step(data.seat(god)) == 17) {
                // Keep the carried souls and last visited pass, never the transient actors.
                data.prison.clear(data.seat(god));
            } else if (god != null && god != God.ZEUS) reset(p, god, data.seat(god));
        }
    }

    private static final List<String> TEMPORARY = List.of("attempt", "fallen", "hold", "leader", "visited",
            "spiritPos", "soul", "march", "soulReturn", "insideHatch", "raider0", "raider1");

    public static void reset(ServerPlayer p, God god, CompoundTag seat) {
        int step = Pantheon.step(seat);
        if (step < 15) return;
        if (god == God.POSEIDON) {
            Pantheon.of(p).volley.clear();
            Pantheon.of(p).chase.clear();
        }
        if (god == God.ARES) Pantheon.of(p).raid.clear();
        if (god == God.HADES) Pantheon.of(p).prison.clear(seat);
        var leader = leader(p, seat);
        if (leader != null) leader.discard();
        boolean changed = false;
        for (int i = 0; i < 2; i++) {
            var raider = raider(p, seat, i);
            if (raider != null) raider.discard();
        }
        for (String key : TEMPORARY) {
            if (seat.contains(key)) {
                seat.remove(key);
                changed = true;
            }
        }
        if (god == God.POSEIDON && step <= 17 && seat.getIntOr("progress", 0) != 0) {
            seat.putInt("progress", 0);
            changed = true;
        }
        if (changed) Pantheon.of(p).setDirty();
    }

    public static void tick(ServerPlayer p, God god, CompoundTag seat) {
        int step = Pantheon.step(seat);
        if (step < 15 || step > 17 || god == God.ZEUS) return;
        if (!inside(p, god)) {
            reset(p, god, seat);
            return;
        }
        if (step == 17 && god == God.ARES) {
            for (int i = 0; i < 2; i++) {
                var mob = raider(p, seat, i);
                if (mob != null) mob.refreshCharge();
            }
        }
        long left = seat.getLongOr("attempt", -1) - p.level().getGameTime();
        switch (god) {
            case POSEIDON -> tide(p, seat, step, left);
            case HADES -> {
                var prison = Pantheon.of(p).prison;
                if (step == 17) prison.ascend(p, seat);
                else prison.tick(p, seat);
            }
            case ARES -> battle(p, seat, step, left);
        }
    }

    static void mark(ServerPlayer p, BlockPos pos, SimpleParticleType type, long ticks) {
        if (p.level().getGameTime() % 5 != 0) return;
        var point = Vec3.atCenterOf(pos);
        p.level().sendParticles(p, type, true, true, point.x, point.y + 0.6, point.z, 7, 0.25, 0.4, 0.25, 0.03);
        p.sendOverlayMessage(Component.literal("\u25C6 " + pos.getX() + " / " + pos.getY() + " / " + pos.getZ()
                + (ticks > 0 ? "   \u00B7   " + ((ticks + 19) / 20) + " s" : "")));
    }

    private static void tide(ServerPlayer p, CompoundTag seat, int step, long left) {
        var gates = TideCourse.HATCHES;
        var data = Pantheon.of(p);
        if (seat.contains("attempt")) {
            int progress = step == 17 ? gates.size() : seat.getIntOr("progress", 0);
            if (left < 0 || data.chase.caught(p, progress, step == 17, left)) {
                reset(p, God.POSEIDON, seat);
                if (step == 17 && p.getBlockX() == gates.getLast().getX()) seat.putBoolean("insideHatch", true);
                p.sendSystemMessage(Component.translatable(left < 0 ? "ascent.tide.expired" : "ascent.tide.caught")
                        .append(Component.translatable(step == 17 ? "ascent.tide.retry" : "ascent.tide.restart")));
                return;
            }
            data.volley.tick(p);
        }
        int index = step == 16 ? Math.clamp(seat.getIntOr("progress", 0), 0, gates.size() - 1) : gates.size() - 1;
        var opening = gates.get(index);
        if (left < 0 && step != 17) {
            mark(p, RING, ParticleTypes.BUBBLE, 0);
            return;
        }
        if (step == 17 && left >= 0) {
            mark(p, BELL, ParticleTypes.END_ROD, left);
            return;
        }
        mark(p, opening, ParticleTypes.BUBBLE, left);
        var pos = p.blockPosition();
        if (seat.contains("insideHatch")) {
            if (pos.getX() == TideCourse.HATCHES.getLast().getX()) return;
            seat.remove("insideHatch");
            Pantheon.of(p).setDirty();
        }
        if (!p.level().getBlockState(pos).is(Blocks.WATER)) return;
        if (pos.getX() == opening.getX() && Math.abs(pos.getZ() - opening.getZ()) <= 1
                && Math.abs(pos.getY() - opening.getY()) <= 1) {
            if (step == 16) Trials.advance(p, false);
            if (index == gates.size() - 1) begin(p, seat, CONFIG.bellSeconds.get());
        } else if (left >= 0 && pos.getX() >= 185 && pos.getX() < Math.min(202, opening.getX()) && Math.abs(pos.getZ()) <= 2) {
            Vec3 flow = Vec3.atCenterOf(opening).subtract(p.position()).normalize().scale(0.055);
            p.push(flow.x, flow.y + 0.015, flow.z);
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(p));
        }
    }

    private static TartarosSentinel raider(ServerPlayer p, CompoundTag seat, int index) {
        if (!seat.contains("raider" + index)) return null;
        var level = p.level().getServer().getLevel(TartarosWorld.KEY);
        return level != null && level.getEntity(seat.getIntOr("raider" + index, -1)) instanceof TartarosSentinel mob
                && mob.isRaiderOf(p) ? mob : null;
    }

    private static void ambush(ServerPlayer p, CompoundTag seat) {
        var type = OlympusEntities.ASH_HOPLITE.get();
        for (int i = 0; i < 2; i++) {
            var mob = type.create(p.level(), EntitySpawnReason.EVENT);
            if (mob == null) continue;
            mob.setPos(-195.5, 96, i == 0 ? -1.5 : 2.5);
            mob.raid(p);
            if (p.level().noCollision(mob) && p.level().addFreshEntity(mob)) seat.putInt("raider" + i, mob.getId());
        }
    }

    private static TartarosSentinel leader(ServerPlayer p, CompoundTag seat) {
        if (!seat.contains("leader")) return null;
        var level = p.level().getServer().getLevel(TartarosWorld.KEY);
        return level != null && level.getEntity(seat.getIntOr("leader", -1)) instanceof TartarosSentinel guard
                && guard.isLeaderOf(p) ? guard : null;
    }

    private static void spawnLeader(ServerPlayer p, CompoundTag seat) {
        var guard = OlympusEntities.ASH_HOPLITE.get().create(p.level(), EntitySpawnReason.EVENT);
        if (guard == null) return;
        guard.leadCharge(p);
        guard.setPos(-202.5, 96, 0.5);
        if (p.level().addFreshEntity(guard)) seat.putInt("leader", guard.getId());
    }

    @SubscribeEvent
    public static void attack(AttackEntityEvent event) {
        if (!event.isCanceled() && event.getEntity() instanceof ServerPlayer p
                && event.getTarget() instanceof TartarosSentinel guard && guard.isLeaderOf(p)) {
            strike(p, guard);
            event.setCanceled(true);
        }
    }

    public static void strike(ServerPlayer p, Entity target) {
        var data = Pantheon.of(p);
        var seat = data.seat(God.ARES);
        var weapon = p.getMainHandItem();
        if (data.god(p.getUUID()) != God.ARES || !inside(p, God.ARES) || Pantheon.step(seat) != 17
                || target == null || target != leader(p, seat) || p.distanceToSqr(target) > 16 || !p.hasLineOfSight(target)
                || !weapon.is(OlympusItems.SPEAR_OF_ARES.get()) || !Relics.allowed(p, weapon)
                || seat.getLongOr("attempt", -1) <= p.level().getGameTime()) return;
        p.level().sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + 1, target.getZ(), 32, 0.4, 0.6, 0.4, 0.2);
        reset(p, God.ARES, seat);
        ambush(p, seat);
        seat.putLong("hold", p.level().getGameTime() + CONFIG.holdSeconds.get() * 20L);
        data.setDirty();
    }

    private static void battle(ServerPlayer p, CompoundTag seat, int step, long left) {
        if (step == 15) {
            var raid = Pantheon.of(p).raid;
            if (!raid.tick(p)) mark(p, WATCH, ParticleTypes.FLAME, 0);
            return;
        }
        if (seat.contains("hold")) {
            long remaining = seat.getLongOr("hold", 0) - p.level().getGameTime();
            mark(p, FLAG, ParticleTypes.END_ROD, remaining);
            int range = remaining > CONFIG.holdSeconds.get() * 10L ? 24 : 9;
            if (!FLAG.closerToCenterThan(p.position(), range) || !p.level().getBlockState(FLAG).is(Blocks.GILDED_BLACKSTONE)) {
                reset(p, God.ARES, seat);
            } else if (remaining <= 0) {
                reset(p, God.ARES, seat);
                Trials.advance(p, true);
            }
            return;
        }
        if (!seat.contains("attempt")) {
            mark(p, FLAG, ParticleTypes.FLAME, 0);
            return;
        }
        double phase = Math.clamp(1 - left / (20.0 * CONFIG.chargeSeconds.get()), 0, 1);
        double x = -202.5 + (step == 16 ? 10 : 18) * phase;
        if (step < 17 && !seat.contains("leader")) spawnLeader(p, seat);
        var guard = leader(p, seat);
        if (step == 17 && (guard == null || left <= 0)) {
            reset(p, God.ARES, seat);
            return;
        }
        if (guard != null) {
            guard.setPos(x, 96, 0.5);
            guard.refreshCharge();
            if (left == 10) guard.thrust();
            if (left <= 0) {
                guard.discard();
                seat.remove("leader");
            }
        }
        mark(p, step == 16 ? GAP : BlockPos.containing(x, 96, 0), ParticleTypes.FLAME, left);
        if (left % 2 == 0) {
            p.level().sendParticles(ParticleTypes.LAVA, x, 96.2, 0.5, 2, 0.15, 0, 0.4, 0.02);
        }
        if (left > 0) return;
        if (step == 16) {
            var shield = p.getItemBlockingWith();
            if (GAP.closerToCenterThan(p.position(), 2.5) && p.getLookAngle().x < -0.5
                    && shield != null && shield.is(OlympusItems.ARES_SHIELD.get()) && Relics.allowed(p, shield)) {
                Trials.advance(p, true);
                begin(p, seat, CONFIG.chargeSeconds.get());
                spawnLeader(p, seat);
            } else {
                reset(p, God.ARES, seat);
            }
        }
    }

    private RegionTrials() {}
}
