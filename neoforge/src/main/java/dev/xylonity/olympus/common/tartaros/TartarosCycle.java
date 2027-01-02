package dev.xylonity.olympus.common.tartaros;

import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.common.ascent.Pantheon;
import dev.xylonity.olympus.common.block.TimeBridgeBlock;
import dev.xylonity.olympus.config.OlympusConfig;
import dev.xylonity.olympus.network.payload.TimeEffectPayload;
import dev.xylonity.olympus.registry.OlympusBlocks;
import dev.xylonity.olympus.registry.OlympusSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** The save holds just the epoch. Loaded chunks and entering players catch up from the same clock. */
@EventBusSubscriber(modid = Olympus.MOD_ID)
public final class TartarosCycle {
    public enum Phase {
        COLLAPSE, RISING, OPEN, WARNING;

        public boolean solid() {
            return this == OPEN || this == WARNING;
        }
    }

    public static final Identifier ARCH = Olympus.of("time_arch");
    public static final BlockPos EDGE = new BlockPos(0, 95, -49);
    public static final int LENGTH = 18;
    public static final int HALF_WIDTH = 2;
    public static final int FALL_TICKS = 50;
    public static final int RANGE = 144;
    public static final List<BlockPos> STONES = arch();
    private record Section(int x, int z, List<BlockPos> blocks) {}
    private static final List<Section> SECTIONS = sections();

    private static List<Section> sections() {
        var sections = new java.util.LinkedHashMap<Long, Section>();
        for (var pos : STONES) {
            int x = pos.getX() >> 4;
            int z = pos.getZ() >> 4;
            long key = ((long) x << 32) | (z & 0xffffffffL);
            sections.computeIfAbsent(key, _ -> new Section(x, z, new ArrayList<>())).blocks.add(pos);
        }
        return List.copyOf(sections.values());
    }
    private static final Map<ServerLevel, TartarosCycle> LEVELS = new WeakHashMap<>();
    private final Map<LevelChunk, Phase> applied = new WeakHashMap<>();
    private final Set<ServerPlayer> viewers = Collections.newSetFromMap(new WeakHashMap<>());
    private TimeEffectPayload current;

    /** A five-wide deck with a pair of stepped, parabolic ribs. Ordering also seeds the animation. */
    private static List<BlockPos> arch() {
        var result = new ArrayList<BlockPos>();
        for (var gate : TrialGate.ALL) appendArch(result, gate);
        return List.copyOf(result);
    }

    private static void appendArch(List<BlockPos> result, TrialGate gate) {
        for (int row = 0; row < LENGTH; row++) {
            double distance = (2.0 * row / (LENGTH - 1)) - 1;
            int depth = 1 + (int) Math.round(4 * distance * distance);
            for (int x = -HALF_WIDTH; x <= HALF_WIDTH; x++) {
                var top = gate.at(x, 95, 49 + row);
                if (Math.abs(x) == HALF_WIDTH) {
                    for (int y = depth; y >= 1; y--) result.add(top.below(y));
                }
                result.add(top);
            }
        }
    }

    public static long epoch(Pantheon data, long now) {
        var state = data.afterHours();
        if (!state.contains("cycleStart")) {
            state.putLong("cycleStart", now);
            data.setDirty();
        }
        return state.getLongOr("cycleStart", now);
    }

    public static TimeEffectPayload phaseAt(long epoch, long now, int length, int warningTicks) {
        long offset = Math.floorMod(now - epoch, length);
        long instance = now - offset;
        int rise = length * 80 / 100;
        int open = length * 85 / 100;
        int warning = length - Math.min(warningTicks, (length - open) / 2);
        if (offset < rise) return effect(instance, 0, rise, Phase.COLLAPSE);
        if (offset < open) return effect(instance, rise, open, Phase.RISING);
        if (offset < warning) return effect(instance, open, warning, Phase.OPEN);
        return effect(instance, warning, length, Phase.WARNING);
    }

    private static TimeEffectPayload effect(long instance, int start, int end, Phase phase) {
        return new TimeEffectPayload(instance, ARCH, TartarosWorld.KEY.identifier(),
                Vec3.atCenterOf(EDGE), new Vec3(0, 0, -1), instance + start, instance + end, phase);
    }

    @SubscribeEvent
    public static void tick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension().equals(TartarosWorld.KEY)) {
            LEVELS.computeIfAbsent(level, _ -> new TartarosCycle()).advance(level);
        }
    }

    private void advance(ServerLevel level) {
        var config = OlympusConfig.INSTANCE;
        var data = Pantheon.get(level.getServer());
        long now = level.getGameTime();
        long epoch = epoch(data, now);
        var next = phaseAt(epoch, now, config.tartarosCycleTicks.get(), config.tartarosWarningTicks.get());
        if (!next.equals(current)) {
            if (current != null) signal(level, next.phase());
            current = next;
            viewers.clear();
        }

        if (now % 20 == 0 && !level.players().isEmpty()) upgrade(level, data);

        // Do not request tickets. A fresh LevelChunk instance must always be reconciled, even
        // if a previous chunk at these coordinates had already seen the current phase.
        for (var section : SECTIONS) {
            var chunk = level.getChunkSource().getChunkNow(section.x, section.z);
            if (chunk == null || applied.get(chunk) == next.phase()) continue;
            for (var pos : section.blocks) apply(level, pos, next.phase());
            applied.put(chunk, next.phase());
        }

        viewers.removeIf(player -> player.isRemoved() || player.level() != level || !inRange(player));
        for (var player : level.players()) {
            if (inRange(player) && viewers.add(player)) PacketDistributor.sendToPlayer(player, current);
        }
    }

    private final Set<String> upgraded = new java.util.HashSet<>();

    private void upgrade(ServerLevel level, Pantheon data) {
        for (var gate : TrialGate.ALL) {
            var a = gate.at(-12, 95, 34);
            var b = gate.at(12, 95, 76);
            for (int x = Math.min(a.getX(), b.getX()) >> 4; x <= Math.max(a.getX(), b.getX()) >> 4; x++) {
                for (int z = Math.min(a.getZ(), b.getZ()) >> 4; z <= Math.max(a.getZ(), b.getZ()) >> 4; z++) {
                    String key = "clockGate_" + x + "_" + z;
                    if (upgraded.contains(key)) continue;
                    if (!data.afterHours().getBooleanOr(key, false)) {
                        var chunk = level.getChunkSource().getChunkNow(x, z);
                        if (chunk == null) continue;
                        if (level.players().stream().anyMatch(p -> gate.center.closerToCenterThan(p.position(), 13))) continue;
                        TartarosTerrain.upgradeGate(level, gate, x, z);
                        applied.remove(chunk);
                        data.afterHours().putBoolean(key, true);
                        data.setDirty();
                    }
                    upgraded.add(key);
                }
            }
        }
    }

    private static boolean inRange(ServerPlayer player) {
        for (var gate : TrialGate.ALL) {
            if (gate.center.closerToCenterThan(player.position(), RANGE)) return true;
        }
        return false;
    }

    /** Only the two non-dropping mechanical states count as owned. Never restore a region snapshot. */
    public static void apply(ServerLevel level, BlockPos pos, Phase phase) {
        var before = level.getBlockState(pos);
        boolean owned = before.is(OlympusBlocks.TIME_BRIDGE.get()) || before.is(OlympusBlocks.TIME_BRIDGE_CRACKED.get());
        if (!owned && (!before.isAir() || !phase.solid())) return;
        var target = switch (phase) {
            case COLLAPSE, RISING -> Blocks.AIR;
            case OPEN -> OlympusBlocks.TIME_BRIDGE.get();
            case WARNING -> OlympusBlocks.TIME_BRIDGE_CRACKED.get();
        };
        var state = target.defaultBlockState();
        if (phase == Phase.OPEN && pos.getY() == EDGE.getY()
                && Math.min(Math.abs(pos.getX()), Math.abs(pos.getZ())) == HALF_WIDTH) {
            var gate = TrialGate.forColumn(pos.getX(), pos.getZ());
            state = state.setValue(TimeBridgeBlock.INLAY, TimeBridgeBlock.Inlay.valueOf(gate.name()));
        }
        if (before != state) {
            // Rebuild each column from below so an item or swimmer in the gap is lifted out.
            if (before.isAir()) Block.pushEntitiesUp(before, state, level, pos);
            level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
        }
    }

    private static void signal(ServerLevel level, Phase phase) {
        var sound = switch (phase) {
            case WARNING -> OlympusSounds.TIME_FRACTURE.get();
            case OPEN -> OlympusSounds.TIME_BELL.get();
            case COLLAPSE -> OlympusSounds.TIME_FALL.get();
            case RISING -> null;
        };
        if (sound == null) return;
        for (var gate : TrialGate.ALL) {
            if (level.hasChunkAt(gate.center)) level.playSound(null, gate.center, sound, SoundSource.BLOCKS, 3f, 1f);
        }
    }
}
