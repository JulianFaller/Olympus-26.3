package dev.xylonity.olympus.common.tartaros;

import com.mojang.serialization.MapCodec;
import dev.xylonity.olympus.Olympus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Biome decoration runs once per chunk, including in worlds with structures disabled. */
public final class TartarosWorld implements Feature {
    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, Olympus.of("tartaros"));
    public static final DeferredRegister<MapCodec<? extends Feature>> FEATURE_TYPES =
            DeferredRegister.create(Registries.FEATURE_TYPE, Olympus.MOD_ID);
    private static final MapCodec<TartarosWorld> CODEC = MapCodec.unit(TartarosWorld::new);

    static {
        FEATURE_TYPES.register("tartaros", () -> CODEC);
    }

    /** Load the four chunks straddling zero before testing safe landing positions. Never rebuild them. */
    public static void ensureArrival(ServerLevel level) {
        if (level.dimension() != KEY) {
            return;
        }
        for (int x = -1; x <= 0; x++) {
            for (int z = -1; z <= 0; z++) {
                level.getChunk(x, z);
            }
        }
    }

    @Override
    public MapCodec<TartarosWorld> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        if (level.getLevel().dimension() != KEY) {
            return false;
        }
        TartarosTerrain terrain = new TartarosTerrain(level);
        int startX = origin.getX() & ~15;
        int startZ = origin.getZ() & ~15;
        for (int x = startX; x < startX + 16; x++) {
            for (int z = startZ; z < startZ + 16; z++) {
                terrain.column(x, z);
            }
        }
        return true;
    }
}
