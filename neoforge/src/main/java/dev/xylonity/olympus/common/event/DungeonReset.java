package dev.xylonity.olympus.common.event;

import com.mojang.serialization.MapCodec;
import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.common.entity.CursedHopliteEntity;
import dev.xylonity.olympus.common.entity.SirenEntity;
import dev.xylonity.olympus.registry.OlympusBlocks;
import dev.xylonity.olympus.registry.OlympusStructureTypes;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@EventBusSubscriber(modid = Olympus.MOD_ID)
public final class DungeonReset {
    private static @Nullable DungeonReset job;
    private final CommandSourceStack source;
    private final CompletableFuture<DungeonIndex.Result> scan;
    private volatile boolean cancelled;
    private volatile DungeonIndex.Progress progress = new DungeonIndex.Progress(0, 0);
    private int reportTicks;
    private int lastReported = -1;
    private DungeonIndex.Result plan;
    private boolean running;
    private int expires;
    private int cursor;
    private int restored;
    private int waitTicks;
    private DungeonIndex.Site loading;

    private DungeonReset(CommandSourceStack source) {
        this.source = source;
        scan = DungeonIndex.scan(source.getServer().getAllLevels(), () -> cancelled, update -> progress = update);
    }

    private static void message(CommandSourceStack source, String key, Object... args) {
        source.sendSuccess(() -> Component.translatable("olympus.reset." + key, args), false);
    }

    public static int preview(CommandSourceStack source) {
        if (job != null) {
            message(source, "busy");
            return 0;
        }
        var server = source.getServer();
        for (var level : server.getAllLevels()) {
            if (level.noSave) {
                message(source, "nosave");
                return 0;
            }
        }
        message(source, "scanning");
        // Include recently generated chunks that have not yet reached the region files.
        server.saveEverything(true, true, false);
        job = new DungeonReset(source);
        return 1;
    }

    private static boolean sameEntity(@Nullable Entity a, @Nullable Entity b) {
        return a != null && b != null ? a.getUUID().equals(b.getUUID()) : a == b;
    }

    public static int confirm(CommandSourceStack source) {
        if (job == null || job.plan == null || job.running || source.getServer() != job.source.getServer()
                || !sameEntity(source.getEntity(), job.source.getEntity()) || !source.getTextName().equals(job.source.getTextName())) {
            message(source, "preview");
            return 0;
        }
        job.running = true;
        job.reportTicks = 0;
        job.lastReported = -1;
        message(source, "started", job.plan.sites().size());
        return 1;
    }

    public static int cancel(CommandSourceStack source) {
        if (job == null) return 0;
        message(source, "cancel", job.restored);
        job.stop();
        return 1;
    }

    private void stop() {
        cancelled = true;
        release();
        job = null;
    }

    private void release() {
        if (loading == null) return;
        var chunks = loading.level().getChunkSource();
        loading.box().intersectingChunks().forEach(pos ->
                chunks.removeTicketWithRadius(OlympusStructureTypes.DUNGEON_RESET.get(), pos, 0));
        loading = null;
    }

    @SubscribeEvent
    public static void stopping(ServerStoppingEvent event) {
        if (job != null && job.source.getServer() == event.getServer()) job.stop();
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        var current = job;
        if (current == null || current.source.getServer() != event.getServer()) return;
        try {
            current.advance();
        } catch (RuntimeException error) {
            Olympus.LOGGER.error("Dungeon reset stopped at {}", current.loading, error);
            message(current.source, "failed", current.restored);
            current.stop();
        }
    }

    private void report(String key, int completed, int total) {
        if (reportTicks > 0) reportTicks--;
        if (reportTicks > 0 || completed >= total || completed == lastReported) return;
        message(source, key, completed, total, 100L * completed / total);
        lastReported = completed;
        reportTicks = 100;
    }

    private void advance() {
        if (!scan.isDone()) {
            var snapshot = progress;
            report("scan_progress", snapshot.scanned(), snapshot.total());
            return;
        }
        if (plan == null) {
            plan = scan.join();
            message(source, "found", progress.total(), plan.sites().size(), plan.incomplete());
            if (plan.sites().isEmpty()) stop();
            else {
                expires = 6000;
                message(source, "warning");
            }
            return;
        }
        if (!running) {
            if (--expires <= 0) stop();
            return;
        }
        if (cursor >= plan.sites().size()) {
            message(source, "done", restored, cursor - restored + plan.incomplete());
            stop();
            return;
        }
        report("restore_progress", cursor, plan.sites().size());
        if (loading == null) {
            loading = plan.sites().get(cursor);
            var chunks = loading.level().getChunkSource();
            loading.box().intersectingChunks().forEach(pos ->
                    chunks.addTicketWithRadius(OlympusStructureTypes.DUNGEON_RESET.get(), pos, 0));
            waitTicks = 600;
            return;
        }
        var level = loading.level();
        boolean ready = loading.box().intersectingChunks().allMatch(pos ->
                level.getChunkSource().getChunkNow(pos.x(), pos.z()) != null && level.areEntitiesLoaded(pos.pack()));
        if (!ready && --waitTicks > 0) return;
        if (ready && restore(loading)) restored++;
        else {
            var center = loading.box().getCenter();
            message(source, "skipped", loading.name(), level.dimension().identifier().toString(), center.getX(), center.getZ());
        }
        release();
        cursor++;
    }

    /** Recheck the live start and its exact original template before changing anything. */
    private static boolean restore(DungeonIndex.Site site) {
        var level = site.level();
        var box = site.box();
        var origin = site.origin();
        var name = site.name();
        if (!DungeonLoot.DUNGEONS.contains(name) || level.isOutsideBuildHeight(box.minY())
                || level.isOutsideBuildHeight(box.maxY()) || level.players().stream().anyMatch(p -> !p.isSpectator()
                && AABB.of(box).intersects(p.getBoundingBox()))) return false;
        var type = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getValue(Olympus.of(name));
        var chunk = level.getChunkSource().getChunkNow(origin.x(), origin.z());
        if (type == null || chunk == null) return false;
        var start = chunk.getStartForStructure(type);
        if (start == null || !start.getChunkPos().equals(origin) || start.getPieces().size() != 1
                || !(start.getPieces().getFirst() instanceof PoolElementStructurePiece piece)
                || !box.equals(piece.getBoundingBox())) return false;
        var tag = piece.createTag(StructurePieceSerializationContext.fromLevel(level));
        String location = tag.getCompoundOrEmpty("pool_element").getStringOr("location", "");
        if (!DungeonIndex.matches(name, tag)) return false;
        var template = level.getStructureTemplateManager().get(Identifier.parse(location)).orElse(null);
        var settings = new StructurePlaceSettings().setRotation(piece.getRotation()).setBoundingBox(box)
                .setKnownShape(true).setIgnoreEntities(false).setFinalizeEntities(true)
                .setLiquidSettings(name.equals("sunken_temple") ? LiquidSettings.APPLY_WATERLOGGING : LiquidSettings.IGNORE_WATERLOGGING);
        if (template == null || !box.equals(template.getBoundingBox(settings, piece.getPosition()))) return false;

        var old = new ArrayList<Entity>();
        for (var entity : level.getAllEntities()) {
            if (entity instanceof Mob mob && belongsTo(mob, name, box)) old.add(mob);
        }
        // Sparse templates, especially the labyrinth, leave the terrain above the rooms alone.
        var drops = new HashMap<BlockPos, List<Entity>>();
        for (var drop : level.getEntities((Entity) null, AABB.of(box), e -> e instanceof ItemEntity || e instanceof ExperienceOrb)) {
            drops.computeIfAbsent(drop.blockPosition(), ignored -> new ArrayList<>()).add(drop);
        }
        if (!drops.isEmpty()) settings.addProcessor(new StructureProcessor() {
            @Override
            public MapCodec<? extends StructureProcessor> codec() {
                throw new UnsupportedOperationException("Runtime only");
            }

            @Override
            public StructureBlockInfo processBlock(LevelReader world, BlockPos target, BlockPos reference, BlockPos relative,
                                                   StructureBlockInfo info, StructurePlaceSettings settings) {
                var items = drops.remove(info.pos());
                if (items != null) old.addAll(items);
                return info;
            }
        });
        // An unchanged spawner block would otherwise retain its wave UUIDs and cooldown.
        for (var spawner : template.filterBlocks(piece.getPosition(), settings, OlympusBlocks.PARTHENON_SPAWNER.get())) {
            level.setBlock(spawner.pos(), Blocks.AIR.defaultBlockState(), Block.UPDATE_SKIP_ALL_SIDEEFFECTS);
        }
        if (!template.placeInWorld(level, piece.getPosition(), box.getCenter(), settings, level.getRandom(),
                Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS)) return false;
        old.forEach(Entity::discard);
        BossReturns.reset(level, site.id(), box);
        DungeonLoot.reset(level, site.id());
        return true;
    }

    private static boolean belongsTo(Mob mob, String name, BoundingBox box) {
        if (mob.getPersistentData().contains(DungeonLoot.SPAWNER)) {
            return box.isInside(BlockPos.of(mob.getPersistentData().getLongOr(DungeonLoot.SPAWNER, 0)));
        }
        if (mob.getSpawnType() != EntitySpawnReason.STRUCTURE
                || !box.isInside(mob.hasHome() ? mob.getHomePosition() : mob.blockPosition())) return false;
        return name.equals(BossArenas.structure(mob)) || (name.equals("sunken_temple") && mob instanceof SirenEntity)
                || (name.equals("spartan_barracks") && mob instanceof CursedHopliteEntity);
    }
}
