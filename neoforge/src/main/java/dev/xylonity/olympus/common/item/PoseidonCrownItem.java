package dev.xylonity.olympus.common.item;

import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.common.util.OlympusTooltip;
import dev.xylonity.olympus.config.OlympusConfig;
import dev.xylonity.olympus.registry.OlympusItems;
import dev.xylonity.olympus.registry.OlympusParticles;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.particles.GeyserParticleOptions;
import dev.xylonity.olympus.registry.OlympusSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import top.theillusivec4.curios.api.CurioAttributeModifiers;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.CuriosSlotTypes;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

public final class PoseidonCrownItem extends Item implements ICurioItem {
    private static final Map<UUID, Integer> BOOST_CHARGE = new HashMap<>();

    public PoseidonCrownItem(final Properties properties) {
        super(properties);
    }

    @Override
    public boolean canEquip(final SlotContext slotContext, final ItemStack stack) {
        return CuriosSlotTypes.Preset.HEAD.id().equals(slotContext.identifier());
    }

    @Override
    public boolean canEquipFromUse(final SlotContext slotContext, final ItemStack stack) {
        return dev.xylonity.olympus.common.ascent.Relics.allowed(slotContext.entity(), stack)
                && canEquip(slotContext, stack) && CuriosApi.getCuriosInventory(slotContext.entity())
                .flatMap(handler -> handler.getStacksHandler(slotContext.identifier()))
                .map(handler -> handler.getStacks().getStackInSlot(slotContext.index()).isEmpty())
                .orElse(false);
    }

    @Override
    public CurioAttributeModifiers getDefaultCurioAttributeModifiers(final ItemStack stack) {
        // Vanilla submerged mining speed defaults to 0.2; Aqua Affinity brings it to 1.0.
        return CurioAttributeModifiers.builder()
                .addModifier(
                        Attributes.SUBMERGED_MINING_SPEED,
                        new AttributeModifier(Olympus.of("poseidon_crown_submerged_mining_speed"), OlympusConfig.INSTANCE.poseidonCrownSubmergedMiningSpeedBonus.get(), AttributeModifier.Operation.ADD_VALUE),
                        CuriosSlotTypes.Preset.HEAD.id()
                )
                .build();
    }

    @Override
    public void appendHoverText(final ItemStack stack, final TooltipContext context, final TooltipDisplay display, final Consumer<Component> tooltip, final TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        OlympusTooltip.append(tooltip, "poseidon_crown", 0x42C7D1,
                OlympusTooltip.ability(1,
                        OlympusTooltip.property("sea_mobs_ignore", OlympusTooltip.enabled(OlympusConfig.INSTANCE.poseidonCrownSeaMobsIgnoreEnabled.get())),
                        OlympusTooltip.property("siren_song_immunity", "✓"),
                        OlympusTooltip.property("mining_fatigue_immunity", OlympusTooltip.enabled(OlympusConfig.INSTANCE.poseidonCrownMiningFatigueImmunityEnabled.get()))
                ),
                OlympusTooltip.ability(2,
                        OlympusTooltip.property("regeneration", OlympusConfig.INSTANCE.poseidonCrownRegenerationEnabled.get()
                                ? OlympusTooltip.roman(OlympusConfig.INSTANCE.poseidonCrownRegenerationLevel.get()) : "✗"),
                        OlympusTooltip.property("strength", OlympusConfig.INSTANCE.poseidonCrownStrengthEnabled.get()
                                ? OlympusTooltip.roman(OlympusConfig.INSTANCE.poseidonCrownStrengthLevel.get()) : "✗"),
                        OlympusTooltip.property("saturation", OlympusTooltip.enabled(OlympusConfig.INSTANCE.poseidonCrownSaturationEnabled.get())),
                        OlympusTooltip.property("bonus_hearts", OlympusTooltip.number(OlympusConfig.INSTANCE.poseidonCrownBonusHealth.get() / 2.0D))
                ),
                OlympusTooltip.ability(3,
                        OlympusTooltip.property("fall_damage_immunity", OlympusTooltip.enabled(OlympusConfig.INSTANCE.poseidonCrownFallImmunityEnabled.get()))
                ),
                OlympusTooltip.ability(4,
                        OlympusTooltip.property("water_boost_charge", OlympusTooltip.seconds(OlympusConfig.INSTANCE.poseidonCrownWaterBoostMaxChargeSeconds.get()))
                ));
    }

    public static boolean isEquipped(final LivingEntity entity) {
        return CuriosApi.getCuriosInventory(entity)
                .flatMap(handler -> handler.findFirstCurio(OlympusItems.POSEIDON_CROWN.get()))
                .map(slot -> dev.xylonity.olympus.common.ascent.Relics.allowed(entity, slot.stack()))
                .orElse(false);
    }

    public static void updateWaterBoost(final ServerPlayer player) {
        final int maxBoostChargeTicks = getMaxBoostChargeTicks();
        final UUID playerId = player.getUUID();
        final int charge = BOOST_CHARGE.getOrDefault(playerId, 0);

        if (!isEquipped(player) || player.getAbilities().flying) {
            BOOST_CHARGE.remove(playerId);
            return;
        }

        if (player.isShiftKeyDown() && (player.onGround() || charge > 0)) {
            final int nextCharge = Math.min(charge + 1, maxBoostChargeTicks);
            BOOST_CHARGE.put(playerId, nextCharge);
        }
        else if (!player.isShiftKeyDown()) {
            BOOST_CHARGE.remove(playerId);
        }
    }

    public static void activateWaterBoost(final ServerPlayer player) {
        final UUID playerId = player.getUUID();
        final int charge = BOOST_CHARGE.getOrDefault(playerId, 0);
        final int maxBoostChargeTicks = getMaxBoostChargeTicks();
        final int minBoostChargeTicks = Math.min(maxBoostChargeTicks, getMinBoostChargeTicks());
        if (!isEquipped(player) || !player.isShiftKeyDown() || charge < minBoostChargeTicks
                || player.getAbilities().flying || player.isInWater() || player.isFallFlying()) {
            return;
        }

        BOOST_CHARGE.remove(playerId);
        final double chargeProgress = maxBoostChargeTicks == minBoostChargeTicks ? 1.0D : (double) (charge - minBoostChargeTicks) / (maxBoostChargeTicks - minBoostChargeTicks);
        final double upwardBoost = OlympusConfig.INSTANCE.poseidonCrownWaterBoostMinUpward.get()
                + chargeProgress * (OlympusConfig.INSTANCE.poseidonCrownWaterBoostMaxUpward.get() - OlympusConfig.INSTANCE.poseidonCrownWaterBoostMinUpward.get());
        final var velocity = player.getDeltaMovement();
        player.setDeltaMovement(velocity.x, Math.max(velocity.y, upwardBoost), velocity.z);
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
        player.fallDistance = 0;

        final ServerLevel level = (ServerLevel) player.level();
        final double x = player.getX();
        final double y = player.getY() + 0.1D;
        final double z = player.getZ();
        final int waterBlocks = chargeProgress < 0.5D ? 1 : 2;
        level.sendParticles(new GeyserParticleOptions(OlympusParticles.POSEIDON_GEYSER.get(), waterBlocks), x, y, z, 1, 0, 0, 0, 0);
        level.playSound(null, x, y, z, OlympusSounds.SPLASH.get(), SoundSource.PLAYERS, 1.0F, 0.75F);
    }

    public static void clearWaterBoost(final ServerPlayer player) {
        BOOST_CHARGE.remove(player.getUUID());
    }

    public static void clearAllState() {
        BOOST_CHARGE.clear();
    }

    private static int getMinBoostChargeTicks() {
        return Math.max(0, OlympusConfig.secondsToTicks(OlympusConfig.INSTANCE.poseidonCrownWaterBoostMinChargeSeconds.get()));
    }

    private static int getMaxBoostChargeTicks() {
        return Math.max(1, OlympusConfig.secondsToTicks(OlympusConfig.INSTANCE.poseidonCrownWaterBoostMaxChargeSeconds.get()));
    }

}
