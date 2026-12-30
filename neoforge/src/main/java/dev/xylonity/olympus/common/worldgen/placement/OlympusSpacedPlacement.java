package dev.xylonity.olympus.common.worldgen.placement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.xylonity.olympus.mixins.ChunkGeneratorStructureStateAccessor;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeResolver;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;

public final class OlympusSpacedPlacement extends RandomSpreadStructurePlacement {

    public static final int DEFAULT_MIN_DISTANCE_BLOCKS = 300;

    @SuppressWarnings("unchecked")
    public static final MapCodec<RandomSpreadStructurePlacement> CODEC =
            (MapCodec<RandomSpreadStructurePlacement>) (MapCodec<?>) RecordCodecBuilder.<OlympusSpacedPlacement>mapCodec(
                    i -> placementCodec(i)
                            .and(i.group(
                                    Codec.intRange(0, 4096).fieldOf("spacing").forGetter(RandomSpreadStructurePlacement::spacing),
                                    Codec.intRange(0, 4096).fieldOf("separation").forGetter(RandomSpreadStructurePlacement::separation),
                                    RandomSpreadType.CODEC.optionalFieldOf("spread_type", RandomSpreadType.LINEAR).forGetter(RandomSpreadStructurePlacement::spreadType),
                                    Codec.intRange(0, 4096).optionalFieldOf("min_distance_blocks", DEFAULT_MIN_DISTANCE_BLOCKS).forGetter(OlympusSpacedPlacement::minDistanceBlocks),
                                    Codec.INT.optionalFieldOf("priority", 0).forGetter(OlympusSpacedPlacement::priority)
                            ))
                            .apply(i, OlympusSpacedPlacement::new)
            ).validate(OlympusSpacedPlacement::validateSpacing);

    private final int minDistanceBlocks;
    private final int priority;

    private static DataResult<OlympusSpacedPlacement> validateSpacing(final OlympusSpacedPlacement placement) {
        return placement.spacing() <= placement.separation()
                ? DataResult.error(() -> "Spacing has to be larger than separation")
                : DataResult.success(placement);
    }

    public OlympusSpacedPlacement(
            final Vec3i locateOffset,
            final FrequencyReductionMethod frequencyReductionMethod,
            final float frequency,
            final int salt,
            final Optional<ExclusionZone> exclusionZone,
            final int spacing,
            final int separation,
            final RandomSpreadType spreadType,
            final int minDistanceBlocks,
            final int priority) {
        super(locateOffset, frequencyReductionMethod, frequency, salt, exclusionZone, spacing, separation, spreadType);
        this.minDistanceBlocks = minDistanceBlocks;
        this.priority = priority;
    }

    public int minDistanceBlocks() {
        return this.minDistanceBlocks;
    }

    public int priority() {
        return this.priority;
    }

    @Override
    public boolean isStructureChunk(final ChunkGeneratorStructureState state, final int sourceX, final int sourceZ) {
        if (!super.isStructureChunk(state, sourceX, sourceZ)) {
            return false;
        }
        if (this.minDistanceBlocks <= 0) {
            return true;
        }

        final BiomeSource biomeSource = ((ChunkGeneratorStructureStateAccessor) state).olympus$getBiomeSource();
        final long seed = state.getLevelSeed();
        BiomeResolver resolver = null;

        for (final Holder<StructureSet> otherSetHolder : state.possibleStructureSets()) {
            final StructureSet otherSet = otherSetHolder.value();
            if (!(otherSet.placement() instanceof OlympusSpacedPlacement other) || other == this) {
                continue;
            }
            if (other.priority < this.priority || (other.priority == this.priority && other.salt() <= this.salt())) {
                continue;
            }

            final int minDist = Math.max(this.minDistanceBlocks, other.minDistanceBlocks);
            final long minDistSq = (long) minDist * minDist;
            final int chunkRadius = Math.floorDiv(minDist + 15, 16);
            final int otherSpacing = other.spacing();

            final int minGridX = Math.floorDiv(sourceX - chunkRadius, otherSpacing);
            final int maxGridX = Math.floorDiv(sourceX + chunkRadius, otherSpacing);
            final int minGridZ = Math.floorDiv(sourceZ - chunkRadius, otherSpacing);
            final int maxGridZ = Math.floorDiv(sourceZ + chunkRadius, otherSpacing);

            for (int gx = minGridX; gx <= maxGridX; gx++) {
                for (int gz = minGridZ; gz <= maxGridZ; gz++) {
                    final ChunkPos candidate = other.getPotentialStructureChunk(seed, gx * otherSpacing, gz * otherSpacing);
                    final long dx = (long) (candidate.x() - sourceX) * 16L;
                    final long dz = (long) (candidate.z() - sourceZ) * 16L;
                    if (dx * dx + dz * dz >= minDistSq) {
                        continue;
                    }
                    if (!other.isStructureChunk(state, candidate.x(), candidate.z())) {
                        continue;
                    }
                    if (resolver == null) {
                        resolver = biomeSource.createCachingResolver(state.randomState());
                    }
                    if (hasMatchingBiome(otherSet, resolver, candidate)) {
                        return false;
                    }
                }
            }
        }

        return true;
    }

    private static boolean hasMatchingBiome(
            final StructureSet set,
            final BiomeResolver resolver,
            final ChunkPos pos) {
        final int qx = QuartPos.fromSection(pos.x()) + 2;
        final int qz = QuartPos.fromSection(pos.z()) + 2;
        final Holder<Biome> surfaceBiome = resolver.getNoiseBiome(qx, QuartPos.fromBlock(64), qz);
        final Holder<Biome> highBiome = resolver.getNoiseBiome(qx, QuartPos.fromBlock(112), qz);
        for (final StructureSet.StructureSelectionEntry entry : set.structures()) {
            final HolderSet<Biome> biomes = entry.structure().value().biomes();
            if (biomes.contains(surfaceBiome) || biomes.contains(highBiome)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public MapCodec<RandomSpreadStructurePlacement> codec() {
        return CODEC;
    }

}
