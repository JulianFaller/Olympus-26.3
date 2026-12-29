package dev.xylonity.olympus.common.event;

import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.common.item.AresHelmetItem;
import dev.xylonity.olympus.common.item.AresShieldItem;
import dev.xylonity.olympus.common.item.HelmetOfHadesItem;
import dev.xylonity.olympus.common.item.HermesSandalsItem;
import dev.xylonity.olympus.common.item.ability.BidentMinionAbility;
import dev.xylonity.olympus.config.OlympusConfig;
import dev.xylonity.olympus.registry.OlympusAttachments;
import dev.xylonity.olympus.registry.OlympusItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = Olympus.MOD_ID)
public final class ArtifactSets {
    private static final OlympusConfig CONFIG = OlympusConfig.INSTANCE;
    private static final String HEAT = "olympus:icarus_heat";

    private ArtifactSets() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onKill(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)
                || !(event.getEntity() instanceof Enemy) || BidentMinionAbility.isMinion(event.getEntity())) return;
        if (!CONFIG.synergiesEnabled.get() || !player.getMainHandItem().is(OlympusItems.SPEAR_OF_ARES.get())
                || !dev.xylonity.olympus.common.ascent.Relics.allowed(player, player.getMainHandItem())
                || !dev.xylonity.olympus.common.ascent.Relics.allowed(player, player.getOffhandItem())
                || !AresShieldItem.isCharged(player.getOffhandItem()) || !AresHelmetItem.isEquipped(player)) return;
        int ticks = CONFIG.bloodlustSeconds.get() * 20;
        player.addEffect(new MobEffectInstance(MobEffects.SPEED, ticks, 1));
        player.addEffect(new MobEffectInstance(MobEffects.HASTE, ticks, 1));
        player.heal(4);
        player.sendSystemMessage(Component.translatable("olympus.set.bloodlust"), true);
    }

    public static void summonArmy(ServerPlayer player) {
        if (!CONFIG.synergiesEnabled.get() || !player.getOffhandItem().is(OlympusItems.AMULET_OF_HADES.get())
                || !dev.xylonity.olympus.common.ascent.Relics.allowed(player, player.getOffhandItem())
                || !HelmetOfHadesItem.isEquipped(player)) return;
        for (int i = 1; i < CONFIG.armySize.get(); i++) {
            if (BidentMinionAbility.summon(player, i) != BidentMinionAbility.Result.SUMMONED) break;
        }
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        boolean active = player.isAlive() && !player.isSpectator();
        boolean wearingWings = player.getItemBySlot(EquipmentSlot.CHEST).is(OlympusItems.ICARUS_WINGS.get());
        boolean thrust = active && wearingWings && fly(player);
        if ((!active || !wearingWings) && player.getPersistentData().contains(HEAT)) {
            player.getPersistentData().remove(HEAT);
        }
        if (thrust != player.hasData(OlympusAttachments.ICARUS_THRUST)) {
            if (thrust) player.setData(OlympusAttachments.ICARUS_THRUST, true);
            else player.removeData(OlympusAttachments.ICARUS_THRUST);
        }
    }

    private static boolean fly(ServerPlayer player) {
        int max = CONFIG.icarusHeatSeconds.get() * 20;
        int heat = player.getPersistentData().getIntOr(HEAT, 0);
        boolean high = player.isFallFlying() && player.getY() >= CONFIG.icarusHeatHeight.get();
        if (heat == 0 && !player.isFallFlying()) return false;
        if (heat > 0 || high) {
            heat = Math.clamp(heat + (high ? 1 : -2), 0, max);
            if (heat > 0) player.getPersistentData().putInt(HEAT, heat);
            else player.getPersistentData().remove(HEAT);
        }
        if (!player.isFallFlying()) return false;
        if (heat >= max) {
            // Melt the equipped pair even with Unbreaking. A replacement starts cold.
            player.getPersistentData().remove(HEAT);
            var wings = player.getItemBySlot(EquipmentSlot.CHEST);
            player.onEquippedItemBroken(wings.split(1), EquipmentSlot.CHEST);
            player.stopFallFlying();
            player.setDeltaMovement(0, Math.min(-0.65, player.getDeltaMovement().y), 0);
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
            player.sendOverlayMessage(Component.translatable("olympus.icarus.broken"));
            player.level().sendParticles(ParticleTypes.FLAME, player.getX(), player.getY(), player.getZ(), 30, 0.6, 0.25, 0.6, 0.08);
            return false;
        }
        if (heat > 0 && player.tickCount % 10 == 0) {
            player.sendSystemMessage(Component.translatable("olympus.icarus.heat", heat * 100 / max), true);
            player.level().sendParticles(ParticleTypes.FLAME, player.getX(), player.getY(), player.getZ(), 4, 0.3, 0.1, 0.3, 0.02);
        }
        if (!player.getLastClientInput().jump()) return false;
        if (player.tickCount % 2 != 0) return true;
        boolean swift = CONFIG.synergiesEnabled.get() && HermesSandalsItem.findEquippedSandals(player);
        double speed = CONFIG.icarusSpeed.get() * (swift ? CONFIG.hermesBoost.get() : 1);
        player.setDeltaMovement(player.getLookAngle().scale(speed));
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
        if (swift) player.level().sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY(), player.getZ(), 2, 0.2, 0.1, 0.2, 0.01);
        return true;
    }
}
