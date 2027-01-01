package dev.xylonity.olympus.common.item.ability;

import dev.xylonity.olympus.registry.OlympusItems;
import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.common.entity.CerberusEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

@EventBusSubscriber(modid = Olympus.MOD_ID)
public final class BidentMinionEvents {
    private BidentMinionEvents() { }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Mob deadMob)) return;
        if (deadMob instanceof CerberusEntity) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        final ItemStack weapon = event.getSource().getWeaponItem();
        if (weapon == null || !weapon.is(OlympusItems.HADES_BIDENT.get())
                || !dev.xylonity.olympus.common.ascent.Relics.allowed(player, weapon)) return;
        BidentMinionAbility.recordKill(player, deadMob);
    }

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && BidentMinionAbility.isMinion(event.getEntity())
                && BidentMinionAbility.shouldRejectOnJoin(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEntityLeaveLevel(EntityLeaveLevelEvent event) {
        if (BidentMinionAbility.isMinion(event.getEntity())) {
            BidentMinionAbility.onMinionRemoved(event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onItemToss(ItemTossEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;
        if (event.getEntity().getItem().is(OlympusItems.HADES_BIDENT.get())) {
            BidentMinionAbility.resetWhenDropped(player);
        }
    }

    @SubscribeEvent
    public static void onEntityTickPre(EntityTickEvent.Pre event) {
        if (event.getEntity() instanceof Mob mob && BidentMinionAbility.isMinion(mob)) {
            BidentMinionAbility.syncTarget(mob);
        }
    }

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof Mob mob) BidentMinionAbility.tickMinion(mob);
    }

    @SubscribeEvent
    public static void onTargetChange(LivingChangeTargetEvent event) {
        if (event.getEntity() instanceof CerberusEntity cerberus
                && event.getNewAboutToBeSetTarget() != null
                && BidentMinionAbility.isAlliedMinion(cerberus, event.getNewAboutToBeSetTarget())) {
            event.setNewAboutToBeSetTarget(null);
            return;
        }
        if (!(event.getEntity() instanceof Mob mob)) return;
        if (BidentMinionAbility.isMinion(mob)
                && event.getNewAboutToBeSetTarget() != BidentMinionAbility.getOwnerTarget(mob)) {
            event.setNewAboutToBeSetTarget(null);
        }
    }
}
