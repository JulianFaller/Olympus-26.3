package dev.xylonity.olympus.common.item;

import dev.xylonity.olympus.common.util.OlympusTooltip;
import dev.xylonity.olympus.config.OlympusConfig;
import dev.xylonity.olympus.registry.OlympusItems;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.CuriosSlotTypes;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

public final class AresHelmetItem extends Item implements ICurioItem {
    private static final Map<UUID, Integer> LAUNCH_CHARGE = new HashMap<>();
    private static final Map<UUID, Integer> LAUNCH_FALL_PROTECTION_TICKS = new HashMap<>();
    private static final Set<UUID> LAUNCH_LEFT_GROUND = new HashSet<>();

    public AresHelmetItem(final Properties properties) {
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
    public void appendHoverText(final ItemStack stack, final TooltipContext context, final TooltipDisplay display, final Consumer<Component> tooltip, final TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        OlympusTooltip.append(tooltip, "ares_helmet", 0xB84A3B,
                OlympusTooltip.ability(1,
                        OlympusTooltip.property("strength", OlympusConfig.INSTANCE.aresHelmetStrengthEnabled.get()
                                ? OlympusTooltip.roman(OlympusConfig.INSTANCE.aresHelmetStrengthLevel.get()) : "✗"),
                        OlympusTooltip.property("regeneration", OlympusConfig.INSTANCE.aresHelmetRegenerationEnabled.get()
                                ? OlympusTooltip.roman(OlympusConfig.INSTANCE.aresHelmetRegenerationLevel.get()) : "✗"),
                        OlympusTooltip.property("speed", OlympusConfig.INSTANCE.aresHelmetSpeedEnabled.get()
                                ? OlympusTooltip.roman(OlympusConfig.INSTANCE.aresHelmetSpeedLevel.get()) : "✗"),
                        OlympusTooltip.property("jump_boost", OlympusConfig.INSTANCE.aresHelmetJumpBoostEnabled.get()
                                ? OlympusTooltip.roman(OlympusConfig.INSTANCE.aresHelmetJumpBoostLevel.get()) : "✗")
                ),
                OlympusTooltip.ability(2,
                        OlympusTooltip.property("launch_charge", OlympusTooltip.seconds(OlympusConfig.INSTANCE.aresHelmetLaunchMaxChargeSeconds.get()))
                ));
    }

    public static boolean isEquipped(final LivingEntity entity) {
        return CuriosApi.getCuriosInventory(entity)
                .flatMap(handler -> handler.findFirstCurio(OlympusItems.ARES_HELMET.get()))
                .map(slot -> dev.xylonity.olympus.common.ascent.Relics.allowed(entity, slot.stack()))
                .orElse(false);
    }

    public static void updateLaunchCharge(final ServerPlayer player) {
        final int maxChargeTicks = Math.max(1, OlympusConfig.secondsToTicks(OlympusConfig.INSTANCE.aresHelmetLaunchMaxChargeSeconds.get()));
        final int minChargeTicks = Math.min(maxChargeTicks, OlympusConfig.secondsToTicks(OlympusConfig.INSTANCE.aresHelmetLaunchMinChargeSeconds.get()));
        final UUID playerId = player.getUUID();
        final int charge = LAUNCH_CHARGE.getOrDefault(playerId, 0);

        if (!isEquipped(player) || player.getAbilities().flying) {
            LAUNCH_CHARGE.remove(playerId);
            return;
        }

        if (player.isShiftKeyDown() && (player.onGround() || charge > 0)) {
            final int nextCharge = Math.min(charge + 1, maxChargeTicks);
            LAUNCH_CHARGE.put(playerId, nextCharge);
            if (nextCharge >= maxChargeTicks && charge < maxChargeTicks) {
                spawnMaximumChargeParticles(player);
            }
            else if (nextCharge < maxChargeTicks && nextCharge % 4 == 0) {
                spawnChargeParticles(player, nextCharge);
            }
            else if (nextCharge >= maxChargeTicks && player.level().getGameTime() % 4 == 0) {
                spawnMaximumChargePulse(player);
            }
        }
        else if (!player.isShiftKeyDown()) {
            LAUNCH_CHARGE.remove(playerId);
        }
    }

    public static void activateLaunch(final ServerPlayer player) {
        final UUID playerId = player.getUUID();
        final int charge = LAUNCH_CHARGE.getOrDefault(playerId, 0);
        final int maxChargeTicks = Math.max(1, OlympusConfig.secondsToTicks(OlympusConfig.INSTANCE.aresHelmetLaunchMaxChargeSeconds.get()));
        final int minChargeTicks = Math.min(maxChargeTicks, OlympusConfig.secondsToTicks(OlympusConfig.INSTANCE.aresHelmetLaunchMinChargeSeconds.get()));
        if (!isEquipped(player) || !player.isShiftKeyDown() || charge < minChargeTicks
                || player.getAbilities().flying || player.isInWater() || player.isFallFlying()) {
            return;
        }

        LAUNCH_CHARGE.remove(playerId);
        final double chargeProgress = maxChargeTicks == minChargeTicks ? 1.0D : (double) (charge - minChargeTicks) / (maxChargeTicks - minChargeTicks);
        final double upwardBoost = OlympusConfig.INSTANCE.aresHelmetLaunchMinUpwardBoost.get()
                + chargeProgress * (OlympusConfig.INSTANCE.aresHelmetLaunchMaxUpwardBoost.get() - OlympusConfig.INSTANCE.aresHelmetLaunchMinUpwardBoost.get());
        final double forwardBoost = OlympusConfig.INSTANCE.aresHelmetLaunchMinForwardBoost.get()
                + chargeProgress * (OlympusConfig.INSTANCE.aresHelmetLaunchMaxForwardBoost.get() - OlympusConfig.INSTANCE.aresHelmetLaunchMinForwardBoost.get());
        final double yawRadians = Math.toRadians(player.getYRot());
        final double forwardX = -Math.sin(yawRadians);
        final double forwardZ = Math.cos(yawRadians);
        final var velocity = player.getDeltaMovement();
        player.setDeltaMovement(
                velocity.x + forwardX * forwardBoost,
                Math.max(velocity.y, upwardBoost),
                velocity.z + forwardZ * forwardBoost
        );
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
        player.fallDistance = 0;
        LAUNCH_FALL_PROTECTION_TICKS.put(playerId, 0);
        LAUNCH_LEFT_GROUND.remove(playerId);
    }

    public static boolean hasLaunchFallProtection(final ServerPlayer player) {
        return LAUNCH_FALL_PROTECTION_TICKS.containsKey(player.getUUID());
    }

    public static void updateLaunchFallProtection(final ServerPlayer player) {
        final UUID playerId = player.getUUID();
        final Integer ticks = LAUNCH_FALL_PROTECTION_TICKS.get(playerId);
        if (ticks == null) {
            return;
        }

        if (!player.isAlive() || player.isSpectator() || player.getAbilities().flying
                || player.isInWater() || player.isInLava() || player.onClimbable()
                || player.isFallFlying() || player.isPassenger()) {
            clearLaunchFallProtection(player);
            return;
        }

        if (!player.onGround()) {
            LAUNCH_LEFT_GROUND.add(playerId);
            LAUNCH_FALL_PROTECTION_TICKS.put(playerId, ticks + 1);
        }
        else if (LAUNCH_LEFT_GROUND.contains(playerId) || ticks >= 5) {
            clearLaunchFallProtection(player);
        }
        else {
            LAUNCH_FALL_PROTECTION_TICKS.put(playerId, ticks + 1);
        }
    }

    public static void clearLaunchFallProtection(final ServerPlayer player) {
        LAUNCH_FALL_PROTECTION_TICKS.remove(player.getUUID());
        LAUNCH_LEFT_GROUND.remove(player.getUUID());
    }

    public static void clearLaunchCharge(final ServerPlayer player) {
        LAUNCH_CHARGE.remove(player.getUUID());
        clearLaunchFallProtection(player);
    }

    public static void clearAllState() {
        LAUNCH_CHARGE.clear();
        LAUNCH_FALL_PROTECTION_TICKS.clear();
        LAUNCH_LEFT_GROUND.clear();
    }

    private static void spawnChargeParticles(final ServerPlayer player, final int charge) {
        final ServerLevel level = (ServerLevel) player.level();
        final int particleCount = 1 + charge / 8;
        level.sendParticles(
                ParticleTypes.END_ROD,
                player.getX(), player.getY() + player.getBbHeight() * 0.5D, player.getZ(),
                particleCount,
                0.3D, player.getBbHeight() * 0.4D, 0.3D,
                0.015D
        );
    }

    private static void spawnMaximumChargeParticles(final ServerPlayer player) {
        final ServerLevel level = (ServerLevel) player.level();
        final double y = player.getY() + player.getBbHeight() * 0.5D;
        level.sendParticles(ParticleTypes.FLAME, player.getX(), y, player.getZ(), 18, 0.45D, player.getBbHeight() * 0.5D, 0.45D, 0.025D);
        level.sendParticles(ParticleTypes.END_ROD, player.getX(), y, player.getZ(), 10, 0.4D, player.getBbHeight() * 0.5D, 0.4D, 0.02D);
    }

    private static void spawnMaximumChargePulse(final ServerPlayer player) {
        final ServerLevel level = (ServerLevel) player.level();
        level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + player.getBbHeight() * 0.5D, player.getZ(), 4, 0.3D, player.getBbHeight() * 0.4D, 0.3D, 0.015D);
    }
}
