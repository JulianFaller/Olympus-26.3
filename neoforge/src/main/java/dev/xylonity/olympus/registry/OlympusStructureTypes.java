package dev.xylonity.olympus.registry;

import com.mojang.serialization.MapCodec;
import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.common.worldgen.placement.OlympusSpacedPlacement;
import dev.xylonity.olympus.common.worldgen.structure.CelestialParthenonStructure;
import dev.xylonity.olympus.common.worldgen.structure.DryLandStructure;
import dev.xylonity.olympus.common.worldgen.structure.SpartanBarracksStructure;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class OlympusStructureTypes {

    public static final DeferredRegister<TicketType> TICKETS = DeferredRegister.create(Registries.TICKET_TYPE, Olympus.MOD_ID);
    public static final DeferredHolder<TicketType, TicketType> DUNGEON_RESET =
            TICKETS.register("dungeon_reset", () -> new TicketType(0L, TicketType.FLAG_LOADING));

    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, Olympus.MOD_ID);

    public static final DeferredRegister<MapCodec<? extends StructurePlacement>> STRUCTURE_PLACEMENTS =
            DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, Olympus.MOD_ID);

    public static final DeferredHolder<StructureType<?>, StructureType<DryLandStructure>> DRY_LAND =
            STRUCTURE_TYPES.register("dry_land", () -> () -> DryLandStructure.CODEC);

    public static final DeferredHolder<StructureType<?>, StructureType<SpartanBarracksStructure>> SPARTAN_BARRACKS =
            STRUCTURE_TYPES.register("spartan_barracks", () -> () -> SpartanBarracksStructure.CODEC);

    public static final DeferredHolder<StructureType<?>, StructureType<CelestialParthenonStructure>> CELESTIAL_PARTHENON =
            STRUCTURE_TYPES.register("celestial_parthenon", () -> () -> CelestialParthenonStructure.CODEC);

    public static final DeferredHolder<MapCodec<? extends StructurePlacement>, MapCodec<RandomSpreadStructurePlacement>> SPACED_RANDOM_SPREAD =
            STRUCTURE_PLACEMENTS.register("spaced_random_spread", () -> OlympusSpacedPlacement.CODEC);

}
