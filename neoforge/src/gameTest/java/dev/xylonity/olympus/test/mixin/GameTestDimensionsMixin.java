package dev.xylonity.olympus.test.mixin;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.server.WorldLoader;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.WorldDimensions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The vanilla test runner deliberately passes an empty stem registry. Keep its flat
 * test world, but include data-pack dimensions just like a dedicated server. */
@Mixin(GameTestServer.class)
abstract class GameTestDimensionsMixin {
    @Redirect(method = "lambda$create$1", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/WorldDimensions;bake(Lnet/minecraft/core/Registry;)Lnet/minecraft/world/level/levelgen/WorldDimensions$Complete;"), require = 1)
    private static WorldDimensions.Complete olympus$loadDimensions(WorldDimensions preset,
            Registry<LevelStem> ignored, LevelSettings settings, WorldLoader.DataLoadContext context) {
        return preset.bake(context.datapackDimensions().lookupOrThrow(Registries.LEVEL_STEM));
    }
}
