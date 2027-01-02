package dev.xylonity.olympus.registry;

import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.common.ascent.God;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class OlympusCreativeModeTabs {

    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Olympus.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> OLYMPUS = CREATIVE_MODE_TABS.register("olympus",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("creativetab.olympus.title"))
                    .icon(() -> new ItemStack(OlympusItems.HELMET_OF_HADES.get()))
                    .displayItems((_, output) -> {
                        for (var god : God.values()) {
                            for (var relic : god.relics) {
                                output.accept(relic.get());
                            }
                        }
                        for (var god : God.values()) {
                            for (int chapter = 6; chapter <= 9; chapter++) output.accept(god.armor(chapter));
                        }
                        output.accept(OlympusItems.APHRODITE_LYRE.get());
                        output.accept(OlympusItems.ICARUS_WINGS.get());
                        output.accept(OlympusItems.MINOTAUR_HORN.get());
                        output.accept(OlympusItems.MINOTAUR_SPAWN_EGG.get());
                        output.accept(OlympusItems.CURSED_HOPLITE_SPAWN_EGG.get());
                        output.accept(OlympusItems.HOPLITE_CAPTAIN_SPAWN_EGG.get());
                        output.accept(OlympusItems.HYDRA_SPAWN_EGG.get());
                        output.accept(OlympusItems.SIREN_SPAWN_EGG.get());
                        output.accept(OlympusItems.HYDRA_FANG.get());
                        output.accept(OlympusItems.AEGIS_SHIELD.get());
                        output.accept(OlympusItems.MEDUSA_SPAWN_EGG.get());
                        output.accept(OlympusItems.MEDUSA_HEAD.get());
                        output.accept(OlympusItems.GORGON_SCALE.get());
                        output.accept(OlympusItems.PEGASUS_SPAWN_EGG.get());
                        output.accept(OlympusItems.BOW_OF_ARTEMIS.get());
                        output.accept(OlympusItems.HERMES_SANDALS.get());
                        output.accept(OlympusItems.INSTRUMENTS_OF_HEPHAESTUS.get());
                        output.accept(OlympusItems.PERSEPHONE_CUP.get());
                        output.accept(OlympusItems.POPPY_OF_DEMETER.get());
                        output.accept(OlympusItems.HARPY_SPAWN_EGG.get());
                        output.accept(OlympusItems.ELITE_HARPY_SPAWN_EGG.get());
                        output.accept(OlympusItems.PARTHENON_KEY.get());
                        output.accept(OlympusItems.DUNGEON_KEY.get());
                        output.accept(OlympusItems.PARTHENON_SPAWNER.get());
                        output.accept(OlympusItems.LOCKED_CHEST.get());
                        output.accept(OlympusItems.LIMESTONE.get());
                        output.accept(OlympusItems.BRONZE_PLATE.get());
                        output.accept(OlympusItems.SALTSTONE.get());
                        output.accept(OlympusItems.PRISON_STONE.get());
                        output.accept(OlympusItems.ASH_BRICKS.get());
                        output.accept(OlympusItems.PENTELIC_MARBLE.get());
                        output.accept(OlympusItems.PENTELIC_MARBLE_STAIRS.get());
                        output.accept(OlympusItems.PENTELIC_MARBLE_SLAB.get());
                        output.accept(OlympusItems.PENTELIC_MARBLE_WALL.get());
                        output.accept(OlympusItems.POLISHED_PENTELIC_MARBLE.get());
                        output.accept(OlympusItems.POLISHED_PENTELIC_MARBLE_STAIRS.get());
                        output.accept(OlympusItems.POLISHED_PENTELIC_MARBLE_SLAB.get());
                        output.accept(OlympusItems.PENTELIC_MARBLE_BRICK.get());
                        output.accept(OlympusItems.PENTELIC_MARBLE_BRICK_STAIRS.get());
                        output.accept(OlympusItems.PENTELIC_MARBLE_BRICK_SLAB.get());
                        output.accept(OlympusItems.PENTELIC_MARBLE_BRICK_WALL.get());
                        output.accept(OlympusItems.CRACKED_PENTELIC_MARBLE_BRICK.get());
                        output.accept(OlympusItems.PENTELIC_MARBLE_COLUMN.get());
                        output.accept(OlympusItems.PARTHENON_TERRACOTTA_TILES.get());
                        output.accept(OlympusItems.PARTHENON_TERRACOTTA_TILE_STAIRS.get());
                        output.accept(OlympusItems.PARTHENON_TERRACOTTA_TILE_SLAB.get());
                        output.accept(OlympusItems.CLIMBING_ROSE.get());
                        output.accept(OlympusItems.AIR_CLOUD_BLOCK.get());
                    })
                    .build()
    );

}
