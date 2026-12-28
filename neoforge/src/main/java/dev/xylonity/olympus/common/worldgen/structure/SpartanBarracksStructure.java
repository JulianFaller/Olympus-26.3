package dev.xylonity.olympus.common.worldgen.structure;

import com.mojang.serialization.MapCodec;
import dev.xylonity.olympus.registry.OlympusStructureTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import org.jspecify.annotations.NonNull;

import java.util.Optional;

public final class SpartanBarracksStructure extends Structure {
    public static final MapCodec<SpartanBarracksStructure> CODEC = JigsawStructure.CODEC.xmap(
            SpartanBarracksStructure::new, barracks -> barracks.layout);

    // Cover the 27 x 29 template plus an approach on every side, regardless of rotation.
    private static final int RADIUS = 15;
    private static final int SAMPLE_STEP = 5;
    private static final int MAX_HEIGHT_DELTA = 2;
    private final JigsawStructure layout;

    private SpartanBarracksStructure(JigsawStructure layout) {
        super(new StructureSettings(layout.biomes(), layout.spawnOverrides(), layout.step(), layout.terrainAdaptation()));
        this.layout = layout;
    }

    @Override
    protected @NonNull Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        return layout.findGenerationPoint(context).filter(stub -> suitableTerrain(context, stub.position()));
    }

    private static boolean suitableTerrain(GenerationContext context, BlockPos center) {
        // The pool projects its center one block below the first free surface block.
        // Query unmodified terrain, before the foundation and courtyard air replace it.
        var generator = context.chunkGenerator();
        if (center.getY() < generator.getSeaLevel()) return false;
        for (int dx = -RADIUS; dx <= RADIUS; dx += SAMPLE_STEP) {
            for (int dz = -RADIUS; dz <= RADIUS; dz += SAMPLE_STEP) {
                if (dx == 0 && dz == 0) continue;
                int surface = generator.getFirstOccupiedHeight(center.getX() + dx, center.getZ() + dz,
                        Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState());
                if (surface < generator.getSeaLevel() || Math.abs(surface - center.getY()) > MAX_HEIGHT_DELTA) {
                    return false;
                }
            }
        }
        return true;
    }

    @Override
    public @NonNull StructureType<?> type() {
        return OlympusStructureTypes.SPARTAN_BARRACKS.get();
    }
}
