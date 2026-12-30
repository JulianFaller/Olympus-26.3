package dev.xylonity.olympus.common.worldgen.structure;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.xylonity.olympus.registry.OlympusStructureTypes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import org.jspecify.annotations.NonNull;

import java.util.Optional;

public final class DryLandStructure extends Structure {
    public static final MapCodec<DryLandStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            JigsawStructure.CODEC.forGetter(structure -> structure.layout),
            Codec.intRange(0, 32).fieldOf("max_height_delta").forGetter(structure -> structure.maxHeightDelta)
    ).apply(instance, DryLandStructure::new));

    private static final int SAMPLE_STEP = 4;
    private final JigsawStructure layout;
    private final int maxHeightDelta;

    private DryLandStructure(JigsawStructure layout, int maxHeightDelta) {
        super(new StructureSettings(layout.biomes(), layout.spawnOverrides(), layout.step(), layout.terrainAdaptation()));
        this.layout = layout;
        this.maxHeightDelta = maxHeightDelta;
    }

    @Override
    protected @NonNull Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        return layout.findValidGenerationPoint(context).flatMap(stub -> {
            var center = stub.position();
            int ground = surface(context, center.getX(), center.getZ());
            if (!isDry(context, center.getX(), center.getZ(), ground)) return Optional.empty();

            // Use the actual rotated footprint. Reuse the pieces so the layout is only rolled once.
            var pieces = stub.getPiecesBuilder();
            var box = pieces.getBoundingBox();
            // Include both edges even for templates whose dimensions are not multiples of the step.
            int stepsX = Math.ceilDiv(box.maxX() - box.minX(), SAMPLE_STEP);
            int stepsZ = Math.ceilDiv(box.maxZ() - box.minZ(), SAMPLE_STEP);
            for (int i = 0; i <= stepsX; i++) {
                int x = Math.min(box.minX() + i * SAMPLE_STEP, box.maxX());
                for (int j = 0; j <= stepsZ; j++) {
                    int z = Math.min(box.minZ() + j * SAMPLE_STEP, box.maxZ());
                    if (x == center.getX() && z == center.getZ()) continue;
                    int surface = surface(context, x, z);
                    if (Math.abs(surface - ground) > maxHeightDelta || !isDry(context, x, z, surface)) {
                        return Optional.empty();
                    }
                }
            }
            return Optional.of(new GenerationStub(center, Either.right(pieces)));
        });
    }

    static int surface(GenerationContext context, int x, int z) {
        return context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG,
                context.heightAccessor(), context.randomState());
    }

    static boolean isDry(GenerationContext context, int x, int z, int surface) {
        // WORLD_SURFACE includes liquids. OCEAN_FLOOR stops at solid ground, even for inland pools.
        var generator = context.chunkGenerator();
        return surface >= generator.getSeaLevel() && surface == generator.getFirstOccupiedHeight(x, z,
                Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
    }

    @Override
    public @NonNull StructureType<?> type() {
        return OlympusStructureTypes.DRY_LAND.get();
    }
}
