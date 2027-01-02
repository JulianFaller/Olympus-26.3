package dev.xylonity.olympus.common.ascent;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.Enchantments;

/** Pending chapter items belong to a seat assignment, never to its eventual successor. */
public final class ChapterRewards {
    static final String ID = "olympus:chapter_reward";

    static void earned(ServerPlayer player, God god, int chapter) {
        var data = Pantheon.of(player);
        var seat = data.seat(god);
        if (seat.getBooleanOr("issued" + chapter, false)) return;
        if (chapter == 1 || chapter == 5) {
            seat.putBoolean("issued" + chapter, true);
        } else if ((chapter >= 2 && chapter <= 4) || (chapter >= 6 && chapter <= 9)) {
            seat.putString("pending" + chapter, seat.getStringOr("assignment", "") + "/" + chapter);
            if (player.getInventory().getFreeSlot() < 0) {
                player.sendSystemMessage(Component.translatable("ascent.reward.pending"));
            }
            deliver(player);
        }
        data.setDirty();
    }

    public static void deliver(ServerPlayer player) {
        var data = Pantheon.of(player);
        var god = data.god(player.getUUID());
        if (god == null || !player.isAlive() || player.isSpectator()) return;
        var seat = data.seat(god);
        for (int chapter = 2; chapter <= Math.min(9, Pantheon.step(seat) / 3); chapter++) {
            if (chapter == 5) continue;
            String key = "pending" + chapter;
            String id = seat.getStringOr(key, "");
            if (id.isEmpty() || !id.equals(seat.getStringOr("assignment", "") + "/" + chapter)) continue;
            var inventory = player.getInventory();
            boolean present = false;
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                var stack = inventory.getItem(i);
                if (!stack.isEmpty() && id.equals(stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                        .copyTag().getStringOr(ID, ""))) {
                    present = true;
                    break;
                }
            }
            if (!present && !seat.getBooleanOr("issued" + chapter, false)) {
                if (inventory.getFreeSlot() < 0) return;
                if (chapter >= 6) {
                    if (!DivineArmor.issue(player, god, seat, chapter, id)) return;
                } else if (god == God.POSEIDON && chapter == 4) {
                    var trident = god.rewardStack(3);
                    var enchantments = player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
                    trident.enchant(enchantments.getOrThrow(Enchantments.UNBREAKING), 3);
                    trident.enchant(enchantments.getOrThrow(Enchantments.MENDING), 1);
                    trident.enchant(enchantments.getOrThrow(Enchantments.RIPTIDE), 3);
                    CustomData.update(DataComponents.CUSTOM_DATA, trident, tag -> tag.putString(ID, id));
                    if (!inventory.add(trident)) return;
                } else if (!Relics.issueReward(player, god, chapter - 2, id)) {
                    continue;
                }
            }
            seat.remove(key);
            seat.putBoolean("issued" + chapter, true);
            data.setDirty();
        }
    }

    private ChapterRewards() {}
}
