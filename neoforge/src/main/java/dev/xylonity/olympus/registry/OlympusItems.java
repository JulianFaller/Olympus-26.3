package dev.xylonity.olympus.registry;

import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.common.ascent.DivineArmor;
import net.minecraft.world.item.equipment.ArmorType;
import dev.xylonity.olympus.common.item.MinotaurHornItem;
import dev.xylonity.olympus.common.item.MedusaHeadItem;
import dev.xylonity.olympus.common.item.BracersOfZeusItem;
import dev.xylonity.olympus.common.item.ArtemisBowItem;
import dev.xylonity.olympus.common.item.AphroditeLyreItem;
import dev.xylonity.olympus.common.item.HelmetOfHadesItem;
import dev.xylonity.olympus.common.item.AresHelmetItem;
import dev.xylonity.olympus.common.item.AresShieldItem;
import dev.xylonity.olympus.common.item.HermesSandalsItem;
import dev.xylonity.olympus.common.item.InstrumentsOfHephaestusItem;
import dev.xylonity.olympus.common.item.PersephoneCupItem;
import dev.xylonity.olympus.common.item.PoppyOfDemeterItem;
import dev.xylonity.olympus.common.item.AmuletOfHadesItem;
import dev.xylonity.olympus.common.item.PoseidonTridentItem;
import dev.xylonity.olympus.common.item.ThunderboltItem;
import dev.xylonity.olympus.common.item.PoseidonCrownItem;
import dev.xylonity.olympus.common.item.HadesBidentItem;
import dev.xylonity.olympus.common.item.SpearOfAresItem;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Unit;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.*;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.Optional;

public class OlympusItems {

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Olympus.MOD_ID);

    public static final DeferredItem<SpawnEggItem> CURSED_HOPLITE_SPAWN_EGG = ITEMS.registerItem("cursed_hoplite_spawn_egg", SpawnEggItem::new,
            properties -> properties.spawnEgg(OlympusEntities.CURSED_HOPLITE.get()));
    public static final DeferredItem<SpawnEggItem> HOPLITE_CAPTAIN_SPAWN_EGG = ITEMS.registerItem("hoplite_captain_spawn_egg", SpawnEggItem::new,
            properties -> properties.spawnEgg(OlympusEntities.HOPLITE_CAPTAIN.get()));
    public static final DeferredItem<SpawnEggItem> HYDRA_SPAWN_EGG = ITEMS.registerItem("hydra_spawn_egg", SpawnEggItem::new,
            properties -> properties.spawnEgg(OlympusEntities.HYDRA.get()));
    public static final DeferredItem<SpawnEggItem> SIREN_SPAWN_EGG = ITEMS.registerItem("siren_spawn_egg", SpawnEggItem::new,
            properties -> properties.spawnEgg(OlympusEntities.SIREN.get()));
    // Keep the original registry ID for sealed relics in existing worlds.
    public static final DeferredItem<Item> EAGLE_EYE_OF_ZEUS = ITEMS.registerSimpleItem("zeus_crown", p -> p.stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<DivineArmor> ZEUS_BOOTS = armor("zeus", ArmorType.BOOTS);
    public static final DeferredItem<DivineArmor> ZEUS_LEGGINGS = armor("zeus", ArmorType.LEGGINGS);
    public static final DeferredItem<DivineArmor> ZEUS_CHESTPLATE = armor("zeus", ArmorType.CHESTPLATE);
    public static final DeferredItem<DivineArmor> ZEUS_DIVINE_HELMET = armor("zeus", ArmorType.HELMET);
    public static final DeferredItem<DivineArmor> POSEIDON_BOOTS = armor("poseidon", ArmorType.BOOTS);
    public static final DeferredItem<DivineArmor> POSEIDON_LEGGINGS = armor("poseidon", ArmorType.LEGGINGS);
    public static final DeferredItem<DivineArmor> POSEIDON_CHESTPLATE = armor("poseidon", ArmorType.CHESTPLATE);
    public static final DeferredItem<DivineArmor> POSEIDON_DIVINE_HELMET = armor("poseidon", ArmorType.HELMET);
    public static final DeferredItem<DivineArmor> HADES_BOOTS = armor("hades", ArmorType.BOOTS);
    public static final DeferredItem<DivineArmor> HADES_LEGGINGS = armor("hades", ArmorType.LEGGINGS);
    public static final DeferredItem<DivineArmor> HADES_CHESTPLATE = armor("hades", ArmorType.CHESTPLATE);
    public static final DeferredItem<DivineArmor> HADES_DIVINE_HELMET = armor("hades", ArmorType.HELMET);
    public static final DeferredItem<DivineArmor> ARES_BOOTS = armor("ares", ArmorType.BOOTS);
    public static final DeferredItem<DivineArmor> ARES_LEGGINGS = armor("ares", ArmorType.LEGGINGS);
    public static final DeferredItem<DivineArmor> ARES_CHESTPLATE = armor("ares", ArmorType.CHESTPLATE);
    public static final DeferredItem<DivineArmor> ARES_DIVINE_HELMET = armor("ares", ArmorType.HELMET);

    private static DeferredItem<DivineArmor> armor(String god, ArmorType type) {
        String name = type == ArmorType.HELMET ? "divine_helmet" : type.getName();
        return ITEMS.registerItem(god + "_" + name, properties -> new DivineArmor(properties, god, type));
    }

    public static final DeferredItem<ThunderboltItem> THUNDERBOLT = ITEMS.registerItem("thunderbolt", ThunderboltItem::new, p -> p
            .rarity(Rarity.EPIC).durability(2000).component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
            .attributes(TridentItem.createAttributes()).component(DataComponents.TOOL, TridentItem.createToolProperties())
            .component(DataComponents.WEAPON, new Weapon(1)));
    public static final DeferredItem<Item> HYDRA_FANG = ITEMS.registerSimpleItem("hydra_fang", properties -> properties.rarity(Rarity.RARE));

    public static final DeferredItem<SpawnEggItem> MEDUSA_SPAWN_EGG = ITEMS.registerItem("medusa_spawn_egg", SpawnEggItem::new,
            properties -> properties.spawnEgg(OlympusEntities.MEDUSA.get()));
    public static final DeferredItem<MedusaHeadItem> MEDUSA_HEAD = ITEMS.registerItem("medusa_head", MedusaHeadItem::new,
            properties -> properties.stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<Item> GORGON_SCALE = ITEMS.registerSimpleItem("gorgon_scale", properties -> properties.rarity(Rarity.RARE));

    public static final DeferredItem<SpawnEggItem> MINOTAUR_SPAWN_EGG = ITEMS.registerItem("minotaur_spawn_egg", SpawnEggItem::new,
            properties -> properties.spawnEgg(OlympusEntities.MINOTAUR.get()));
    public static final DeferredItem<SpawnEggItem> PEGASUS_SPAWN_EGG = ITEMS.registerItem("pegasus_spawn_egg", SpawnEggItem::new,
            properties -> properties.spawnEgg(OlympusEntities.PEGASUS.get()));
    public static final DeferredItem<MinotaurHornItem> MINOTAUR_HORN = ITEMS.registerItem("minotaur_horn", MinotaurHornItem::new,
            properties -> properties.rarity(Rarity.RARE));
    public static final DeferredItem<Item> ICARUS_WINGS = ITEMS.registerSimpleItem("icarus_wings",
            properties -> properties.durability(648).rarity(Rarity.EPIC).repairable(Items.PHANTOM_MEMBRANE)
                    .component(DataComponents.GLIDER, Unit.INSTANCE)
                    .component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.CHEST)
                            .setEquipSound(SoundEvents.ARMOR_EQUIP_ELYTRA)
                            .setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID, Olympus.of("icarus_wings")))
                            .setDamageOnHurt(false).build()));

    public static final DeferredItem<SpawnEggItem> HARPY_SPAWN_EGG = ITEMS.registerItem("harpy_spawn_egg", SpawnEggItem::new, properties -> properties.spawnEgg(OlympusEntities.HARPY.get()));
    public static final DeferredItem<SpawnEggItem> ELITE_HARPY_SPAWN_EGG = ITEMS.registerItem("elite_harpy_spawn_egg", SpawnEggItem::new, properties -> properties.spawnEgg(OlympusEntities.ELITE_HARPY.get()));
    public static final DeferredItem<Item> DUNGEON_KEY = ITEMS.registerSimpleItem("dungeon_key", properties -> properties.rarity(Rarity.RARE));
    public static final DeferredItem<Item> PARTHENON_KEY = ITEMS.registerSimpleItem("parthenon_key", properties -> properties.rarity(Rarity.RARE));
    public static final DeferredItem<BlockItem> LIMESTONE = ITEMS.registerSimpleBlockItem(OlympusBlocks.LIMESTONE);
    public static final DeferredItem<BlockItem> BRONZE_PLATE = ITEMS.registerSimpleBlockItem(OlympusBlocks.BRONZE_PLATE);
    public static final DeferredItem<BlockItem> SALTSTONE = ITEMS.registerSimpleBlockItem(OlympusBlocks.SALTSTONE);
    public static final DeferredItem<BlockItem> PRISON_STONE = ITEMS.registerSimpleBlockItem(OlympusBlocks.PRISON_STONE);
    public static final DeferredItem<BlockItem> ASH_BRICKS = ITEMS.registerSimpleBlockItem(OlympusBlocks.ASH_BRICKS);
    public static final DeferredItem<BlockItem> PARTHENON_SPAWNER = ITEMS.registerSimpleBlockItem(OlympusBlocks.PARTHENON_SPAWNER);
    public static final DeferredItem<BlockItem> LOCKED_CHEST = ITEMS.registerSimpleBlockItem(OlympusBlocks.LOCKED_CHEST);
    public static final DeferredItem<BracersOfZeusItem> BRACERS_OF_ZEUS = ITEMS.registerItem("bracers_of_zeus", BracersOfZeusItem::new, properties -> properties.stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<ArtemisBowItem> BOW_OF_ARTEMIS = ITEMS.registerItem("bow_of_artemis", ArtemisBowItem::new, properties -> properties.durability(384).enchantable(1).rarity(Rarity.EPIC));
    public static final DeferredItem<AphroditeLyreItem> APHRODITE_LYRE = ITEMS.registerItem("aphrodite_lyre", AphroditeLyreItem::new, properties -> properties.stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<HelmetOfHadesItem> HELMET_OF_HADES = ITEMS.registerItem("helmet_of_hades", HelmetOfHadesItem::new, properties -> properties.stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<AmuletOfHadesItem> AMULET_OF_HADES = ITEMS.registerItem("amulet_of_hades", AmuletOfHadesItem::new, properties -> properties.stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<AresHelmetItem> ARES_HELMET = ITEMS.registerItem("ares_helmet", AresHelmetItem::new, properties -> properties.stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<AresShieldItem> ARES_SHIELD = ITEMS.registerItem("ares_shield", AresShieldItem::new, properties ->
            shieldProperties(properties.durability(336).repairable(Items.GOLD_BLOCK)));
    public static final DeferredItem<ShieldItem> AEGIS_SHIELD = ITEMS.registerItem("aegis_shield", ShieldItem::new, properties ->
            shieldProperties(properties.durability(672).repairable(GORGON_SCALE.get())));

    private static Item.Properties shieldProperties(Item.Properties properties) {
        return properties.rarity(Rarity.EPIC)
            .equippableUnswappable(EquipmentSlot.OFFHAND)
            .delayedComponent(DataComponents.BLOCKS_ATTACKS, provider -> new BlocksAttacks(
                    0.25F,
                    1.0F,
                    java.util.List.of(new BlocksAttacks.DamageReduction(90.0F, java.util.Optional.empty(), 0.0F, 1.0F)),
                    new BlocksAttacks.ItemDamageFunction(3.0F, 1.0F, 1.0F),
                    java.util.Optional.of(provider.getOrThrow(DamageTypeTags.BYPASSES_SHIELD)),
                    java.util.Optional.of(SoundEvents.SHIELD_BLOCK),
                    java.util.Optional.of(SoundEvents.SHIELD_BREAK)
            ))
            .component(DataComponents.BREAK_SOUND, SoundEvents.SHIELD_BREAK);
    }

    public static final DeferredItem<PoseidonCrownItem> POSEIDON_CROWN = ITEMS.registerItem("poseidon_crown", PoseidonCrownItem::new, properties -> properties.stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<HermesSandalsItem> HERMES_SANDALS = ITEMS.registerItem("hermes_sandals", HermesSandalsItem::new, properties -> properties.stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<InstrumentsOfHephaestusItem> INSTRUMENTS_OF_HEPHAESTUS = ITEMS.registerItem("instruments_of_hephaestus", InstrumentsOfHephaestusItem::new, properties -> properties.stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<PersephoneCupItem> PERSEPHONE_CUP = ITEMS.registerItem("persephone_cup", PersephoneCupItem::new, properties -> properties.stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<PoppyOfDemeterItem> POPPY_OF_DEMETER = ITEMS.registerItem("poppy_of_demeter", properties -> new PoppyOfDemeterItem(OlympusBlocks.POPPY_OF_DEMETER.get(), properties), properties -> properties.rarity(Rarity.EPIC));
    public static final DeferredItem<BlockItem> PENTELIC_MARBLE = ITEMS.registerSimpleBlockItem(OlympusBlocks.PENTELIC_MARBLE);
    public static final DeferredItem<BlockItem> PENTELIC_MARBLE_STAIRS = ITEMS.registerSimpleBlockItem(OlympusBlocks.PENTELIC_MARBLE_STAIRS);
    public static final DeferredItem<BlockItem> PENTELIC_MARBLE_SLAB = ITEMS.registerSimpleBlockItem(OlympusBlocks.PENTELIC_MARBLE_SLAB);
    public static final DeferredItem<BlockItem> PENTELIC_MARBLE_WALL = ITEMS.registerSimpleBlockItem(OlympusBlocks.PENTELIC_MARBLE_WALL);
    public static final DeferredItem<BlockItem> POLISHED_PENTELIC_MARBLE = ITEMS.registerSimpleBlockItem(OlympusBlocks.POLISHED_PENTELIC_MARBLE);
    public static final DeferredItem<BlockItem> POLISHED_PENTELIC_MARBLE_STAIRS = ITEMS.registerSimpleBlockItem(OlympusBlocks.POLISHED_PENTELIC_MARBLE_STAIRS);
    public static final DeferredItem<BlockItem> POLISHED_PENTELIC_MARBLE_SLAB = ITEMS.registerSimpleBlockItem(OlympusBlocks.POLISHED_PENTELIC_MARBLE_SLAB);
    public static final DeferredItem<BlockItem> PENTELIC_MARBLE_BRICK = ITEMS.registerSimpleBlockItem(OlympusBlocks.PENTELIC_MARBLE_BRICK);
    public static final DeferredItem<BlockItem> PENTELIC_MARBLE_BRICK_STAIRS = ITEMS.registerSimpleBlockItem(OlympusBlocks.PENTELIC_MARBLE_BRICK_STAIRS);
    public static final DeferredItem<BlockItem> PENTELIC_MARBLE_BRICK_SLAB = ITEMS.registerSimpleBlockItem(OlympusBlocks.PENTELIC_MARBLE_BRICK_SLAB);
    public static final DeferredItem<BlockItem> PENTELIC_MARBLE_BRICK_WALL = ITEMS.registerSimpleBlockItem(OlympusBlocks.PENTELIC_MARBLE_BRICK_WALL);
    public static final DeferredItem<BlockItem> CRACKED_PENTELIC_MARBLE_BRICK = ITEMS.registerSimpleBlockItem(OlympusBlocks.CRACKED_PENTELIC_MARBLE_BRICK);
    public static final DeferredItem<BlockItem> PENTELIC_MARBLE_COLUMN = ITEMS.registerSimpleBlockItem(OlympusBlocks.PENTELIC_MARBLE_COLUMN);
    public static final DeferredItem<BlockItem> PARTHENON_TERRACOTTA_TILES = ITEMS.registerSimpleBlockItem(OlympusBlocks.PARTHENON_TERRACOTTA_TILES);
    public static final DeferredItem<BlockItem> PARTHENON_TERRACOTTA_TILE_STAIRS = ITEMS.registerSimpleBlockItem(OlympusBlocks.PARTHENON_TERRACOTTA_TILE_STAIRS);
    public static final DeferredItem<BlockItem> PARTHENON_TERRACOTTA_TILE_SLAB = ITEMS.registerSimpleBlockItem(OlympusBlocks.PARTHENON_TERRACOTTA_TILE_SLAB);
    public static final DeferredItem<BlockItem> CLIMBING_ROSE = ITEMS.registerSimpleBlockItem(OlympusBlocks.CLIMBING_ROSE);
    public static final DeferredItem<BlockItem> AIR_CLOUD_BLOCK = ITEMS.registerSimpleBlockItem(OlympusBlocks.AIR_CLOUD_BLOCK);
    public static final DeferredItem<HadesBidentItem> HADES_BIDENT = ITEMS.registerItem("hades_bident", HadesBidentItem::new, properties -> properties
            .rarity(Rarity.EPIC).durability(2000)
            .component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
            .attributes(ItemAttributeModifiers.builder()
                    .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, 10, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                    .add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, -3.23, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND).build())
            .component(DataComponents.TOOL, TridentItem.createToolProperties()).enchantable(1).component(DataComponents.WEAPON, new Weapon(1)));
    public static final DeferredItem<PoseidonTridentItem> POSEIDON_TRIDENT = ITEMS.registerItem("poseidon_trident", PoseidonTridentItem::new, properties -> properties
                .rarity(Rarity.EPIC)
                .durability(2000)
                .component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
                .attributes(PoseidonTridentItem.createAttributes())
                .component(DataComponents.TOOL, TridentItem.createToolProperties())
                .enchantable(1)
                .component(DataComponents.WEAPON, new Weapon(1))
    );
    public static final DeferredItem<SpearOfAresItem> SPEAR_OF_ARES = ITEMS.registerItem("spear_of_ares", SpearOfAresItem::new, properties -> properties.rarity(Rarity.EPIC)
            .durability(2000)
            .component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
            // Base att modifiers
            .attributes(
                    ItemAttributeModifiers.builder()
                        .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, 8, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                        .add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, -2.7, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                    .build())
            .component(DataComponents.TOOL, TridentItem.createToolProperties())
            .enchantable(1)
            // Spear-type item damage
            .delayedHolderComponent(DataComponents.DAMAGE_TYPE, DamageTypes.SPEAR)
            // Keeps the exact forward attack (client transforms) used by vanilla spears without enabling their charged attack
            .component(DataComponents.KINETIC_WEAPON,
                    new KineticWeapon(10, 0, Optional.empty(), Optional.empty(),
                    Optional.empty(), 0.38F, 0.7F, Optional.empty(), Optional.empty()
            ))
            .component(DataComponents.PIERCING_WEAPON, new PiercingWeapon(
                    true, false, Optional.of(SoundEvents.SPEAR_ATTACK), Optional.of(SoundEvents.SPEAR_HIT)
            ))
            .component(DataComponents.ATTACK_RANGE, new AttackRange(2, 4.5F, 2.0F, 6.5F, 0.125F, 0.5F))
            .component(DataComponents.MINIMUM_ATTACK_CHARGE, 1f)
            .component(DataComponents.ATTACK_ANIMATION, new SwingAnimation(SwingAnimationType.STAB, 10))
            .component(DataComponents.USE_EFFECTS, new UseEffects(true, false, 1))
            .component(DataComponents.WEAPON, new Weapon(1)));

}
