package dev.xylonity.olympus.client;

import dev.xylonity.olympus.common.ascent.God;
import dev.xylonity.olympus.common.item.AphroditeLyreItem;
import dev.xylonity.olympus.common.item.AresHelmetItem;
import dev.xylonity.olympus.common.item.PoseidonCrownItem;
import dev.xylonity.olympus.config.OlympusConfig;
import dev.xylonity.olympus.registry.OlympusItems;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class AbilityCharge {
    private static final OlympusConfig CONFIG = OlympusConfig.INSTANCE;
    private static final int THROW_THRESHOLD_TICKS = 10;

    public record State(ItemStack icon, Component label, float progress, float minThreshold, boolean ready, int color) {}

    private static Player trackedPlayer;
    private static Item sneakItem;
    private static int prevSneakCharge;
    private static int sneakCharge;

    private AbilityCharge() {}

    static void clear() {
        trackedPlayer = null;
        sneakItem = null;
        prevSneakCharge = 0;
        sneakCharge = 0;
    }

    static void onLaunchTriggered(Player player) {
        if (sneakItem == null || player == null || player.getAbilities().flying || player.isInWater() || player.isFallFlying()) {
            return;
        }
        boolean ares = sneakItem == OlympusItems.ARES_HELMET.get();
        int maxTicks = maxSneakTicks(ares);
        int minTicks = minSneakTicks(ares, maxTicks);
        if (sneakCharge >= minTicks) {
            prevSneakCharge = 0;
            sneakCharge = 0;
        }
    }

    static void tick(Minecraft client) {
        if (client.isPaused()) return;
        var player = client.player;
        if (player == null || !player.isAlive() || player.isSpectator()) {
            clear();
            return;
        }
        if (player != trackedPlayer) {
            clear();
            trackedPlayer = player;
        }
        boolean ares = AresHelmetItem.isEquipped(player);
        boolean poseidon = !ares && PoseidonCrownItem.isEquipped(player);
        Item active = ares ? OlympusItems.ARES_HELMET.get() : poseidon ? OlympusItems.POSEIDON_CROWN.get() : null;
        if (active == null || player.getAbilities().flying) {
            sneakItem = null;
            prevSneakCharge = 0;
            sneakCharge = 0;
            return;
        }
        if (active != sneakItem) {
            sneakItem = active;
            prevSneakCharge = 0;
            sneakCharge = 0;
        }
        int maxTicks = maxSneakTicks(ares);
        prevSneakCharge = sneakCharge;
        if (player.isShiftKeyDown() && (player.onGround() || sneakCharge > 0)) {
            sneakCharge = Math.min(sneakCharge + 1, maxTicks);
        } else if (!player.isShiftKeyDown()) {
            prevSneakCharge = 0;
            sneakCharge = 0;
        }
    }

    public static State current(Player player, float partialTick) {
        if (player == null) return null;
        if (player.isUsingItem()) {
            var using = usingState(player, player.getUseItem(), player.getTicksUsingItem(), partialTick);
            if (using != null) return using;
        }
        if (sneakCharge > 0 && sneakItem != null && player == trackedPlayer) {
            boolean ares = sneakItem == OlympusItems.ARES_HELMET.get();
            int maxTicks = maxSneakTicks(ares);
            int minTicks = minSneakTicks(ares, maxTicks);
            float smooth = Mth.lerp(partialTick, prevSneakCharge, sneakCharge);
            float progress = Math.clamp(smooth / maxTicks, 0f, 1f);
            float threshold = minTicks > 0 && minTicks < maxTicks ? (float) minTicks / maxTicks : 0f;
            boolean ready = sneakCharge >= minTicks && !player.isInWater() && !player.isFallFlying();
            Component label = Component.translatable(ares ? "olympus.charge.ares_leap" : "olympus.charge.poseidon_surge");
            return new State(sneakItem.getDefaultInstance(), label, progress, threshold, ready,
                    ares ? God.ARES.color() : God.POSEIDON.color());
        }
        return null;
    }

    private static State usingState(Player player, ItemStack stack, int useTicks, float partialTick) {
        float smooth = useTicks + partialTick;
        if (stack.is(OlympusItems.AMULET_OF_HADES.get()) && player.level().dimension().equals(Level.OVERWORLD)) {
            int maxTicks = Math.max(1, OlympusConfig.secondsToTicks(CONFIG.amuletOfHadesChannelSeconds.get()));
            return new State(stack, stack.getHoverName(), Math.clamp(smooth / maxTicks, 0f, 1f), 0f,
                    useTicks >= maxTicks, God.HADES.color());
        }
        if (stack.is(OlympusItems.HADES_BIDENT.get()) && !player.isShiftKeyDown()) {
            int maxTicks = Math.max(1, OlympusConfig.secondsToTicks(CONFIG.hadesBidentSummonChargeSeconds.get()));
            return new State(stack, stack.getHoverName(), Math.clamp(smooth / maxTicks, 0f, 1f), 0f,
                    useTicks >= maxTicks, God.HADES.color());
        }
        if (stack.is(OlympusItems.THUNDERBOLT.get())) {
            return new State(stack, stack.getHoverName(), Math.clamp(smooth / THROW_THRESHOLD_TICKS, 0f, 1f), 0f,
                    useTicks >= THROW_THRESHOLD_TICKS, God.ZEUS.color());
        }
        if (stack.is(OlympusItems.POSEIDON_TRIDENT.get())) {
            return new State(stack, stack.getHoverName(), Math.clamp(smooth / THROW_THRESHOLD_TICKS, 0f, 1f), 0f,
                    useTicks >= THROW_THRESHOLD_TICKS, God.POSEIDON.color());
        }
        if (stack.is(OlympusItems.SPEAR_OF_ARES.get())) {
            return new State(stack, stack.getHoverName(), Math.clamp(smooth / THROW_THRESHOLD_TICKS, 0f, 1f), 0f,
                    useTicks >= THROW_THRESHOLD_TICKS, God.ARES.color());
        }
        if (stack.is(OlympusItems.APHRODITE_LYRE.get())) {
            int maxTicks = AphroditeLyreItem.DURATION_TICKS;
            return new State(stack, stack.getHoverName(), Math.clamp(smooth / maxTicks, 0f, 1f), 0f,
                    false, 0xFF9ED2);
        }
        return null;
    }

    private static int maxSneakTicks(boolean ares) {
        double seconds = ares ? CONFIG.aresHelmetLaunchMaxChargeSeconds.get()
                : CONFIG.poseidonCrownWaterBoostMaxChargeSeconds.get();
        return Math.max(1, OlympusConfig.secondsToTicks(seconds));
    }

    private static int minSneakTicks(boolean ares, int maxTicks) {
        double seconds = ares ? CONFIG.aresHelmetLaunchMinChargeSeconds.get()
                : CONFIG.poseidonCrownWaterBoostMinChargeSeconds.get();
        return Math.min(maxTicks, OlympusConfig.secondsToTicks(seconds));
    }
}
