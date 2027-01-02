package dev.xylonity.olympus.registry;

import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.common.ascent.Kronos;
import dev.xylonity.olympus.common.tartaros.TartarosSentinel;
import dev.xylonity.olympus.common.entity.CursedHopliteEntity;
import dev.xylonity.olympus.common.entity.HopliteCaptainEntity;
import dev.xylonity.olympus.common.entity.HydraEntity;
import dev.xylonity.olympus.common.entity.SirenEntity;
import dev.xylonity.olympus.common.entity.MinotaurEntity;
import dev.xylonity.olympus.common.entity.MedusaEntity;
import dev.xylonity.olympus.common.entity.projectile.MedusaVenomEntity;
import dev.xylonity.olympus.common.entity.GorgonSnakeEntity;
import dev.xylonity.olympus.common.entity.PegasusEntity;
import dev.xylonity.olympus.common.entity.projectile.AbsorbedSoulEntity;
import dev.xylonity.olympus.common.entity.CerberusEntity;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import dev.xylonity.olympus.common.entity.HarpyEntity;
import dev.xylonity.olympus.common.entity.projectile.HarpyProjectileEntity;
import dev.xylonity.olympus.common.entity.projectile.PoseidonTridentEntity;
import dev.xylonity.olympus.common.entity.projectile.ThunderboltEntity;
import dev.xylonity.olympus.common.entity.projectile.SpearOfAresEntity;
import dev.xylonity.olympus.common.entity.projectile.SummoningSpearsEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class OlympusEntities {

    public static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(Olympus.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<CerberusEntity>> CERBERUS = ENTITIES.registerEntityType(
            "cerberus", CerberusEntity::new, MobCategory.CREATURE, builder -> builder.sized(1.2F, 1.4F).clientTrackingRange(10).noLootTable());

    public static final DeferredHolder<EntityType<?>, EntityType<Kronos>> KRONOS = ENTITIES.registerEntityType(
            "kronos", Kronos::new, MobCategory.MONSTER, builder -> builder.sized(0.7F, 2.4F).fireImmune().clientTrackingRange(12).noLootTable().notInPeaceful());
    public static final DeferredHolder<EntityType<?>, EntityType<MinotaurEntity>> MINOTAUR = ENTITIES.registerEntityType(
            "minotaur", MinotaurEntity::new, MobCategory.MONSTER, builder -> builder.sized(1.6F, 2.85F).clientTrackingRange(10).notInPeaceful());
    public static final DeferredHolder<EntityType<?>, EntityType<PegasusEntity>> PEGASUS = ENTITIES.registerEntityType(
            "pegasus", PegasusEntity::new, MobCategory.CREATURE, builder -> builder.sized(1.4F, 1.65F).passengerAttachments(1.4F).clientTrackingRange(12).updateInterval(1).noLootTable());

    public static final DeferredHolder<EntityType<?>, EntityType<CursedHopliteEntity>> CURSED_HOPLITE = ENTITIES.registerEntityType(
            "cursed_hoplite", CursedHopliteEntity::new, MobCategory.MONSTER, builder -> builder.sized(0.75F, 1.98F).eyeHeight(1.7F).clientTrackingRange(12).notInPeaceful());
    public static final DeferredHolder<EntityType<?>, EntityType<HopliteCaptainEntity>> HOPLITE_CAPTAIN = ENTITIES.registerEntityType(
            "hoplite_captain", HopliteCaptainEntity::new, MobCategory.MONSTER, builder -> builder.sized(0.83F, 2.2F).eyeHeight(1.88F).clientTrackingRange(12).notInPeaceful());
    public static final DeferredHolder<EntityType<?>, EntityType<HydraEntity>> HYDRA = ENTITIES.registerEntityType(
            "hydra", HydraEntity::new, MobCategory.MONSTER, builder -> builder.sized(3.6F, 4F).eyeHeight(3.25F).clientTrackingRange(12).notInPeaceful());
    public static final DeferredHolder<EntityType<?>, EntityType<SirenEntity>> SIREN = ENTITIES.registerEntityType(
            "siren", SirenEntity::new, MobCategory.MONSTER, builder -> builder.sized(0.8F, 1.85F).eyeHeight(1.55F).clientTrackingRange(12).notInPeaceful());

    public static final DeferredHolder<EntityType<?>, EntityType<MedusaEntity>> MEDUSA = ENTITIES.registerEntityType(
            "medusa", MedusaEntity::new, MobCategory.MONSTER, builder -> builder.sized(1.7F, 3.45F).eyeHeight(2.94F).clientTrackingRange(12).notInPeaceful());
    public static final DeferredHolder<EntityType<?>, EntityType<GorgonSnakeEntity>> GORGON_SNAKE = ENTITIES.registerEntityType(
            "gorgon_snake", GorgonSnakeEntity::new, MobCategory.MONSTER, builder -> builder.sized(0.6F, 0.55F).noSave().noLootTable().notInPeaceful());

    public static final DeferredHolder<EntityType<?>, EntityType<MedusaVenomEntity>> MEDUSA_VENOM = ENTITIES.registerEntityType(
            "medusa_venom", MedusaVenomEntity::new, MobCategory.MISC, builder -> builder.sized(0.35F, 0.35F).noSave().noLootTable().clientTrackingRange(8).updateInterval(1));

    public static final DeferredHolder<EntityType<?>, EntityType<TartarosSentinel>> CHAIN_KEEPER = ENTITIES.registerEntityType(
            "chain_keeper", (type, level) -> new TartarosSentinel(type, level, TartarosSentinel.Region.CHAINS),
            MobCategory.MONSTER, builder -> builder.sized(0.65F, 1.95F).eyeHeight(1.7F).noLootTable().notInPeaceful());
    public static final DeferredHolder<EntityType<?>, EntityType<TartarosSentinel>> WRECK_DIVER = ENTITIES.registerEntityType(
            "wreck_diver", (type, level) -> new TartarosSentinel(type, level, TartarosSentinel.Region.SEA),
            MobCategory.MONSTER, builder -> builder.sized(0.65F, 1.95F).eyeHeight(1.7F).noLootTable().notInPeaceful());
    public static final DeferredHolder<EntityType<?>, EntityType<TartarosSentinel>> PRISON_SHADE = ENTITIES.registerEntityType(
            "prison_shade", (type, level) -> new TartarosSentinel(type, level, TartarosSentinel.Region.ABYSS),
            MobCategory.MONSTER, builder -> builder.sized(0.65F, 1.95F).eyeHeight(1.7F).noLootTable().notInPeaceful());
    public static final DeferredHolder<EntityType<?>, EntityType<TartarosSentinel>> ASH_HOPLITE = ENTITIES.registerEntityType(
            "ash_hoplite", (type, level) -> new TartarosSentinel(type, level, TartarosSentinel.Region.BATTLEFIELD),
            MobCategory.MONSTER, builder -> builder.sized(0.65F, 1.95F).eyeHeight(1.7F).noLootTable().notInPeaceful());
    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(CHAIN_KEEPER.get(), TartarosSentinel.attributes().build());
        event.put(WRECK_DIVER.get(), TartarosSentinel.attributes().build());
        event.put(PRISON_SHADE.get(), TartarosSentinel.attributes().build());
        event.put(ASH_HOPLITE.get(), TartarosSentinel.attributes().build());
        event.put(CURSED_HOPLITE.get(), CursedHopliteEntity.attributes().build());
        event.put(HOPLITE_CAPTAIN.get(), HopliteCaptainEntity.attributes().build());
        event.put(HYDRA.get(), HydraEntity.attributes().build());
        event.put(SIREN.get(), SirenEntity.attributes().build());
        event.put(MEDUSA.get(), MedusaEntity.attributes().build());
        event.put(GORGON_SNAKE.get(), GorgonSnakeEntity.attributes().build());
        event.put(KRONOS.get(), Kronos.createAttributes().build());
        event.put(MINOTAUR.get(), MinotaurEntity.attributes().build());
        event.put(PEGASUS.get(), PegasusEntity.createBaseHorseAttributes().build());
        event.put(CERBERUS.get(), Wolf.createAttributes().build());
    }

    public static final DeferredHolder<EntityType<?>, EntityType<AbsorbedSoulEntity>> ABSORBED_SOUL = ENTITIES.registerEntityType(
            "absorbed_soul", AbsorbedSoulEntity::new, MobCategory.MISC, builder -> builder.noLootTable().sized(0.1F, 0.1F).clientTrackingRange(6).updateInterval(2));

    public static final DeferredHolder<EntityType<?>, EntityType<ThunderboltEntity>> THUNDERBOLT = ENTITIES.registerEntityType(
            "thunderbolt", ThunderboltEntity::new, MobCategory.MISC, builder -> builder.noLootTable().noSave().sized(0.35F, 0.35F).clientTrackingRange(6).updateInterval(1));

    public static final DeferredHolder<EntityType<?>, EntityType<PoseidonTridentEntity>> POSEIDON_TRIDENT = ENTITIES.registerEntityType(
            "poseidon_trident", PoseidonTridentEntity::new, MobCategory.MISC, builder -> builder.noLootTable().sized(0.5F, 0.5F).eyeHeight(0.13F).clientTrackingRange(4).updateInterval(20));

    public static final DeferredHolder<EntityType<?>, EntityType<SpearOfAresEntity>> SPEAR_OF_ARES = ENTITIES.registerEntityType(
            "spear_of_ares", SpearOfAresEntity::new, MobCategory.MISC, builder -> builder.noLootTable().sized(0.5F, 0.5F).eyeHeight(0.13F).clientTrackingRange(6).updateInterval(1));

    public static final DeferredHolder<EntityType<?>, EntityType<SummoningSpearsEntity>> SUMMONING_SPEARS = ENTITIES.registerEntityType(
            "summoning_spears", SummoningSpearsEntity::new, MobCategory.MISC, builder -> builder.noLootTable().sized(9.0F, 5.0F).clientTrackingRange(10).updateInterval(1));

    public static final DeferredHolder<EntityType<?>, EntityType<HarpyEntity>> HARPY = ENTITIES.registerEntityType(
            "harpy", HarpyEntity::new, MobCategory.MONSTER, builder -> builder.sized(1.4f, 1.6f).eyeHeight(1.55F).clientTrackingRange(8).updateInterval(2).notInPeaceful());
    public static final DeferredHolder<EntityType<?>, EntityType<HarpyEntity>> ELITE_HARPY = ENTITIES.registerEntityType(
            "elite_harpy", HarpyEntity::new, MobCategory.MONSTER, builder -> builder.sized(1.4f, 1.6f).eyeHeight(1.55F).clientTrackingRange(8).updateInterval(2).notInPeaceful());

    public static final DeferredHolder<EntityType<?>, EntityType<HarpyProjectileEntity>> HARPY_PROJECTILE = ENTITIES.registerEntityType(
            "harpy_projectile", HarpyProjectileEntity::new, MobCategory.MISC, builder -> builder.noLootTable().noSave().sized(0.3F, 0.3F).clientTrackingRange(8).updateInterval(1));

}
