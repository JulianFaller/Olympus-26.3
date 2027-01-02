package dev.xylonity.olympus.common.event;

import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.common.entity.SirenEntity;
import dev.xylonity.olympus.registry.OlympusEntities;
import dev.xylonity.olympus.registry.OlympusBlocks;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import dev.xylonity.olympus.registry.OlympusAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.List;

@EventBusSubscriber(modid = Olympus.MOD_ID)
public final class BossReturns extends SavedData {
    public static final long DELAY = 10 * 24000L;
    public static final long PARTHENON_DELAY = 3 * 24000L;
    public static final SavedDataType<BossReturns> TYPE = new SavedDataType<>(Olympus.of("boss_returns"),
            () -> new BossReturns(new CompoundTag()), CompoundTag.CODEC.xmap(BossReturns::new, data -> data.pending.copy()));
    private final CompoundTag pending;

    private BossReturns(CompoundTag pending) {
        this.pending = pending;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void defeated(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel level)
                || mob.getSpawnType() != EntitySpawnReason.STRUCTURE || mob.getPersistentData().contains(DungeonLoot.SPAWNER)) return;
        String structure = mob instanceof SirenEntity ? "sunken_temple" : BossArenas.structure(mob);
        if (structure == null) return;
        var pos = mob.hasHome() ? mob.getHomePosition() : mob.blockPosition();
        var type = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getValue(Olympus.of(structure));
        if (type == null) return;
        var start = level.structureManager().getStructureAt(pos, type);
        if (!start.isValid()) return;
        String key = level.dimension().identifier() + "/" + Olympus.of(structure) + "/" + start.getChunkPos().pack();
        var data = level.getDataStorage().computeIfAbsent(TYPE);
        DungeonLoot.recordHit(level, mob, event.getSource().getEntity());
        mob.getPersistentData().putString(DungeonLoot.DROP_SITE, key);
        var entry = new CompoundTag();
        if (mob instanceof SirenEntity) {
            var first = data.pending.getCompoundOrEmpty(key);
            if (!first.contains("siren")) {
                first.putLong("siren", pos.asLong());
                data.pending.put(key, first);
                data.setDirty();
                return;
            }
            if (first.contains("ready")) return;
            entry.putLong("siren", first.getLongOr("siren", 0));
        }
        // Older labyrinths had no chests. Fill only the two empty alcoves in the rotated boss room.
        if (structure.equals("minotaur_labyrinth") && !start.getPieces().isEmpty()
                && start.getPieces().getFirst() instanceof PoolElementStructurePiece piece) {
            for (int x : List.of(34, 42)) {
                var chest = piece.getPosition().offset(new BlockPos(x, 1, 42).rotate(piece.getRotation()));
                if (level.hasChunkAt(chest) && level.isEmptyBlock(chest) && level.isEmptyBlock(chest.above())) {
                    level.setBlockAndUpdate(chest, OlympusBlocks.LOCKED_CHEST.get().defaultBlockState().rotate(piece.getRotation()));
                }
            }
        }
        DungeonLoot.won(level, new DungeonLoot.Site(key, structure, start.getBoundingBox()));
        entry.putString("boss", BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString());
        entry.putLong("home", pos.asLong());
        entry.putLong("ready", level.getOverworldClockTime() + DELAY);
        data.pending.put(key, entry);
        data.setDirty();
    }

    public static void wavesCleared(ServerLevel level, BlockPos pos, String dungeon, long remaining) {
        var data = level.getDataStorage().computeIfAbsent(TYPE);
        var entry = new CompoundTag();
        var id = Olympus.of(dungeon);
        var type = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getValue(id);
        if (type != null) {
            var start = level.structureManager().getStructureAt(pos, type);
            if (start.isValid()) {
                entry.putString("discovery", level.dimension().identifier() + "/" + id + "/" + start.getChunkPos().pack());
            }
        }
        entry.putBoolean("temple", true);
        entry.putString("dungeon", dungeon);
        entry.putLong("home", pos.asLong());
        entry.putLong("ready", level.getOverworldClockTime() + Math.clamp(remaining, 0L, delay(entry)));
        data.pending.put(waveKey(pos, dungeon), entry);
        data.setDirty();
    }

    private static String waveKey(BlockPos pos, String dungeon) {
        // Keep the key used by existing Parthenon saves.
        return (dungeon.equals("celestial_parthenon") ? "parthenon/" : "wave/") + pos.asLong();
    }

    public static boolean wavesReady(ServerLevel level, BlockPos pos, String dungeon) {
        var data = level.getDataStorage().computeIfAbsent(TYPE);
        String key = waveKey(pos, dungeon);
        if (!data.pending.contains(key)) return true;
        var entry = data.pending.getCompoundOrEmpty(key);
        long now = level.getOverworldClockTime();
        if (now < data.readyTime(entry, now)) return false;
        if (entry.contains("discovery")) DungeonLoot.reset(level, entry.getStringOr("discovery", ""));
        data.pending.remove(key);
        data.setDirty();
        return true;
    }

    public static void clearWave(ServerLevel level, BlockPos pos, String dungeon) {
        var data = level.getDataStorage().computeIfAbsent(TYPE);
        String key = waveKey(pos, dungeon);
        if (data.pending.contains(key)) {
            data.pending.remove(key);
            data.setDirty();
        }
    }

    static void reset(ServerLevel level, String site, net.minecraft.world.level.levelgen.structure.BoundingBox bounds) {
        var data = level.getDataStorage().computeIfAbsent(TYPE);
        data.pending.remove(site);
        for (String key : List.copyOf(data.pending.keySet())) {
            var entry = data.pending.getCompoundOrEmpty(key);
            if (entry.contains("temple") && (site.equals(entry.getStringOr("discovery", ""))
                    || bounds.isInside(BlockPos.of(entry.getLongOr("home", 0))))) data.pending.remove(key);
        }
        data.setDirty();
    }

    private static long delay(CompoundTag entry) {
        return entry.contains("temple") && entry.getStringOr("dungeon", "celestial_parthenon").equals("celestial_parthenon")
                ? PARTHENON_DELAY : DELAY;
    }

    private long readyTime(CompoundTag entry, long now) {
        long ready = entry.getLongOr("ready", 0);
        long delay = delay(entry);
        if (ready - now > delay) {
            ready = now + delay;
            entry.putLong("ready", ready);
            setDirty();
        }
        return ready;
    }

    private static String unknownKey(String id) {
        long hash = 0xcbf29ce484222325L;
        for (int i = 0; i < id.length(); i++) {
            hash = (hash ^ id.charAt(i)) * 0x100000001b3L;
        }
        return "unknown/" + Long.toHexString(hash);
    }

    public static int forget(ServerPlayer player, String site) {
        var seen = player.getData(OlympusAttachments.DISCOVERIES);
        var hidden = seen.getCompoundOrEmpty("hidden");
        if (site.startsWith("unknown/")) {
            var data = player.level().getDataStorage().computeIfAbsent(TYPE);
            boolean matched = false;
            for (String key : data.pending.keySet()) {
                var pending = data.pending.getCompoundOrEmpty(key);
                if (!pending.contains("ready")) continue;
                String id = pending.getStringOr("discovery", key);
                if (unknownKey(id).equals(site)) {
                    hidden.putBoolean(id, true);
                    hidden.putBoolean(key, true);
                    matched = true;
                }
            }
            if (!matched) return 0;
            seen.put("hidden", hidden);
            return 1;
        }
        if (!seen.contains(site)) return 0;
        seen.remove(site);
        hidden.putBoolean(site, true);
        seen.put("hidden", hidden);
        return 1;
    }

    public static CompoundTag journal(ServerPlayer player) {
        var result = new CompoundTag();
        var seen = player.getData(OlympusAttachments.DISCOVERIES);
        var hidden = seen.getCompoundOrEmpty("hidden");
        var level = player.level();
        var data = level.getDataStorage().computeIfAbsent(TYPE);
        long now = level.getOverworldClockTime();
        String prefix = level.dimension().identifier() + "/" + Olympus.MOD_ID + ":";
        // Discoveries outlive the respawn queue, including after a dungeon reset.
        for (String id : seen.keySet()) {
            if (!id.startsWith(prefix)) continue;
            int split = id.lastIndexOf('/');
            if (split <= prefix.length()) continue;
            String name = id.substring(prefix.length(), split);
            var entry = new CompoundTag();
            entry.putString("dungeon", name);
            if (seen.get(id) instanceof LongTag center) {
                entry.putLong("home", center.value());
            } else {
                // Older saves recorded only a flag and the structure's origin chunk.
                try {
                    var chunk = ChunkPos.unpack(Long.parseLong(id.substring(split + 1)));
                    entry.putLong("home", chunk.getMiddleBlockPosition(0).asLong());
                    entry.putBoolean("approximate", true);
                } catch (NumberFormatException ignored) {
                    continue;
                }
            }
            if (DungeonLoot.DUNGEONS.contains(name)) entry.putLong("ready", 0L);
            else LandmarkRewards.journal(player, name, id, entry);
            result.put(id, entry);
        }
        for (String key : data.pending.keySet()) {
            var pending = data.pending.getCompoundOrEmpty(key);
            if (!pending.contains("ready")) continue;
            long ready = data.readyTime(pending, now);
            String id = pending.getStringOr("discovery", key);
            if (result.contains(id)) {
                var entry = result.getCompoundOrEmpty(id);
                entry.putLong("ready", ready);
                if (entry.contains("approximate") && pending.contains("home")) {
                    entry.putLong("home", pending.getLongOr("home", 0));
                    entry.remove("approximate");
                }
            } else if (ready > now && !hidden.contains(id) && !hidden.contains(key)) {
                // Never send an undiscovered site's packed position or its saved key.
                if (!pending.contains("temple") && (!key.startsWith(prefix) || key.lastIndexOf('/') <= prefix.length())) continue;
                var summary = new CompoundTag();
                String name = pending.contains("temple") ? pending.getStringOr("dungeon", "celestial_parthenon")
                        : key.substring(prefix.length(), key.lastIndexOf('/'));
                summary.putString("dungeon", name);
                summary.putLong("ready", ready);
                result.put(unknownKey(id), summary);
            }
        }
        return result;
    }

    @SubscribeEvent
    public static void tick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % 100 != 0) return;
        level.getDataStorage().computeIfAbsent(TYPE).process(level, level.getOverworldClockTime());
    }

    public void process(ServerLevel level, long now) {
        for (String key : List.copyOf(pending.keySet())) {
            var entry = pending.getCompoundOrEmpty(key);
            if (!entry.contains("ready") || now < readyTime(entry, now)) continue;
            if (entry.contains("temple")) {
                if (entry.contains("discovery")) DungeonLoot.reset(level, entry.getStringOr("discovery", ""));
                pending.remove(key);
                setDirty();
                continue;
            }
            if (level.getDifficulty() == Difficulty.PEACEFUL) continue;
            var home = BlockPos.of(entry.getLongOr("home", 0));
            if (!level.hasChunkAt(home) || !level.isPositionEntityTicking(home)) continue;
            if (entry.contains("siren")) {
                if (returnSirens(level, home, BlockPos.of(entry.getLongOr("siren", 0)))) {
                    DungeonLoot.reset(level, key);
                    pending.remove(key);
                    setDirty();
                }
                continue;
            }
            var type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(entry.getStringOr("boss", "")));
            if (type == null) continue;
            var bounds = type.getDimensions().makeBoundingBox(Vec3.atBottomCenterOf(home));
            if (!level.hasChunksAt(BlockPos.containing(bounds.minX, bounds.minY, bounds.minZ),
                    BlockPos.containing(bounds.maxX, bounds.maxY, bounds.maxZ))
                    || level.getBlockState(home.below()).getCollisionShape(level, home.below()).isEmpty()
                    || !level.noCollision(bounds) || level.containsAnyLiquid(bounds)
                    || !level.getEntities(null, bounds).isEmpty()
                    || !level.getEntitiesOfClass(Mob.class, bounds.inflate(32, 16, 32),
                            mob -> mob.isAlive() && mob.getType() == type).isEmpty()) continue;
            if (!(type.create(level, null, home, EntitySpawnReason.STRUCTURE, false, false) instanceof Mob boss)
                    || BossArenas.structure(boss) == null) continue;
            var bossBounds = boss.getBoundingBox();
            if (!level.getBlockState(home.below()).entityCanStandOn(level, home.below(), boss)
                    || !level.noCollision(boss, bossBounds) || level.containsAnyLiquid(bossBounds)
                    || !level.getEntities(boss, bossBounds).isEmpty()) continue;
            if (level.addFreshEntity(boss)) {
                DungeonLoot.reset(level, key);
                pending.remove(key);
                setDirty();
            }
        }
    }

    private static boolean returnSirens(ServerLevel level, BlockPos home, BlockPos other) {
        var type = OlympusEntities.SIREN.get();
        for (var pos : List.of(home, other)) {
            if (!level.hasChunkAt(pos) || !level.isPositionEntityTicking(pos) || !level.isWaterAt(pos)) return false;
            var bounds = type.getDimensions().makeBoundingBox(Vec3.atBottomCenterOf(pos));
            if (!level.noCollision(bounds) || !level.getEntities(null, bounds).isEmpty()) return false;
        }
        var a = type.create(level, null, home, EntitySpawnReason.STRUCTURE, false, false);
        var b = type.create(level, null, other, EntitySpawnReason.STRUCTURE, false, false);
        if (a == null || b == null || !level.addFreshEntity(a)) return false;
        if (level.addFreshEntity(b)) return true;
        a.discard();
        return false;
    }
}
