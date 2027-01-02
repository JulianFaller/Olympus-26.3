package dev.xylonity.olympus.client;

import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.common.ascent.AscentView;
import dev.xylonity.olympus.common.ascent.God;
import dev.xylonity.olympus.common.ascent.Relics;
import dev.xylonity.olympus.common.event.ArtifactSets;
import dev.xylonity.olympus.common.item.AmuletOfHadesItem;
import dev.xylonity.olympus.common.item.SpearOfAresItem;
import dev.xylonity.olympus.config.OlympusConfig;
import dev.xylonity.olympus.registry.OlympusAttachments;
import dev.xylonity.olympus.registry.OlympusItems;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = Olympus.MOD_ID, value = Dist.CLIENT)
public final class AscentHud {
    private static final OlympusConfig CONFIG = OlympusConfig.INSTANCE;
    private static final int WHITE = 0xfff1f5ff;

    static void update(Minecraft client, CompoundTag state) {
        var old = client.player.getData(OlympusAttachments.ASCENT_STATUS);
        client.player.setData(OlympusAttachments.ASCENT_STATUS, state);
        for (God god : God.values()) {
            String key = "id_" + god.id();
            if (!old.getStringOr(key, "").equals(state.getStringOr(key, ""))) {
                client.level.players().forEach(Player::refreshDisplayName);
                break;
            }
        }
    }

    @SubscribeEvent
    public static void name(PlayerEvent.NameFormat event) {
        if (!event.getEntity().level().isClientSide()) return;
        var local = Minecraft.getInstance().player;
        if (local == null) return;
        var state = local.getData(OlympusAttachments.ASCENT_STATUS);
        for (God god : God.values()) {
            if (event.getEntity().getStringUUID().equals(state.getStringOr("id_" + god.id(), ""))) {
                event.setDisplayname(event.getDisplayname().copy().withColor(god.color()));
                return;
            }
        }
    }

    static boolean validSeal(CompoundTag state, God god, int index, String seal) {
        return !seal.isEmpty() && state != null
                && AscentView.fingerprint(seal).equals(state.getStringOr(god.id() + index, ""));
    }

    public static void relicTooltip(Player player, ItemStack stack, List<Component> tips) {
        for (God god : God.values()) {
            for (int i = 0; i < god.relics.size(); i++) {
                if (!stack.is(god.relics.get(i).get())) continue;
                var state = player.getExistingDataOrNull(OlympusAttachments.ASCENT_STATUS);
                var tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
                String seal = tag.getStringOr(Relics.SEAL, "");
                boolean valid = validSeal(state, god, i, seal);
                String owner = valid ? state.getStringOr(god.id(), "") : tag.getStringOr(Relics.OWNER, "");
                tips.add(Component.translatable("ascent.owner", owner.isEmpty() ? "—" : owner).withColor(god.color()));
                String status = seal.isEmpty() ? "none" : state == null ? "pending" : valid ? "valid" : "invalid";
                if (!valid || Minecraft.getInstance().hasShiftDown()) {
                    tips.add(Component.translatable("ascent.seal." + status).withStyle(valid ? ChatFormatting.GREEN : ChatFormatting.GRAY));
                }
                if (Relics.creativeAccess(player)) {
                    tips.add(Component.translatable("ascent.creative").withStyle(ChatFormatting.AQUA));
                }
                return;
            }
        }
    }

    public record RelicCooldown(ItemStack item, long ticks, int color, int slot, int row) {}

    private record ReadySnapshot(Player player, God god, boolean creative, long time, long gift, long ultimate,
                                 List<RelicCooldown> relics) {
        boolean finishedSince(ReadySnapshot old) {
            if (old == null || player != old.player || god != old.god || creative != old.creative || time < old.time) {
                return false;
            }
            if (gift == old.gift && old.time < gift && gift <= time) return true;
            if (ultimate == old.ultimate && old.time < ultimate && ultimate <= time) return true;
            for (var previous : old.relics) {
                var item = previous.item().getItem();
                if (relics.stream().anyMatch(current -> current.item().is(item))) continue;
                // A spear's special cooldown lives on the stack and disappears from the HUD when dropped.
                if (item == OlympusItems.SPEAR_OF_ARES.get() && previous.ticks() > time - old.time
                        && !player.getOffhandItem().is(item)
                        && player.getInventory().getNonEquipmentItems().stream().noneMatch(stack -> stack.is(item))) continue;
                return true;
            }
            return false;
        }
    }

    private static ReadySnapshot previousReady;

    static void clearReadySound() {
        previousReady = null;
    }

    static void tickReadySound(Minecraft client) {
        var player = client.player;
        if (!HudLayout.readySound || player == null || !player.isAlive() || player.isSpectator()) {
            clearReadySound();
            return;
        }
        if (client.isPaused()) return;
        var state = player.getData(OlympusAttachments.ASCENT_STATUS);
        God god = state.contains("god") ? God.valueOf(state.getStringOr("god", "")) : null;
        int step = state.getIntOr("step", 0);
        boolean creative = Relics.creativeAccess(player);
        long now = player.level().getGameTime();
        var current = new ReadySnapshot(player, god, creative, now,
                step >= 3 ? state.getLongOr("gift", 0) : 0,
                step >= God.ASCENT ? state.getLongOr("ultimate", 0) : 0,
                cooldowns(player, god, creative, now));
        if (current.finishedSince(previousReady) && ClientPreferences.warnings > 0) {
            player.playSound(SoundEvents.NOTE_BLOCK_CHIME.value(), 0.45f * ClientPreferences.warnings / 100f, 1.4f);
        }
        previousReady = current;
    }

    public static List<RelicCooldown> cooldowns(Player player, God god, boolean creative, long now) {
        var result = new ArrayList<RelicCooldown>();
        // The chosen path occupies the editor slots. Creative access adds a row per other god.
        God primary = god == null ? God.ZEUS : god;
        for (God path : God.values()) {
            if (path != god && !creative) continue;
            int row = path == primary ? 0 : path.ordinal() + (path.ordinal() < primary.ordinal() ? 1 : 0);
            for (int slot = 0; slot < path.relics.size(); slot++) {
                var item = path.relics.get(slot).get().getDefaultInstance();
                long ticks = remaining(player, item, now);
                if (ticks > 0) result.add(new RelicCooldown(item, ticks, path.color(), slot, row));
            }
        }
        return result;
    }

    public static boolean active(CompoundTag state, long now, boolean relicCooling) {
        if (relicCooling || state.getBooleanOr("combat", false)) return true;
        int step = state.getIntOr("step", 0);
        return step >= 3 && state.getLongOr("gift", 0) > now
                || step >= God.ASCENT && state.getLongOr("ultimate", 0) > now;
    }

    static void draw(GuiGraphicsExtractor g, DeltaTracker delta) {
        var mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null || player.isSpectator() || !player.isAlive() || mc.gui.screen() != null || mc.gui.hud.isHidden()) return;
        DiscoveryTitle.draw(g, player.tickCount);
        DamageNumbers.draw(g, player.tickCount);
        var stun = player.getEffect(dev.xylonity.olympus.registry.OlympusMobEffects.LIGHTNING_STUN);
        if (stun != null) {
            var stunText = stun.isInfiniteDuration()
                    ? Component.translatable("effect.olympus.lightning_stun")
                    : Component.translatable("olympus.stunned", Math.max(1, (stun.getDuration() + 19) / 20));
            g.centeredText(mc.font, stunText, g.guiWidth() / 2, g.guiHeight() / 2 + 17, ClientPreferences.danger());
        }
        var charge = AbilityCharge.current(player, delta.getGameTimeDeltaPartialTick(false));
        if (charge != null && HudLayout.CHARGE.shown(true)) {
            var box = HudLayout.CHARGE.preview(g.guiWidth(), g.guiHeight());
            box.begin(g);
            drawCharge(g, charge);
            box.end(g);
        }
        var state = player.getData(OlympusAttachments.ASCENT_STATUS);
        God god = state.contains("god") ? God.valueOf(state.getStringOr("god", "")) : null;
        int step = state.getIntOr("step", 0);
        long now = player.level().getGameTime();
        boolean creative = Relics.creativeAccess(player);
        var cooldowns = cooldowns(player, god, creative, now);
        boolean active = active(state, now, !cooldowns.isEmpty());
        boolean inCombat = state.getBooleanOr("combat", false);
        int army = state.getIntOr("army", 0);
        int minions = state.getIntOr("minions", 0);
        boolean showHeat = false;
        var wings = player.getItemBySlot(EquipmentSlot.CHEST);
        if (HudLayout.HEAT.shown(active) && wings.is(OlympusItems.ICARUS_WINGS.get())) {
            int heat = ArtifactSets.heat(wings);
            if (heat > 0 || player.isFallFlying()) {
                showHeat = true;
                var box = HudLayout.HEAT.preview(g.guiWidth(), g.guiHeight());
                box.begin(g);
                flightPanel(g, heat, player.isFallFlying(), player.getBlockY(), player.getDeltaMovement().length() * 20);
                box.end(g);
            }
        }
        if (HudLayout.QUEST.shown(active) && god != null && step >= 0 && step < God.STEPS && state.getBooleanOr("tracker", true)) tracker(g, player, state, god, step);
        boolean summons = army + minions > 0;
        if (summons && HudLayout.SUMMONS.shown(true)) {
            var box = HudLayout.SUMMONS.bounds(g.guiWidth(), g.guiHeight(), 12, showHeat);
            box.begin(g);
            drawSummons(g, army, minions);
            box.end(g);
        }
        if (god != null && step >= 3) {
            long giftRem = state.getLongOr("gift", 0) - now;
            if (HudLayout.GIFT.shown(inCombat || giftRem > 0)) {
                var box = HudLayout.GIFT.bounds(g.guiWidth(), g.guiHeight(), 20, showHeat);
                box.begin(g);
                icon(g, 0, 0, Items.GLOWSTONE_DUST.getDefaultInstance(), giftRem,
                        AscentScreen.GIFT.getTranslatedKeyMessage(), god.color(), HudLayout.GIFT);
                box.end(g);
            }
            if (step >= God.ASCENT) {
                long ultRem = state.getLongOr("ultimate", 0) - now;
                if (HudLayout.ULTIMATE.shown(inCombat || ultRem > 0)) {
                    var box = HudLayout.ULTIMATE.bounds(g.guiWidth(), g.guiHeight(), 20, showHeat);
                    box.begin(g);
                    icon(g, 0, 0, Items.NETHER_STAR.getDefaultInstance(), ultRem,
                            AscentScreen.ULTIMATE.getTranslatedKeyMessage(), god.color(), HudLayout.ULTIMATE);
                    box.end(g);
                }
            }
        }
        HudLayout[] relicSlots = {HudLayout.RELIC_1, HudLayout.RELIC_2, HudLayout.RELIC_3};
        for (var cooldown : cooldowns) {
            var slot = relicSlots[cooldown.slot()];
            if (!slot.shown(true)) continue;
            var box = slot.bounds(g.guiWidth(), g.guiHeight(), 20, showHeat);
            box.begin(g);
            int y = -22 * cooldown.row();
            if (cooldown.row() > 0 && summons && HudLayout.SUMMONS.shown(true)) y -= 14;
            icon(g, 0, y, cooldown.item(), cooldown.ticks(), Component.empty(), cooldown.color(), slot);
            box.end(g);
        }
    }

    static void preview(GuiGraphicsExtractor g, HudLayout part) {
        var player = Minecraft.getInstance().player;
        God previewGod = God.ZEUS;
        if (player != null) {
            var state = player.getExistingDataOrNull(OlympusAttachments.ASCENT_STATUS);
            if (state != null && state.contains("god")) previewGod = God.valueOf(state.getStringOr("god", "ZEUS"));
        }
        switch (part) {
            case GIFT -> icon(g, 0, 0, Items.GLOWSTONE_DUST.getDefaultInstance(), 0,
                    AscentScreen.GIFT.getTranslatedKeyMessage(), previewGod.color(), part);
            case ULTIMATE -> icon(g, 0, 0, Items.NETHER_STAR.getDefaultInstance(), 1400,
                    Component.empty(), previewGod.color(), part);
            case RELIC_1, RELIC_2, RELIC_3 -> {
                int slot = part.ordinal() - HudLayout.RELIC_1.ordinal();
                var item = slot < previewGod.relics.size() ? previewGod.relics.get(slot).get().getDefaultInstance() : ItemStack.EMPTY;
                icon(g, 0, 0, item, item.isEmpty() ? 0 : 80 + slot * 100, Component.empty(), previewGod.color(), part);
            }
            case SUMMONS -> drawSummons(g, 14, 3);
            case CHARGE -> drawCharge(g, new AbilityCharge.State(OlympusItems.ARES_HELMET.get().getDefaultInstance(),
                    Component.translatable("olympus.charge.ares_leap"), 0.65f, 0.25f, true, God.ARES.color()));
            case HEAT -> flightPanel(g, CONFIG.icarusHeatSeconds.get() * 16, true, CONFIG.icarusHeatHeight.get() + 8, 24.5);
            case QUEST -> drawTracker(g, previewGod, List.of(Component.translatable("ascent.zeus.4").getVisualOrderText()), "3/6");
        }
    }

    private static long remaining(Player player, ItemStack stack, long now) {
        float fraction = player.getCooldowns().getCooldownPercent(stack, 0);
        if (stack.is(OlympusItems.SPEAR_OF_ARES.get())) {
            long ticks = Math.round(fraction * OlympusConfig.secondsToTicks(CONFIG.aresSpearThrowCooldownSeconds.get()));
            var offhand = player.getOffhandItem();
            if (offhand.is(stack.getItem())) ticks = Math.max(ticks, SpearOfAresItem.specialCooldownEnd(offhand) - now);
            for (var spear : player.getInventory().getNonEquipmentItems()) {
                if (spear.is(stack.getItem())) ticks = Math.max(ticks, SpearOfAresItem.specialCooldownEnd(spear) - now);
            }
            return ticks;
        }
        if (fraction <= 0) return 0;
        double seconds;
        if (stack.is(OlympusItems.BRACERS_OF_ZEUS.get())) seconds = CONFIG.zeusBracersCooldownSeconds.get();
        else if (stack.is(OlympusItems.EAGLE_EYE_OF_ZEUS.get())) seconds = CONFIG.relicCooldown.get();
        else if (stack.is(OlympusItems.THUNDERBOLT.get())) seconds = CONFIG.thunderboltCooldown.get();
        else if (stack.is(OlympusItems.HELMET_OF_HADES.get())) seconds = CONFIG.helmetOfHadesCooldownSeconds.get();
        else if (stack.is(OlympusItems.AMULET_OF_HADES.get())) {
            // On a dimension change the server restores only the remaining portion of this cooldown.
            var offhand = player.getOffhandItem();
            if (offhand.is(stack.getItem()) && AmuletOfHadesItem.cooldownEnd(offhand) > now) return AmuletOfHadesItem.cooldownEnd(offhand) - now;
            for (var held : player.getInventory().getNonEquipmentItems()) {
                if (held.is(stack.getItem()) && AmuletOfHadesItem.cooldownEnd(held) > now) return AmuletOfHadesItem.cooldownEnd(held) - now;
            }
            seconds = CONFIG.amuletOfHadesCooldownSeconds.get();
        }
        else return 0;
        return Math.round(fraction * OlympusConfig.secondsToTicks(seconds));
    }

    private static void icon(GuiGraphicsExtractor g, int x, int y, ItemStack stack, long ticks, Component key, int color, HudLayout layout) {
        var font = Minecraft.getInstance().font;
        g.fill(x, y, x + 36, y + 20, layout.background());
        g.fill(x, y + 19, x + 36, y + 20, ClientPreferences.accent(color));
        g.item(stack, x + 1, y + 1);
        long seconds = Math.ceilDiv(ticks, 20);
        String label = seconds > 999 ? Math.ceilDiv(seconds, 60) + "m" : ticks > 0 ? Long.toString(seconds) : key.getString();
        g.centeredText(font, font.plainSubstrByWidth(label, 18), x + 26, y + 6, ticks > 0 ? WHITE : ClientPreferences.safe());
    }

    private static void drawSummons(GuiGraphicsExtractor g, int army, int minions) {
        var font = Minecraft.getInstance().font;
        g.fill(0, 0, HudLayout.SUMMONS.width, HudLayout.SUMMONS.height, HudLayout.SUMMONS.background());
        if (army > 0) g.text(font, Component.translatable("olympus.army", army, CONFIG.hadesArmyCount.get()), 3, 2, WHITE);
        if (minions > 0) {
            var text = Component.translatable("olympus.minions", minions, CONFIG.hadesBidentMaximumMinions.get());
            g.text(font, text, HudLayout.SUMMONS.width - font.width(text) - 3, 2, WHITE);
        }
    }

    private static void drawCharge(GuiGraphicsExtractor g, AbilityCharge.State charge) {
        var font = Minecraft.getInstance().font;
        int w = HudLayout.CHARGE.width;
        g.fill(0, 0, w, HudLayout.CHARGE.height, HudLayout.CHARGE.background());
        g.item(charge.icon(), 1, 1);
        String pct = Math.round(charge.progress() * 100f) + "%";
        int pctWidth = font.width(pct);
        int textColor = charge.ready() ? ClientPreferences.safe() : WHITE;
        g.text(font, font.plainSubstrByWidth(charge.label().getString(), w - 26 - pctWidth), 20, 2, WHITE);
        g.text(font, pct, w - 3 - pctWidth, 2, textColor);
        int barW = w - 23;
        g.fill(20, 12, 20 + barW, 16, 0xff384053);
        int barColor = charge.ready() ? ClientPreferences.safe() : ClientPreferences.accent(charge.color());
        g.fill(20, 12, 20 + Math.round(barW * charge.progress()), 16, barColor);
        if (charge.minThreshold() > 0 && charge.minThreshold() < 1) {
            int mark = 20 + Math.round(barW * charge.minThreshold());
            g.fill(mark, 11, mark + 1, 17, 0xffffdc72);
        }
    }

    private static void flightPanel(GuiGraphicsExtractor g, int ticks, boolean flying, int altitude, double speed) {
        heatBar(g, 70, 12, Math.clamp(ticks / (20f * CONFIG.icarusHeatSeconds.get()), 0f, 1f));
        if (!flying) return;
        var font = Minecraft.getInstance().font;
        g.fill(0, 27, 140, 39, HudLayout.HEAT.background());
        g.centeredText(font, String.format(java.util.Locale.ROOT, "%.1f B/s", speed), 70, 29, WHITE);
        int seconds = ArtifactSets.meltingSeconds(ticks, true, altitude);
        g.fill(0, 0, 140, 12, HudLayout.HEAT.background());
        g.text(font, Component.translatable("olympus.icarus.altitude", altitude, CONFIG.icarusHeatHeight.get()),
                4, 3, seconds > 0 ? 0xffffb354 : WHITE);
        if (seconds > 0) {
            var warning = Component.translatable("olympus.icarus.melt", seconds);
            g.text(font, warning, 136 - font.width(warning), 3, seconds <= 3 ? ClientPreferences.danger() : 0xffffb354);
        }
    }

    private static void heatBar(GuiGraphicsExtractor g, int x, int y, float heat) {
        int color = heat < 0.65f ? ARGB.linearLerp(heat / 0.65f, 0xff43afff, 0xffffa52e)
                : ARGB.linearLerp((heat - 0.65f) / 0.35f, 0xffffa52e, 0xffff3333);
        if (ClientPreferences.palette != 0) color = heat >= 0.8f ? ClientPreferences.danger() : ClientPreferences.accent(color);
        g.fill(x - 70, y, x + 70, y + 15, HudLayout.HEAT.background());
        g.fill(x - 66, y + 5, x + 36, y + 10, 0xff384053);
        g.fill(x - 66, y + 5, x - 66 + Math.round(102 * heat), y + 10, color);
        g.text(Minecraft.getInstance().font, (int) (100 * heat) + "%", x + 41, y + 4, color);
    }

    private static void tracker(GuiGraphicsExtractor g, Player player, CompoundTag state, God god, int step) {
        var font = Minecraft.getInstance().font;
        var trial = god.trials.get(step);
        int progress = state.getIntOr("progress", 0);
        if (trial.kind().equals("offer")) {
            progress = 0;
            var offering = Identifier.parse(trial.target());
            for (var item : player.getInventory().getNonEquipmentItems()) {
                if (BuiltInRegistries.ITEM.getKey(item.getItem()).equals(offering)) {
                    progress += item.getCount();
                }
            }
        }
        int w = HudLayout.QUEST.width;
        boolean locked = step >= God.ASCENT && !state.getBooleanOr("unlocked", false);
        String key = locked ? "ascent.chapter.locked"
                : trial.implemented() ? "ascent." + god.id() + "." + step
                : step == God.ASCENT ? "ascent.path.ready" : "ascent.pending";
        var lines = font.split(Component.translatable(key), w - 12);
        var panel = HudLayout.QUEST.bounds(g.guiWidth(), g.guiHeight(), 18 + lines.size() * 10, !player.getActiveEffects().isEmpty());
        panel.begin(g);
        drawTracker(g, god, lines, !locked && trial.implemented() ? Math.min(progress, trial.total()) + "/" + trial.total()
                : step + "/" + God.STEPS);
        panel.end(g);
    }

    private static void drawTracker(GuiGraphicsExtractor g, God god, List<net.minecraft.util.FormattedCharSequence> lines, String count) {
        var font = Minecraft.getInstance().font;
        int w = HudLayout.QUEST.width;
        int x = 0, y = 0;
        g.fill(x, y, x + w, y + 18 + lines.size() * 10, HudLayout.QUEST.background());
        int color = ClientPreferences.accent(god.color());
        g.fill(x, y, x + 2, y + 18 + lines.size() * 10, color);
        g.text(font, god.label(), x + 6, y + 4, color);
        g.text(font, count, x + w - font.width(count) - 5, y + 4, WHITE);
        for (int i = 0; i < lines.size(); i++) g.text(font, lines.get(i), x + 6, y + 15 + i * 10, WHITE);
    }
}
