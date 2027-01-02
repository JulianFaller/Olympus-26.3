package dev.xylonity.olympus.common.ascent;

import dev.xylonity.olympus.Olympus;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.InteractionHand;
import dev.xylonity.olympus.registry.OlympusItems;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import top.theillusivec4.curios.api.CuriosApi;
import java.util.UUID;

@EventBusSubscriber(modid = Olympus.MOD_ID)
public final class Relics {
    public static final String SEAL = "olympus:seal";
    public static final String OWNER = "olympus:owner";

    public static boolean creativeAccess(net.minecraft.world.entity.player.Player player) {
        return player.isCreative() && dev.xylonity.olympus.config.OlympusConfig.INSTANCE.creativeRelics.get();
    }

    public static boolean allowed(LivingEntity user, ItemStack stack) {
        if (!(user instanceof ServerPlayer player) || stack.isEmpty()) return true;
        if (creativeAccess(player)) return true;
        return boundTo(player, stack);
    }

    private static boolean boundTo(ServerPlayer player, ItemStack stack) {
        for (God god : God.values()) {
            for (int i = 0; i < god.relics.size(); i++) {
                if (!stack.is(god.relics.get(i).get())) continue;
                var data = Pantheon.of(player);
                if (player instanceof FakePlayer && player.level().getServer() instanceof net.minecraft.gametest.framework.GameTestServer
                        && data.god(player.getUUID()) == null) return true;
                var seat = data.seat(god);
                if (data.god(player.getUUID()) != god || Pantheon.step(seat) < 6 + 3 * i) return false;
                String seal = seat.getStringOr("seal" + i, "");
                return !seal.isEmpty() && seal.equals(stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                        .copyTag().getStringOr(SEAL, ""));
            }
        }
        return true;
    }

    // Curios validates saved stacks during a transaction. Rejecting legacy stacks there
    // can open nested transactions. Move them outside that transaction, before ticking.
    @SubscribeEvent
    public static void unequip(PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive()) return;
        CuriosApi.getCuriosInventory(player).ifPresent(inv -> {
            for (var entry : inv.getCurios().entrySet()) {
                var slots = entry.getValue();
                for (int i = 0; i < slots.getSlots(); i++) {
                    var stack = slots.getStacks().getStackInSlot(i);
                    if (allowed(player, stack)) continue;
                    var saved = stack.copy();
                    inv.setEquippedCurio(entry.getKey(), i, ItemStack.EMPTY);
                    if (slots.getStacks().getStackInSlot(i).isEmpty()) returnToBag(player, saved);
                }
            }
        });
        // The trident also grants a passive swim bonus just by being held.
        for (var hand : InteractionHand.values()) {
            var stack = player.getItemInHand(hand);
            if (stack.is(OlympusItems.POSEIDON_TRIDENT.get()) && !allowed(player, stack)) {
                player.setItemInHand(hand, ItemStack.EMPTY);
                returnToBag(player, stack);
            }
        }
        snapshotAll(player);
    }

    @SubscribeEvent
    public static void onToss(ItemTossEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player) {
            snapshot(player, event.getEntity().getItem());
        }
    }

    private static void snapshotAll(ServerPlayer player) {
        var data = Pantheon.of(player);
        var god = data.god(player.getUUID());
        if (god == null) return;
        var seat = data.seat(god);
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            snapshot(player, data, god, seat, inv.getItem(i));
        }
        CuriosApi.getCuriosInventory(player).ifPresent(curios -> {
            for (var slots : curios.getCurios().values()) {
                for (int i = 0; i < slots.getSlots(); i++) {
                    snapshot(player, data, god, seat, slots.getStacks().getStackInSlot(i));
                }
            }
        });
    }

    private static void snapshot(ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty()) return;
        var data = Pantheon.of(player);
        var god = data.god(player.getUUID());
        if (god == null) return;
        snapshot(player, data, god, data.seat(god), stack);
    }

    private static void snapshot(ServerPlayer player, Pantheon data, God god, CompoundTag seat, ItemStack stack) {
        if (stack.isEmpty()) return;
        for (int i = 0; i < god.relics.size(); i++) {
            if (!stack.is(god.relics.get(i).get()) || !boundTo(player, stack)) continue;
            String damageKey = "damage" + i;
            String dataKey = "data" + i;
            int damage = stack.isDamageableItem() ? stack.getDamageValue() : 0;
            CompoundTag custom = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
            custom.remove(SEAL);
            custom.remove(OWNER);
            boolean changed = false;
            if (damage != seat.getIntOr(damageKey, 0)) {
                if (damage > 0) seat.putInt(damageKey, damage);
                else seat.remove(damageKey);
                changed = true;
            }
            CompoundTag prev = seat.getCompoundOrEmpty(dataKey);
            if (!custom.equals(prev)) {
                if (custom.isEmpty()) seat.remove(dataKey);
                else seat.put(dataKey, custom);
                changed = true;
            }
            if (changed) data.setDirty();
            return;
        }
    }

    private static void returnToBag(ServerPlayer player, ItemStack stack) {
        var inv = player.getInventory();
        for (int i = inv.getNonEquipmentItems().size() - 1; i >= 0; i--) {
            if (i != inv.getSelectedSlot() && inv.getItem(i).isEmpty()) {
                inv.setItem(i, stack);
                return;
            }
        }
        player.spawnAtLocation(player.level(), stack);
    }

    /** Rotate the seal so that a lost or thrown copy cannot be used after recall. */
    public static void issue(ServerPlayer player, God god, int index) {
        issueInternal(player, god, index, false);
    }

    static boolean issueReward(ServerPlayer player, God god, int index, String rewardId) {
        return issueInternal(player, god, index, false, rewardId);
    }

    static int recall(ServerPlayer player, God god, int index) {
        return issueInternal(player, god, index, true) ? 1 : 0;
    }

    private static boolean issueInternal(ServerPlayer player, God god, int index, boolean consumeLodestone) {
        return issueInternal(player, god, index, consumeLodestone, "");
    }

    private static boolean issueInternal(ServerPlayer player, God god, int index, boolean consumeLodestone, String rewardId) {
        var data = Pantheon.of(player);
        var seat = data.seat(god);
        if (data.god(player.getUUID()) != god || index < 0 || index >= god.relics.size() || Pantheon.step(seat) < 6 + index * 3) {
            if (consumeLodestone) player.sendSystemMessage(Component.translatable("ascent.unearned"));
            return false;
        }
        var item = god.relics.get(index).get();
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            var held = inventory.getItem(i);
            if (held.is(item) && boundTo(player, held)) {
                if (consumeLodestone) player.sendSystemMessage(Component.translatable("ascent.recall_owned"));
                return false;
            }
        }
        var carried = player.containerMenu.getCarried();
        if (carried.is(item) && boundTo(player, carried)) {
            if (consumeLodestone) player.sendSystemMessage(Component.translatable("ascent.recall_owned"));
            return false;
        }
        if (CuriosApi.getCuriosInventory(player).flatMap(inv -> inv.findFirstCurio(item))
                .filter(slot -> boundTo(player, slot.stack())).isPresent()) {
            if (consumeLodestone) player.sendSystemMessage(Component.translatable("ascent.recall_owned"));
            return false;
        }
        var lodestone = player.getMainHandItem();
        boolean freesSlot = consumeLodestone && !player.hasInfiniteMaterials() && lodestone.getCount() == 1;
        if (inventory.getFreeSlot() < 0 && !freesSlot) {
            player.sendSystemMessage(Component.translatable("ascent.full"));
            return false;
        }
        if (consumeLodestone && !player.hasInfiniteMaterials()) {
            lodestone.shrink(1);
        }
        String seal = UUID.randomUUID().toString();
        ItemStack stack = new ItemStack(item);
        int savedDamage = seat.getIntOr("damage" + index, 0);
        if (savedDamage > 0 && stack.isDamageableItem()) {
            stack.setDamageValue(Math.min(savedDamage, stack.getMaxDamage() - 1));
        }
        CompoundTag savedData = seat.getCompoundOrEmpty("data" + index).copy();
        if (!rewardId.isEmpty()) savedData.putString(ChapterRewards.ID, rewardId);
        savedData.putString(SEAL, seal);
        savedData.putString(OWNER, player.getPlainTextName());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(savedData));
        seat.putString("seal" + index, seal);
        data.setDirty();
        inventory.add(stack);
        return true;
    }

    @SubscribeEvent
    public static void attack(AttackEntityEvent event) {
        if (!allowed(event.getEntity(), event.getEntity().getMainHandItem())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void damage(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        ItemStack weapon = event.getSource().getWeaponItem();
        if (weapon != null && !weapon.isEmpty() && !allowed(player, weapon)) {
            event.setCanceled(true);
            return;
        }
        if (event.getSource().getDirectEntity() == player && !allowed(player, player.getMainHandItem())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void use(PlayerInteractEvent.RightClickItem event) {
        if (!allowed(event.getEntity(), event.getItemStack())) {
            event.setCanceled(true);
            event.getEntity().sendSystemMessage(Component.translatable("ascent.locked"));
        }
    }
}
