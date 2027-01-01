package dev.xylonity.olympus.common.event;

import dev.xylonity.olympus.Olympus;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.resources.Identifier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.visitors.CollectFields;
import net.minecraft.nbt.visitors.FieldSelector;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.storage.ChunkScanAccess;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.LevelResource;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/** Only enumerate occupied region slots. Minecraft's storage worker owns all chunk data reads. */
final class DungeonIndex {
    private static final Pattern REGION = Pattern.compile("r\\.(-?\\d+)\\.(-?\\d+)\\.mca");

    record Site(ServerLevel level, ChunkPos origin, String name, BoundingBox box) {
        String id() {
            return level.dimension().identifier() + "/" + Olympus.of(name) + "/" + origin.pack();
        }
    }

    record Result(List<Site> sites, int incomplete) {}
    record Progress(int scanned, int total) {}

    private record Read(ChunkPos pos, CollectFields fields, CompletableFuture<Void> done) {}
    private record RegionSource(ServerLevel level, Path folder, ChunkScanAccess scanner) {}

    static CompletableFuture<Result> scan(Iterable<ServerLevel> levels, BooleanSupplier cancelled,
                                          Consumer<Progress> progress) {
        var sources = new ArrayList<RegionSource>();
        for (var level : levels) {
            var root = level.getServer().getWorldPath(LevelResource.ROOT);
            var folder = DimensionType.getStorageFolder(level.dimension(), root).resolve("region");
            sources.add(new RegionSource(level, folder, level.getChunkSource().chunkScanner()));
        }
        return CompletableFuture.supplyAsync(() -> {
            var sites = new ArrayList<Site>();
            int incomplete = 0;
            try {
                var files = new java.util.LinkedHashMap<RegionSource, List<Path>>();
                int total = 0;
                for (var source : sources) {
                    if (cancelled.getAsBoolean()) break;
                    if (Files.notExists(source.folder)) continue;
                    var paths = new ArrayList<Path>();
                    try (var regions = Files.newDirectoryStream(source.folder, "r.*.*.mca")) {
                        for (var file : regions) {
                            if (cancelled.getAsBoolean()) break;
                            if (REGION.matcher(file.getFileName().toString()).matches()) paths.add(file);
                        }
                    }
                    files.put(source, paths);
                    total += paths.size();
                }
                int scanned = 0;
                progress.accept(new Progress(0, total));
                for (var entry : files.entrySet()) {
                    if (cancelled.getAsBoolean()) break;
                    var index = new DungeonIndex();
                    for (var file : entry.getValue()) {
                        if (cancelled.getAsBoolean()) break;
                        index.region(entry.getKey(), file, cancelled);
                        progress.accept(new Progress(++scanned, total));
                    }
                    for (var site : index.starts) {
                        if (site.box.intersectingChunks().allMatch(index::isGenerated)) sites.add(site);
                        else incomplete++;
                    }
                    incomplete += index.unsupported;
                }
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            return new Result(List.copyOf(sites), incomplete);
        });
    }

    // One bit per chunk avoids retaining a boxed position for the entire world.
    private final Long2ObjectOpenHashMap<BitSet> generated = new Long2ObjectOpenHashMap<>();

    private static long regionKey(ChunkPos pos) {
        return ChunkPos.pack(pos.x() >> 5, pos.z() >> 5);
    }

    private static int slot(ChunkPos pos) {
        return (pos.z() & 31) * 32 + (pos.x() & 31);
    }

    private boolean isGenerated(ChunkPos pos) {
        var bits = generated.get(regionKey(pos));
        return bits != null && bits.get(slot(pos));
    }

    private final List<Site> starts = new ArrayList<>();
    private int unsupported;

    private void region(RegionSource source, Path file, BooleanSupplier cancelled) throws IOException {
        var match = REGION.matcher(file.getFileName().toString());
        if (!match.matches()) return;
        int x = Integer.parseInt(match.group(1)) * 32;
        int z = Integer.parseInt(match.group(2)) * 32;
        if (Files.size(file) < 4096) return;
        // The first sector contains 32 x 32 location entries. Never open missing chunks through getChunk().
        try (var input = new DataInputStream(new BufferedInputStream(Files.newInputStream(file)))) {
            for (int row = 0; row < 32 && !cancelled.getAsBoolean(); row++) {
                var batch = new ArrayList<Read>();
                for (int col = 0; col < 32; col++) {
                    if (input.readInt() == 0) continue;
                    var pos = new ChunkPos(x + col, z + row);
                    var fields = new CollectFields(new FieldSelector(StringTag.TYPE, "Status"),
                            new FieldSelector("structures", CompoundTag.TYPE, "starts"));
                    batch.add(new Read(pos, fields, source.scanner.scanChunk(pos, fields)));
                }
                for (var read : batch) {
                    read.done.join();
                    if (read.fields.getResult() instanceof CompoundTag tag) inspect(source.level, read.pos, tag);
                }
            }
        }
    }

    static boolean matches(String name, CompoundTag piece) {
        String location = piece.getCompoundOrEmpty("pool_element").getStringOr("location", "");
        return name.equals("minotaur_labyrinth") ? location.matches("olympus:minotaur_labyrinth_[0-3]")
                : location.equals(Olympus.of(name).toString());
    }

    private void inspect(ServerLevel level, ChunkPos pos, CompoundTag tag) {
        // Structure starts also exist in protochunks where no blocks have ever been placed.
        switch (tag.getStringOr("Status", "")) {
            case "minecraft:features", "minecraft:initialize_light", "minecraft:light", "minecraft:spawn", "minecraft:full" ->
                    generated.computeIfAbsent(regionKey(pos), ignored -> new BitSet(1024)).set(slot(pos));
            default -> { return; }
        }
        var entries = tag.getCompoundOrEmpty("structures").getCompoundOrEmpty("starts");
        for (String id : entries.keySet()) {
            var identifier = Identifier.tryParse(id);
            if (identifier == null || !identifier.getNamespace().equals(Olympus.MOD_ID)
                    || !DungeonLoot.DUNGEONS.contains(identifier.getPath())) continue;
            var start = entries.getCompoundOrEmpty(id);
            if ("INVALID".equals(start.getStringOr("id", ""))) continue;
            var pieces = start.getListOrEmpty("Children");
            var box = pieces.getCompoundOrEmpty(0).read("BB", BoundingBox.CODEC).orElse(null);
            if (!id.equals(start.getStringOr("id", "")) || pieces.size() != 1 || box == null
                    || !matches(identifier.getPath(), pieces.getCompoundOrEmpty(0))
                    || box.getXSpan() > 96 || box.getZSpan() > 96 || box.getYSpan() > 96
                    || !box.intersectingChunks().anyMatch(pos::equals)) {
                unsupported++;
                continue;
            }
            starts.add(new Site(level, pos, identifier.getPath(), box));
        }
    }
}
