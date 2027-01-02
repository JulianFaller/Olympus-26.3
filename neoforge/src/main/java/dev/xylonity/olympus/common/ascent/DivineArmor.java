package dev.xylonity.olympus.common.ascent;

import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.common.util.OlympusTooltip;
import dev.xylonity.olympus.config.OlympusConfig;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;

import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;

import java.util.UUID;
import java.util.function.Consumer;

public final class DivineArmor extends Item {
    private static final String OWNER_ID = "olympus:armor_owner";
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};
    public final String god;
    public final ArmorType type;

    public DivineArmor(Properties properties, String god, ArmorType type) {
        super(properties.humanoidArmor(ArmorMaterials.NETHERITE, type)
                .durability(Math.round(type.getDurability(ArmorMaterials.NETHERITE.durability()) * 1.05F))
                .component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
                .fireResistant().attributes(ItemAttributeModifiers.EMPTY)
                .component(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT
                        .withHidden(DataComponents.ATTRIBUTE_MODIFIERS, true).withHidden(DataComponents.UNBREAKABLE, true))
                .component(DataComponents.EQUIPPABLE, Equippable.builder(type.getSlot())
                        .setEquipSound(ArmorMaterials.NETHERITE.equipSound())
                        .setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID, Olympus.of(god))).build()));
        this.god = god;
        this.type = type;
    }

    private int defense() {
        var config = OlympusConfig.INSTANCE;
        return switch (type) {
            case BOOTS -> config.divineBootsDefense.get();
            case LEGGINGS -> config.divineLeggingsDefense.get();
            case CHESTPLATE -> config.divineChestDefense.get();
            case HELMET -> config.divineHelmetDefense.get();
            default -> 0;
        };
    }

    private static boolean bound(ItemStack stack) {
        var tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        return tag.contains(ChapterRewards.ID) || tag.contains(OWNER_ID);
    }

    private static void setOwner(ServerPlayer player, CompoundTag tag) {
        tag.putString(OWNER_ID, player.getStringUUID());
        tag.putString(Relics.OWNER, player.getPlainTextName());
    }

    public static void equipmentChanged(LivingEquipmentChangeEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var stack = event.getTo();
        if (stack.getItem() instanceof DivineArmor piece && piece.type.getSlot() == event.getSlot()) {
            if (!bound(stack)) {
                CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> setOwner(player, tag));
            }
        } else if (!(event.getFrom().getItem() instanceof DivineArmor)) {
            return;
        }
        update(player);
    }

    public boolean belongsTo(ServerPlayer player, ItemStack stack) {
        var tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        if (!tag.contains(ChapterRewards.ID)) {
            return !tag.contains(OWNER_ID) || player.getStringUUID().equals(tag.copyTag().getStringOr(OWNER_ID, ""));
        }
        // Older chapter rewards have a seal but no explicit owner UUID.
        var data = Pantheon.of(player);
        var current = data.god(player.getUUID());
        if (current == null || !current.id().equals(god)) return false;
        int chapter = switch (type) {
            case BOOTS -> 6;
            case LEGGINGS -> 7;
            case CHESTPLATE -> 8;
            case HELMET -> 9;
            default -> throw new IllegalStateException("Unsupported armor slot " + type);
        };
        return valid(stack, current, data.seat(current), chapter);
    }

    public void addAttributes(ItemAttributeModifierEvent event) {
        // Bound pieces are evaluated against the actual wearer in update().
        if (bound(event.getItemStack())) return;
        var slot = EquipmentSlotGroup.bySlot(type.getSlot());
        var id = Olympus.of("armor." + type.getName());
        var add = AttributeModifier.Operation.ADD_VALUE;
        event.addModifier(Attributes.ARMOR, new AttributeModifier(id, defense(), add), slot);
        event.addModifier(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(id, OlympusConfig.INSTANCE.divineToughness.get(), add), slot);
        event.addModifier(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(id, ArmorMaterials.NETHERITE.knockbackResistance(), add), slot);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        int color = switch (god) {
            case "poseidon" -> 0x64B5E8;
            case "hades" -> 0x9B7FD3;
            case "ares" -> 0xE06C6C;
            default -> 0xFFD05C;
        };
        var tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        String owner = tag.copyTag().getStringOr(Relics.OWNER, "");
        if (!owner.isEmpty()) tooltip.accept(Component.translatable("ascent.owner", owner).withColor(color));
        Component status = Component.translatable(bound(stack) ? "tooltip.olympus.divine_armor.bound"
                : "tooltip.olympus.divine_armor.free").withColor(color);
        OlympusTooltip.appendWithStatus(tooltip, god + "_armor", color, status,
                OlympusTooltip.ability(1,
                        OlympusTooltip.property("armor", OlympusTooltip.number(defense())),
                        OlympusTooltip.property("toughness", OlympusTooltip.number(OlympusConfig.INSTANCE.divineToughness.get())),
                        OlympusTooltip.property("knockback", Math.round(ArmorMaterials.NETHERITE.knockbackResistance() * 100) + "%"),
                        OlympusTooltip.property("durability", Component.translatable("item.unbreakable"))));
    }

    private static String key(int chapter) {
        return chapter == 6 ? "stormSeal" : "armorSeal" + chapter;
    }

    static boolean issue(ServerPlayer player, God god, CompoundTag seat, int chapter, String id) {
        String seal = UUID.randomUUID().toString();
        var stack = god.rewardStack(chapter - 1);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            setOwner(player, tag);
            tag.putString(ChapterRewards.ID, id);
            tag.putString(key(chapter), seal);
        });
        if (!player.getInventory().add(stack)) return false;
        seat.putString(key(chapter), seal);
        return true;
    }

    private static boolean valid(ItemStack stack, God god, CompoundTag seat, int chapter) {
        String key = key(chapter);
        return bound(stack) && stack.getItem() instanceof DivineArmor piece && piece == god.armor(chapter)
                && seat.contains(key) && seat.getStringOr(key, "").equals(stack
                .getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getStringOr(key, ""));
    }

    static int recall(ServerPlayer player, God god, int chapter) {
        var data = Pantheon.of(player);
        var seat = data.seat(god);
        if (!seat.getBooleanOr("issued" + chapter, false) || Pantheon.step(seat) < chapter * 3) return 0;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (valid(inv.getItem(i), god, seat, chapter) || valid(player.containerMenu.getCarried(), god, seat, chapter)) {
                player.sendSystemMessage(Component.translatable("ascent.recall_owned"));
                return 0;
            }
        }
        var cost = player.getMainHandItem();
        if (inv.getFreeSlot() < 0 && (cost.getCount() > 1 || player.hasInfiniteMaterials())) {
            player.sendSystemMessage(Component.translatable("ascent.full"));
            return 0;
        }
        if (!player.hasInfiniteMaterials()) cost.shrink(1);
        if (!issue(player, god, seat, chapter, seat.getStringOr("assignment", "") + "/" + chapter)) return 0;
        data.setDirty();
        player.sendSystemMessage(Component.translatable("ascent.recalled", god.reward(chapter - 1)));
        return 1;
    }

    public static void update(ServerPlayer player) {
        int defense = 0;
        int count = 0;
        for (var slot : SLOTS) {
            var stack = player.getItemBySlot(slot);
            if (stack.getItem() instanceof DivineArmor armor && armor.type.getSlot() == slot
                    && !stack.isBroken() && bound(stack) && armor.belongsTo(player, stack)) {
                defense += armor.defense();
                count++;
            }
        }
        apply(player.getAttribute(Attributes.ARMOR), defense);
        apply(player.getAttribute(Attributes.ARMOR_TOUGHNESS), count * OlympusConfig.INSTANCE.divineToughness.get());
        apply(player.getAttribute(Attributes.KNOCKBACK_RESISTANCE), count * ArmorMaterials.NETHERITE.knockbackResistance());
    }

    private static void apply(AttributeInstance attribute, double value) {
        var id = Olympus.of("divine_armor");
        var old = attribute.getModifier(id);
        if (old != null && old.amount() == value) return;
        if (old != null) attribute.removeModifier(id);
        if (value > 0) attribute.addTransientModifier(new AttributeModifier(id, value, AttributeModifier.Operation.ADD_VALUE));
    }
}
