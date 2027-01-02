package dev.xylonity.olympus.common.tartaros;

import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.common.ascent.Pantheon;
import dev.xylonity.olympus.common.block.TimeGateBlock;
import dev.xylonity.olympus.config.OlympusConfig;
import dev.xylonity.olympus.registry.OlympusBlocks;
import dev.xylonity.olympus.registry.OlympusSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.Set;

@EventBusSubscriber(modid = Olympus.MOD_ID)
public final class PortalTravel {
    public static final BlockPos ARRIVAL = new BlockPos(0, 96, 0);
    public static final BlockPos EXIT = ARRIVAL.south(6);
    private static final String LEDGE = "olympus:last_ledge";

    private record Site(ServerLevel level, BlockPos pos, boolean large) {
        Site(ServerLevel level, BlockPos pos) {
            this(level, pos, false);
        }

        java.util.List<KronosGate.Cell> cells() {
            return large ? KronosGate.LARGE : KronosGate.SMALL;
        }

        CompoundTag save() {
            var tag = new CompoundTag();
            tag.putString("dimension", level.dimension().identifier().toString());
            tag.putLong("pos", pos.asLong());
            tag.putBoolean("large", large);
            tag.putBoolean("rift", true);
            return tag;
        }

        static Site read(MinecraftServer server, CompoundTag tag) {
            if (!tag.contains("pos")) return null;
            for (var level : server.getAllLevels()) {
                if (level.dimension().identifier().toString().equals(tag.getStringOr("dimension", ""))) {
                    return new Site(level, BlockPos.of(tag.getLongOr("pos", 0)), tag.getBooleanOr("large", false));
                }
            }
            return null;
        }

        String label() {
            return level.dimension().identifier() + " " + pos.toShortString();
        }

        void close() {
            for (var cell : cells()) {
                var at = cell.at(pos);
                if (level.getBlockState(at).is(OlympusBlocks.TIME_GATE.get())) {
                    level.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
                }
            }
        }

        boolean open() {
            boolean migrate = large && level.dimension() == TartarosWorld.KEY && pos.equals(EXIT)
                    && KronosGate.oldArch(level);
            for (var cell : cells()) {
                var state = level.getBlockState(cell.at(pos));
                if (migrate && cell.z() == 0 && Math.abs(cell.x()) <= 2
                        && (cell.y() == 4 || Math.abs(cell.x()) == 2 && cell.y() < 4)) continue;
                if (!KronosGate.clear(state) && !state.is(OlympusBlocks.TIME_GATE.get())) return false;
            }
            for (var cell : cells()) {
                var at = cell.at(pos);
                var desired = OlympusBlocks.TIME_GATE.get().defaultBlockState().setValue(TimeGateBlock.PART, cell.part());
                if (level.getBlockState(at) != desired) level.setBlockAndUpdate(at, desired);
            }
            return true;
        }
    }

    private static boolean ensureExit(ServerLevel level) {
        if (new Site(level, EXIT, true).open()) return true;
        // A modified plaza must still allow the player to leave without replacing their builds.
        if (level.getBlockState(EXIT).is(OlympusBlocks.TIME_GATE.get())
                && level.getBlockState(EXIT).getValue(TimeGateBlock.PART) == TimeGateBlock.Part.VORTEX) return true;
        return new Site(level, EXIT).open();
    }

    public static void started(ServerLevel level) {
        var data = Pantheon.get(level.getServer());
        var state = data.afterHours();
        var old = Site.read(level.getServer(), state.getCompoundOrEmpty("portal"));
        if (old != null) {
            state.put("previousPortal", old.save());
            old.close();
            state.remove("portal");
        }
        data.setDirty();
    }

    public static void aborted(ServerLevel level) {
        var state = Pantheon.get(level.getServer()).afterHours();
        if (state.contains("previousPortal")) {
            state.put("pendingPortal", state.getCompoundOrEmpty("previousPortal").copy());
            place(level.getServer(), false);
        }
    }

    public static void won(ServerLevel level, BlockPos origin) {
        var data = Pantheon.get(level.getServer());
        var state = data.afterHours();
        state.putBoolean("kronosDefeated", true);
        state.remove("legacyPortal");
        state.put("pendingPortal", new Site(level, origin).save());
        data.setDirty();
        place(level.getServer(), true);
    }

    private static void place(MinecraftServer server, boolean announceFailure) {
        var data = Pantheon.get(server);
        var state = data.afterHours();
        var target = Site.read(server, state.getCompoundOrEmpty("pendingPortal"));
        if (target == null) return;
        var safe = find(target.level, target.pos, true);
        if (safe == null) {
            if (announceFailure) server.getPlayerList().broadcastSystemMessage(
                    Component.translatable("ascent.gate.blocked", target.label()), false);
            return;
        }
        var site = new Site(target.level, safe, KronosGate.fits(target.level, safe));
        if (!site.open()) return;
        state.put("portal", site.save());
        state.remove("pendingPortal");
        state.remove("previousPortal");
        state.remove("legacyPortal");
        data.setDirty();
        if (!state.contains("victory")) site.level.playSound(null, safe, OlympusSounds.TIME_BELL.get(), SoundSource.BLOCKS, 2, 0.6F);
        server.getPlayerList().broadcastSystemMessage(Component.translatable("ascent.gate", site.label()), false);
    }

    static boolean safeColumn(ServerLevel level, BlockPos pos, int height) {
        var floor = pos.below();
        if (!level.getWorldBorder().isWithinBounds(pos) || floor.getY() < level.getMinY()
                || pos.getY() + height - 1 > level.getMaxY()) return false;
        var base = level.getBlockState(floor);
        if (!base.isFaceSturdy(level, floor, Direction.UP) || !base.getFluidState().isEmpty()
                || base.hasBlockEntity() || base.is(Blocks.MAGMA_BLOCK) || base.is(Blocks.CAMPFIRE)
                || base.is(Blocks.SOUL_CAMPFIRE) || base.is(Blocks.CACTUS)) return false;
        for (int i = 0; i < height; i++) {
            if (!KronosGate.clear(level.getBlockState(pos.above(i)))) return false;
        }
        return true;
    }

    public static BlockPos find(ServerLevel level, BlockPos origin, boolean gate) {
        BlockPos fallback = null;
        for (var pos : BlockPos.withinManhattan(origin, 14)) {
            if (pos.distSqr(origin) > 64 || !safeColumn(level, pos, gate ? 4 : 2)) continue;
            if (gate) {
                boolean clear = true;
                for (var cell : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 0, 1))) {
                    if (!safeColumn(level, cell, 4)) {
                        clear = false;
                        break;
                    }
                }
                if (!clear) continue;
                if (!KronosGate.fits(level, pos)) {
                    if (fallback == null) fallback = pos.immutable();
                    continue;
                }
            }
            return pos.immutable();
        }
        return fallback;
    }

    private static BlockPos spawn(ServerLevel level) {
        var pos = level.getServer().getRespawnData().pos();
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos);
    }

    @SubscribeEvent
    public static void retry(ServerTickEvent.Post event) {
        var server = event.getServer();
        if (server.getTickCount() % 100 == 0) maintain(server);
    }

    public static void maintain(MinecraftServer server) {
        var data = Pantheon.get(server);
        var state = data.afterHours();
        if (data.finale().contains("active") || state.contains("victory")) return;
        if (state.contains("portal")) {
            var site = Site.read(server, state.getCompoundOrEmpty("portal"));
            if (site == null || !site.level.hasChunkAt(site.pos)) return;
            if (!site.large && !state.getCompoundOrEmpty("portal").getBooleanOr("rift", false)) {
                site.close();
                state.remove("portal");
                state.put("pendingPortal", site.save());
                data.setDirty();
                place(server, true);
                if (!state.contains("portal") && site.open()) {
                    state.put("portal", site.save());
                    state.remove("pendingPortal");
                }
                return;
            }
            for (var cell : site.cells()) {
                var at = cell.at(site.pos);
                if (!site.level.hasChunkAt(at)) continue;
                var block = site.level.getBlockState(at);
                if (!block.is(OlympusBlocks.TIME_GATE.get()) || block.getValue(TimeGateBlock.PART) != cell.part()) {
                    site.close();
                    state.remove("portal");
                    state.put("pendingPortal", site.save());
                    data.setDirty();
                    place(server, true);
                    break;
                }
            }
            return;
        }
        if (state.getBooleanOr("legacyPortal", false) && !state.contains("pendingPortal")) {
            state.put("pendingPortal", new Site(server.overworld(), spawn(server.overworld())).save());
            data.setDirty();
            place(server, true);
        } else if (state.contains("pendingPortal")) {
            var site = Site.read(server, state.getCompoundOrEmpty("pendingPortal"));
            if (site != null && site.level.hasChunkAt(site.pos)) place(server, false);
        }
    }

    public static boolean travel(ServerPlayer player) {
        var level = player.level();
        var server = level.getServer();
        var data = Pantheon.get(server);
        var portal = Site.read(server, data.afterHours().getCompoundOrEmpty("portal"));
        var feet = player.blockPosition();
        boolean leaving = level.dimension() == TartarosWorld.KEY;
        var source = leaving ? new Site(level, EXIT, true) : portal;
        if (source == null || source.level != level || !player.isAlive() || player.isSpectator()
                || player.isPassenger() || player.isOnPortalCooldown() || Math.abs(feet.getX() - source.pos.getX()) > (source.large ? 2 : 0)
                || feet.getZ() != source.pos.getZ() || feet.getY() < source.pos.getY()
                || feet.getY() > source.pos.getY() + (source.large ? 8 : 2) || !level.getBlockState(feet).is(OlympusBlocks.TIME_GATE.get())) {
            return false;
        }
        ServerLevel destination;
        BlockPos target;
        if (leaving) {
            destination = portal == null ? server.overworld() : portal.level;
            target = portal == null ? null : find(destination, portal.pos, false);
            if (target == null) {
                destination = server.overworld();
                target = find(destination, spawn(destination), false);
            }
        } else {
            destination = server.getLevel(TartarosWorld.KEY);
            if (destination == null) return false;
            TartarosWorld.ensureArrival(destination);
            target = ensureExit(destination) ? find(destination, ARRIVAL, false) : null;
        }
        if (target == null) {
            player.setPortalCooldown(20);
            player.sendSystemMessage(Component.translatable("ascent.gate.failed"), true);
            return false;
        }
        return move(player, destination, target);
    }

    private static boolean move(ServerPlayer player, ServerLevel level, BlockPos target) {
        level.getChunkAt(target);
        if (!player.teleportTo(level, target.getX() + 0.5, target.getY(), target.getZ() + 0.5,
                Set.of(), level.dimension() == TartarosWorld.KEY ? 180 : player.getYRot(), 0, false)) return false;
        player.setPortalCooldown(OlympusConfig.INSTANCE.gateCooldownTicks.get());
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        return true;
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()) return;
        var level = player.level();
        var pos = player.blockPosition();
        if (level.dimension() == TartarosWorld.KEY) {
            if (player.tickCount % 20 == 0 && pos.closerThan(new BlockPos(0, 96, -192), 50)) {
                TartarosTerrain.ensureChains(level);
            }
            if (player.getY() < 4 && !player.isPassenger()) {
                var last = BlockPos.of(player.getPersistentData().getLongOr(LEDGE, ARRIVAL.asLong()));
                var safe = find(level, last, false);
                if (safe == null) safe = find(level, ARRIVAL, false);
                if (safe != null && move(player, level, safe)) {
                    player.hurtServer(level, player.damageSources().fall(), OlympusConfig.INSTANCE.abyssDamage.get());
                }
                return;
            }
            if (player.onGround() && player.tickCount % 5 == 0 && pos.getY() > 8 && safeColumn(level, pos, 2)) {
                var floor = level.getBlockState(pos.below());
                if (!floor.is(OlympusBlocks.TIME_BRIDGE.get()) && !floor.is(OlympusBlocks.TIME_BRIDGE_CRACKED.get())) {
                    player.getPersistentData().putLong(LEDGE, pos.asLong());
                }
            }
            if (player.tickCount % 60 == 0 && EXIT.closerToCenterThan(player.position(), 10)) {
                ensureExit(level);
                player.sendSystemMessage(Component.translatable("ascent.gate.return"), true);
            }
        }
        if (level.getBlockState(pos).is(OlympusBlocks.TIME_GATE.get())) travel(player);
    }
}
