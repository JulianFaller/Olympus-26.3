package dev.xylonity.olympus.client;

import dev.xylonity.olympus.common.ascent.God;
import dev.xylonity.olympus.common.ascent.Relics;
import dev.xylonity.olympus.common.item.AresShieldItem;
import dev.xylonity.olympus.common.item.HermesSandalsItem;
import dev.xylonity.olympus.config.OlympusConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.ArrayList;
import java.util.List;

import static dev.xylonity.olympus.registry.OlympusAttachments.ASCENT_STATUS;
import static dev.xylonity.olympus.registry.OlympusItems.*;

public final class SetTooltip {
    private static final OlympusConfig CONFIG = OlympusConfig.INSTANCE;

    private SetTooltip() {}

    public static void append(Player player, ItemStack stack, List<Component> tips) {
        if (net.minecraft.client.Minecraft.getInstance().hasShiftDown()) appendDetails(player, stack, tips);
    }

    public static void appendDetails(Player player, ItemStack stack, List<Component> tips) {
        describeSet(player, stack, tips);
        Component stats = stats(stack);
        if (stats == null) return;
        tips.add(stats.copy().withStyle(ChatFormatting.AQUA));
        ItemStack equipped = comparison(player, stack);
        Component other = stats(equipped);
        if (other == null || equipped.is(stack.getItem())) return;
        tips.add(line("compare", equipped.getHoverName()).copy().withStyle(ChatFormatting.GOLD));
        tips.add(other);
        describeSet(player, equipped, tips);
    }

    private static ItemStack comparison(Player player, ItemStack stack) {
        if (stack.is(ARES_HELMET.get()) || stack.is(HELMET_OF_HADES.get()) || stack.is(POSEIDON_CROWN.get())) {
            return CuriosApi.getCuriosInventory(player).flatMap(handler -> handler.findFirstCurio(item ->
                    item.is(ARES_HELMET.get()) || item.is(HELMET_OF_HADES.get()) || item.is(POSEIDON_CROWN.get())))
                    .map(slot -> slot.stack()).orElse(ItemStack.EMPTY);
        }
        if (stack.is(BRACERS_OF_ZEUS.get())) {
            return CuriosApi.getCuriosInventory(player).flatMap(handler -> handler.findFirstCurio(BRACERS_OF_ZEUS.get()))
                    .map(slot -> slot.stack()).orElse(ItemStack.EMPTY);
        }
        if (stack.is(ARES_SHIELD.get()) || stack.is(AMULET_OF_HADES.get())) return player.getOffhandItem();
        return player.getMainHandItem();
    }

    public static Component stats(ItemStack stack) {
        if (stack.is(BRACERS_OF_ZEUS.get())) return line("lightning", CONFIG.zeusBracersDamage.get(),
                CONFIG.bracersPlayerDamage.get(), CONFIG.zeusBracersCooldownSeconds.get());
        if (stack.is(THUNDERBOLT.get())) return line("lightning", CONFIG.thunderboltDamage.get(),
                CONFIG.thunderboltPlayerDamage.get(), CONFIG.thunderboltCooldown.get());
        if (stack.is(EAGLE_EYE_OF_ZEUS.get())) return line("eye", CONFIG.eagleEyeRadius.get(), CONFIG.relicCooldown.get());
        if (stack.is(POSEIDON_TRIDENT.get())) return line("trident", CONFIG.poseidonTridentProjectileDamage.get(),
                CONFIG.poseidonTridentSplashDamage.get());
        if (stack.is(SPEAR_OF_ARES.get())) return line("spear", CONFIG.aresSpearProjectileDamage.get(),
                CONFIG.aresSpearWallImpactDamage.get(), CONFIG.aresSpearAbilityDamage.get());
        if (stack.is(HADES_BIDENT.get())) return line("bident", CONFIG.hadesBidentMaximumMinions.get(),
                CONFIG.hadesBidentManualAttackDamage.get());
        if (stack.is(AMULET_OF_HADES.get())) return line("amulet", CONFIG.amuletOfHadesChannelSeconds.get(),
                CONFIG.amuletOfHadesCooldownSeconds.get());
        if (stack.is(HELMET_OF_HADES.get())) return line("helmet", CONFIG.helmetOfHadesInvisibilitySeconds.get(),
                CONFIG.helmetOfHadesCooldownSeconds.get());
        if (stack.is(ARES_SHIELD.get())) return line("shield", CONFIG.aresShieldStrengthSeconds.get(), CONFIG.aresShieldTotemHealth.get());
        if (stack.is(ARES_HELMET.get())) return line("launch", CONFIG.aresHelmetLaunchMinChargeSeconds.get(),
                CONFIG.aresHelmetLaunchMaxChargeSeconds.get());
        if (stack.is(POSEIDON_CROWN.get())) return line("launch", CONFIG.poseidonCrownWaterBoostMinChargeSeconds.get(),
                CONFIG.poseidonCrownWaterBoostMaxChargeSeconds.get());
        return null;
    }

    private static void describeSet(Player player, ItemStack stack, List<Component> tips) {
        if (!CONFIG.synergiesEnabled.get()) return;
        boolean ares = stack.is(SPEAR_OF_ARES.get()) || stack.is(ARES_SHIELD.get()) || stack.is(ARES_HELMET.get());
        boolean hades = stack.is(HADES_BIDENT.get()) || stack.is(AMULET_OF_HADES.get()) || stack.is(HELMET_OF_HADES.get());
        if (!ares && !hades && !stack.is(ICARUS_WINGS.get()) && !stack.is(HERMES_SANDALS.get())) return;

        List<Component> missing = new ArrayList<>();
        Component bonus;
        if (ares || hades) {
            God god = ares ? God.ARES : God.HADES;
            Item helmet = ares ? ARES_HELMET.get() : HELMET_OF_HADES.get();
            ItemStack head = CuriosApi.getCuriosInventory(player)
                    .flatMap(handler -> handler.findFirstCurio(helmet))
                    .map(slot -> slot.stack()).orElse(ItemStack.EMPTY);
            require(player, god, player.getMainHandItem(), ares ? SPEAR_OF_ARES.get() : HADES_BIDENT.get(), "main", missing);
            require(player, god, player.getOffhandItem(), ares ? ARES_SHIELD.get() : AMULET_OF_HADES.get(), "off", missing);
            require(player, god, head, helmet, "head", missing);
            bonus = ares ? line("ares", CONFIG.bloodlustSeconds.get())
                    : line("hades", Math.min(CONFIG.armySize.get(), CONFIG.hadesBidentMaximumMinions.get()));
        } else {
            if (!player.getItemBySlot(EquipmentSlot.CHEST).is(ICARUS_WINGS.get())) {
                missing.add(line("chest", ICARUS_WINGS.get().getDefaultInstance().getHoverName()));
            }
            if (!HermesSandalsItem.findEquippedSandals(player)) {
                missing.add(line("feet", HERMES_SANDALS.get().getDefaultInstance().getHoverName()));
            }
            bonus = line("hermes", CONFIG.hermesBoost.get());
        }
        tips.add(Component.translatable(missing.isEmpty() ? "olympus.set.active" : "olympus.set.incomplete")
                .withStyle(missing.isEmpty() ? ChatFormatting.GREEN : ChatFormatting.GOLD));
        tips.add(bonus);
        for (Component hint : missing) tips.add(hint.copy().withStyle(ChatFormatting.GRAY));
    }

    private static void require(Player player, God god, ItemStack stack, Item item, String slot, List<Component> missing) {
        Component name = item.getDefaultInstance().getHoverName();
        if (!stack.is(item)) {
            missing.add(line(slot, name));
            return;
        }
        if (!Relics.creativeAccess(player)) {
            var state = player.getExistingDataOrNull(ASCENT_STATUS);
            int index = 0;
            while (index < god.relics.size() && god.relics.get(index).get() != item) index++;
            String seal = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getStringOr(Relics.SEAL, "");
            if (state == null || !god.name().equals(state.getStringOr("god", ""))
                    || !AscentHud.validSeal(state, god, index, seal)) {
                missing.add(line("seal", name));
            }
        }
        if (item == ARES_SHIELD.get() && !AresShieldItem.isCharged(stack)) missing.add(line("charge", name));
    }

    private static Component line(String key, Object... args) {
        return Component.translatable("olympus.set." + key, args);
    }
}
