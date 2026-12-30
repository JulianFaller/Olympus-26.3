package dev.xylonity.olympus.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.common.ascent.God;
import dev.xylonity.olympus.config.OlympusConfig;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

@EventBusSubscriber(modid = Olympus.MOD_ID, value = Dist.CLIENT)
public final class AscentScreen extends Screen {
    private static final KeyMapping.Category CATEGORY = new KeyMapping.Category(Olympus.of("ascent"));
    private static final KeyMapping JOURNAL = new KeyMapping("key.olympus.journal", InputConstants.KEY_J, CATEGORY);
    private static final KeyMapping GIFT = new KeyMapping("key.olympus.gift", InputConstants.KEY_G, CATEGORY);
    private static final KeyMapping ULTIMATE = new KeyMapping("key.olympus.ultimate", InputConstants.KEY_V, CATEGORY);
    private static final int GOLD = 0xfff1cc7d;
    private static final int[] COLORS = {GOLD, 0xff5ce4de, 0xffcc98ff, 0xffff8571};
    private final CompoundTag state;
    private final God god;
    private final int step;
    private God pending;
    private int chapter;
    private God guide;
    private int ability;
    private static final String[] CHAPTERS = {"I", "II", "III", "IV", "V"};

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.registerCategory(CATEGORY);
        event.register(JOURNAL);
        event.register(GIFT);
        event.register(ULTIMATE);
    }

    @SubscribeEvent
    public static void keys(ClientTickEvent.Post event) {
        var client = Minecraft.getInstance();
        if (client.player == null || client.gui.screen() != null) return;
        if (JOURNAL.consumeClick()) command("");
        if (GIFT.consumeClick()) command(" gift");
        if (ULTIMATE.consumeClick()) command(" ultimate");
    }

    private static void command(String suffix) {
        var connection = Minecraft.getInstance().getConnection();
        if (connection != null) connection.sendCommand("olympus" + suffix);
    }

    static void show(CompoundTag state) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || !mc.player.isAlive()) return;
        if (state.contains("kronosWarning")) {
            mc.gui.setScreen(new ConfirmScreen(accepted -> {
                mc.gui.setScreen(null);
                if (accepted) command(" kronos confirm");
            }, Component.translatable("ascent.kronos_warning"),
                    Component.translatable("ascent.kronos_message", state.getIntOr("kronosWarning", 1))));
            return;
        }
        if (mc.gui.screen() instanceof AscentScreen current && current.god == null && current.state.equals(state)) return;
        mc.gui.setScreen(new AscentScreen(state));
    }

    public AscentScreen(CompoundTag state) {
        super(Component.translatable("ascent.title"));
        this.state = state;
        god = state.contains("god") ? God.valueOf(state.getStringOr("god", "")) : null;
        step = state.getIntOr("step", 0);
        chapter = Math.min(4, step / 3);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return guide != null || god != null || state.getBooleanOr("full", false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private Button button(int x, int y, int w, Component label, Runnable action) {
        return addRenderableWidget(Button.builder(label, b -> action.run()).bounds(width / 2 + x, height / 2 + y, w, 20).build());
    }

    @Override
    public void onClose() {
        if (guide == null) {
            super.onClose();
        } else {
            guide = null;
            rebuildWidgets();
        }
    }

    @Override
    protected void init() {
        if (guide != null) {
            for (God option : God.values()) {
                button(-136 + option.ordinal() * 69, -65, 66, option.label(), () -> {
                    guide = option;
                    rebuildWidgets();
                }).active = guide != option;
            }
            for (int i = 0; i < CHAPTERS.length; i++) {
                int page = i;
                Component label = switch (i) {
                    case 0 -> Component.translatable("ascent.guide.gift");
                    case 4 -> Component.translatable("ascent.guide.ultimate");
                    default -> Component.literal(CHAPTERS[i]);
                };
                button(-136 + i * 55, -42, 52, label, () -> {
                    ability = page;
                    rebuildWidgets();
                }).active = ability != i;
            }
            button(-52, 62, 104, Component.translatable("gui.back"), this::onClose);
            return;
        }
        button(god == null ? 46 : 50, god == null ? -89 : -64, 86, Component.translatable("ascent.guide"), () -> {
            guide = god != null ? god : pending != null ? pending : God.ZEUS;
            ability = god == null ? 0 : chapter;
            rebuildWidgets();
        });
        if (god == null) {
            if (pending == null) {
                for (God option : God.values()) {
                    button(-111, -63 + option.ordinal() * 33, 100, option.label(), () -> {
                        pending = option;
                        rebuildWidgets();
                    }).active = state.getStringOr(option.id(), "").isEmpty();
                }
            } else {
                button(-115, 49, 110, Component.translatable("gui.back"), () -> {
                    pending = null;
                    rebuildWidgets();
                });
                button(5, 49, 110, Component.translatable("ascent.confirm"), () -> command(" choose " + pending.id()));
            }
        } else {
            for (int i = 0; i < 5; i++) {
                int page = i;
                button(-135 + i * 37, -64, 34, Component.literal(CHAPTERS[i]), () -> {
                    chapter = page;
                    rebuildWidgets();
                }).active = chapter != i;
            }
            if (step < 15 && chapter == step / 3 && god.trials.get(step).kind().equals("offer")) {
                button(-130, 53, 180, Component.translatable("ascent.offer"), () -> command(" offer " + step));
            } else if (step == 15) {
                button(-130, 53, 85, Component.translatable(state.getBooleanOr("hidden", false) ? "ascent.show" : "ascent.hide"), () -> command(" aura"));
                long days = state.getLongOr("kronosDays", 0);
                Component label = days > 0 ? Component.translatable("ascent.kronos.days", days)
                        : Component.translatable("ascent.kronos");
                button(-42, 53, 92, label, () -> {
                    onClose();
                    command(" kronos");
                }).active = days == 0;
            }
        }
        if (shouldCloseOnEsc()) button(55, 53, 75, Component.translatable("gui.done"), this::onClose);
    }

    public static Component guideDescription(God god, int chapter) {
        var config = OlympusConfig.INSTANCE;
        String key = "ascent.guide." + god.id() + "." + chapter;
        if (chapter == 4) {
            return switch (god) {
                case ZEUS -> Component.translatable(key, config.ultimateDamage.get());
                case POSEIDON -> Component.translatable(key, config.ultimateRadius.get(), config.ultimateDamage.get() * 2);
                case HADES -> Component.translatable(key, config.hadesArmyCount.get(), config.hadesArmySeconds.get());
                case ARES -> Component.translatable(key, config.ultimateDuration.get(), config.ultimateDuration.get() * 2);
            };
        }
        if (god == God.ZEUS && chapter == 2) return Component.translatable(key, config.eagleEyeRadius.get(), config.relicCooldown.get());
        if (god == God.ZEUS && chapter == 3) return Component.translatable(key, config.thunderboltDamage.get(), config.relicRange.get(), config.thunderboltCooldown.get());
        if (god == God.ARES && chapter == 1) return Component.translatable(key, config.aresSpearAbilityMinimumFallDistance.get());
        return Component.translatable(key);
    }

    private void drawGuide(GuiGraphicsExtractor g, int x, int y, int accent) {
        var config = OlympusConfig.INSTANCE;
        g.centeredText(font, Component.translatable("ascent.guide.title", guide.label(), CHAPTERS[ability]), x, y - 82, accent);
        g.fill(x - 136, y - 17, x + 136, y + 57, 0xff111929);
        g.centeredText(font, guide.reward(ability), x, y - 11, accent);
        boolean power = ability == 0 || ability == 4;
        if (power) {
            var key = ability == 0 ? GIFT : ULTIMATE;
            int seconds = ability == 0 ? config.blessingCooldown.get() : config.ultimateCooldown.get();
            g.centeredText(font, Component.translatable("ascent.guide.key", key.getTranslatedKeyMessage(), seconds),
                    x, y + 2, 0xffafbed3);
        } else {
            var item = guide == God.POSEIDON && ability == 3 ? net.minecraft.world.item.Items.HEART_OF_THE_SEA
                    : guide.relics.get(ability - 1).get();
            g.item(item.getDefaultInstance(), x - 129, y - 14);
        }
        var description = guideDescription(guide, ability);
        int row = y + (power ? 16 : 8);
        for (var line : font.split(description, 254)) {
            g.text(font, line, x - 127, row, 0xffecf1f8);
            row += 10;
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        int x = width / 2, y = height / 2;
        God shown = guide == null ? god : guide;
        int accent = shown == null ? GOLD : COLORS[shown.ordinal()];
        g.fill(x - 151, y - 102, x + 151, y + 102, accent);
        g.fill(x - 150, y - 101, x + 150, y + 101, 0xff111929);
        g.fill(x - 144, y - 95, x + 144, y + 95, 0xff1a2435);
        if (guide != null) {
            drawGuide(g, x, y, accent);
            super.extractRenderState(g, mouseX, mouseY, delta);
            return;
        }
        g.centeredText(font, god == null ? title : Component.translatable("ascent.rank", god.label(),
                Component.translatable("ascent.rank." + (step == 15 ? 4 : Math.min(3, step / 3)))), god == null ? x - 48 : x, y - 82, accent);
        if (god == null && pending == null) {
            for (God option : God.values()) {
                int row = y - 61 + option.ordinal() * 33;
                g.item(option.relics.get(0).get().getDefaultInstance(), x - 134, row + (int)(2 * Math.sin(System.nanoTime() / 4e8 + option.ordinal())));
                String owner = state.getStringOr(option.id(), "");
                g.text(font, owner.isEmpty() ? Component.translatable("ascent." + option.id() + ".role") : Component.literal(owner),
                        x, row + 4, owner.isEmpty() ? COLORS[option.ordinal()] : 0xff98a0ac);
            }
            g.centeredText(font, Component.translatable(shouldCloseOnEsc() ? "ascent.no_seats" : "ascent.once"), x, y + 78, GOLD);
        } else if (pending != null) {
            g.centeredText(font, pending.label(), x, y - 60, COLORS[pending.ordinal()]);
            for (int i = 0; i < 5; i++) {
                g.centeredText(font, pending.reward(i), x, y - 40 + i * 13, 0xffecf1f8);
            }
            g.centeredText(font, Component.translatable("ascent.once"), x, y + 32, GOLD);
        } else {
            for (int i = 0; i < 3; i++) {
                int index = chapter * 3 + i;
                int row = y - 34 + i * 17;
                var trial = god.trials.get(index);
                String status = index < step ? "✓" : index == step ? "◆" : "·";
                int color = index < step ? 0xff8adbaa : index == step ? accent : 0xffa5aec0;
                g.text(font, status, x - 135, row, color);
                g.text(font, Component.translatable("ascent." + god.id() + "." + index), x - 123, row, color);
                if (trial.total() > 1 && !trial.kind().equals("offer")) {
                    String count = (index < step ? trial.total() : index == step ? state.getIntOr("progress", 0) : 0) + "/" + trial.total();
                    g.text(font, count, x + 134 - font.width(count), row, color);
                }
            }
            g.fill(x - 125, y + 17, x + 125, y + 20, 0xff0a1220);
            g.fill(x - 125, y + 17, x - 125 + 250 * step / 15, y + 20, accent);
            g.centeredText(font, Component.translatable("ascent.reward", god.reward(chapter)), x, y + 31, GOLD);
            g.centeredText(font, Component.translatable("ascent.keys", JOURNAL.getTranslatedKeyMessage(),
                    GIFT.getTranslatedKeyMessage(), ULTIMATE.getTranslatedKeyMessage()), x, y + 78, 0xffafbed3);
        }
        super.extractRenderState(g, mouseX, mouseY, delta);
    }
}
