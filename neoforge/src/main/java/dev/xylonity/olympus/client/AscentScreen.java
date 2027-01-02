package dev.xylonity.olympus.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.common.ascent.God;
import dev.xylonity.olympus.config.OlympusConfig;
import dev.xylonity.olympus.registry.OlympusItems;
import net.minecraft.core.BlockPos;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractScrollArea;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

@EventBusSubscriber(modid = Olympus.MOD_ID, value = Dist.CLIENT)
public final class AscentScreen extends Screen {
    private static final KeyMapping.Category CATEGORY = new KeyMapping.Category(Olympus.of("ascent"));
    static final KeyMapping HUD_EDITOR = new KeyMapping("key.olympus.hud_editor", InputConstants.KEY_RSHIFT, CATEGORY);
    static final KeyMapping OPTIONS = new KeyMapping("key.olympus.options", InputConstants.UNKNOWN.getValue(), CATEGORY);
    private static final KeyMapping JOURNAL = new KeyMapping("key.olympus.journal", InputConstants.KEY_J, CATEGORY);
    private static final KeyMapping DUNGEONS = new KeyMapping("key.olympus.dungeons", InputConstants.UNKNOWN.getValue(), CATEGORY);
    private static final KeyMapping ROSTER = new KeyMapping("key.olympus.roster", InputConstants.UNKNOWN.getValue(), CATEGORY);
    private static final KeyMapping GUIDE = new KeyMapping("key.olympus.guide", InputConstants.UNKNOWN.getValue(), CATEGORY);
    static final KeyMapping GIFT = new KeyMapping("key.olympus.gift", InputConstants.KEY_G, CATEGORY);
    static final KeyMapping ULTIMATE = new KeyMapping("key.olympus.ultimate", InputConstants.KEY_V, CATEGORY);
    private static final int GOLD = 0xfff1cc7d;
    private enum StartTab { JOURNAL, ROSTER, DUNGEONS, GUIDE }
    private static StartTab pendingTab;
    private final CompoundTag state;
    private final CompoundTag roster;
    private boolean overview;
    private boolean bosses;
    private List<Place> places = List.of();
    private final God god;
    private final int step;
    private God pending;
    private int chapter;
    private God guide;
    private int ability;
    private static final String[] CHAPTERS = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.registerCategory(CATEGORY);
        event.register(JOURNAL);
        event.register(DUNGEONS);
        event.register(ROSTER);
        event.register(GUIDE);
        event.register(GIFT);
        event.register(ULTIMATE);
        event.register(HUD_EDITOR);
        event.register(OPTIONS);
    }

    @SubscribeEvent
    public static void keys(ClientTickEvent.Post event) {
        var client = Minecraft.getInstance();
        if (client.player == null || client.gui.screen() != null) return;
        if (HUD_EDITOR.consumeClick()) {
            client.gui.setScreen(new HudEditorScreen());
            return;
        }
        if (OPTIONS.consumeClick()) {
            client.gui.setScreen(new HudEditorScreen(true));
            return;
        }
        if (DUNGEONS.consumeClick()) {
            openTab(StartTab.DUNGEONS);
            return;
        }
        if (ROSTER.consumeClick()) {
            openTab(StartTab.ROSTER);
            return;
        }
        if (GUIDE.consumeClick()) {
            openTab(StartTab.GUIDE);
            return;
        }
        if (JOURNAL.consumeClick()) {
            openTab(StartTab.JOURNAL);
            return;
        }
        if (GIFT.consumeClick()) command(" gift");
        if (ULTIMATE.consumeClick()) command(" ultimate");
    }

    private static void openTab(StartTab tab) {
        pendingTab = tab;
        command("");
    }

    static void clearPendingTab() {
        pendingTab = null;
    }

    private static void command(String suffix) {
        var connection = Minecraft.getInstance().getConnection();
        if (connection != null) connection.sendCommand("olympus" + suffix);
    }

    static void show(CompoundTag state) {
        var mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (state.contains("discovery")) {
            DiscoveryTitle.show(state.getStringOr("discovery", ""));
            return;
        }
        if (state.getBooleanOr("hud", false)) {
            AscentHud.update(mc, state);
            return;
        }
        if (!mc.player.isAlive()) return;
        var tab = pendingTab;
        pendingTab = null;
        if (tab == null && mc.gui.screen() instanceof AscentScreen current && current.god == null && current.state.equals(state)) return;
        mc.gui.setScreen(new AscentScreen(state, tab));
    }

    public AscentScreen(CompoundTag state) {
        this(state, null);
    }

    private AscentScreen(CompoundTag state, StartTab tab) {
        super(Component.translatable("ascent.title"));
        this.state = state;
        roster = state.getCompoundOrEmpty("roster");
        god = state.contains("god") ? God.valueOf(state.getStringOr("god", "")) : null;
        step = Math.clamp(state.getIntOr("step", 0), 0, God.STEPS);
        chapter = Math.clamp(state.getIntOr("preview", step / 3 + 1) - 1, 0, 9);
        if (tab != null) applyTab(tab);
    }

    private void applyTab(StartTab tab) {
        overview = false;
        bosses = false;
        guide = null;
        pending = null;
        switch (tab) {
            case JOURNAL -> {}
            case ROSTER -> overview = true;
            case DUNGEONS -> {
                overview = true;
                bosses = true;
                refreshPlaces();
            }
            case GUIDE -> {
                guide = god != null ? god : God.ZEUS;
                ability = god == null ? 0 : Math.min(4, chapter);
            }
        }
    }

    private StartTab currentTab() {
        if (overview) return bosses ? StartTab.DUNGEONS : StartTab.ROSTER;
        if (guide != null) return StartTab.GUIDE;
        return StartTab.JOURNAL;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (HUD_EDITOR.matches(event)) {
            Minecraft.getInstance().gui.setScreen(new HudEditorScreen());
            return true;
        }
        if (OPTIONS.matches(event)) {
            Minecraft.getInstance().gui.setScreen(new HudEditorScreen(true));
            return true;
        }
        StartTab target = null;
        if (DUNGEONS.matches(event)) target = StartTab.DUNGEONS;
        else if (ROSTER.matches(event)) target = StartTab.ROSTER;
        else if (GUIDE.matches(event)) target = StartTab.GUIDE;
        else if (JOURNAL.matches(event)) target = StartTab.JOURNAL;
        if (target != null) {
            if (currentTab() == target) {
                if (shouldCloseOnEsc()) super.onClose();
            } else {
                applyTab(target);
                rebuildWidgets();
            }
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return overview || guide != null || god != null || state.getBooleanOr("full", false) || state.getBooleanOr("optional", false);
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
        if (bosses) {
            bosses = false;
            rebuildWidgets();
        } else if (overview) {
            overview = false;
            rebuildWidgets();
        } else if (guide == null) {
            super.onClose();
        } else {
            guide = null;
            rebuildWidgets();
        }
    }

    @Override
    protected void init() {
        if (overview) {
            button(bosses ? -48 : -114, 67, 96, Component.translatable("gui.back"), this::onClose);
            if (!bosses) {
                button(18, 67, 96, Component.translatable("olympus.arena.title"), () -> {
                    bosses = true;
                    refreshPlaces();
                    rebuildWidgets();
                });
            } else {
                addRenderableWidget(new PlaceList(width / 2 - 136, height / 2 - 71));
            }
            return;
        }
        if (guide != null) {
            for (God option : God.values()) {
                button(-136 + option.ordinal() * 69, -65, 66, option.label(), () -> {
                    guide = option;
                    rebuildWidgets();
                }).active = guide != option;
            }
            for (int i = 0; i < 5; i++) {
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
        button(-136, god == null ? -89 : 74, god == null ? 68 : 60, Component.translatable("ascent.roster"), () -> {
            overview = true;
            rebuildWidgets();
        });
        button(68, god == null ? -89 : -64, 68, Component.translatable("ascent.guide"), () -> {
            guide = god != null ? god : pending != null ? pending : God.ZEUS;
            ability = god == null ? 0 : Math.min(4, chapter);
            rebuildWidgets();
        });
        if (god == null) {
            if (pending == null) {
                for (God option : God.values()) {
                    button(-111, -63 + option.ordinal() * 33, 100, option.label(), () -> {
                        pending = option;
                        rebuildWidgets();
                    }).active = !roster.contains(option.id());
                }
            } else {
                button(-115, 49, 110, Component.translatable("gui.back"), () -> {
                    pending = null;
                    rebuildWidgets();
                });
                button(5, 49, 110, Component.translatable("ascent.confirm"), () -> command(" choose " + pending.id()));
            }
        } else {
            if (step < God.STEPS) {
                button(-138, -88, 59, Component.translatable(state.getBooleanOr("tracker", true)
                        ? "ascent.tracker.on" : "ascent.tracker.off"), () -> command(" tracker"));
            }
            if (canRecall()) {
                button(79, -88, 59, Component.translatable("ascent.recall"), () -> {
                    int slot = chapter;
                    Minecraft.getInstance().gui.setScreen(new ConfirmScreen(accepted -> {
                        if (accepted) {
                            Minecraft.getInstance().gui.setScreen(null);
                            command(" recall " + slot);
                        } else Minecraft.getInstance().gui.setScreen(this);
                    }, god.reward(slot), Component.translatable(slot >= 5 ? "ascent.storm.recall" : "ascent.recall.confirm")));
                });
            }
            int start = chapter < 5 ? 0 : 5;
            button(35, -64, 30, Component.literal(start == 0 ? ">" : "<"), () -> {
                chapter = start == 0 ? 5 : 0;
                rebuildWidgets();
            });
            for (int i = start; i < start + 5; i++) {
                int page = i;
                button(-135 + (i - start) * 34, -64, 32, Component.literal(CHAPTERS[i]), () -> {
                    chapter = page;
                    rebuildWidgets();
                }).active = chapter != i;
            }
            button(76, 74, 60, Component.translatable(HudLayout.showCompleted ? "ascent.open_only" : "ascent.show_all"), () -> {
                HudLayout.showCompleted = !HudLayout.showCompleted;
                HudLayout.save();
                rebuildWidgets();
            });
            if (step < God.STEPS && chapter == step / 3 && god.trials.get(step).kind().equals("offer")) {
                button(-130, 53, 180, Component.translatable("ascent.offer"), this::confirmOffering);
            } else if (step >= God.ASCENT) {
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
        if (pending == null && shouldCloseOnEsc()) button(55, 53, 75, Component.translatable("gui.done"), this::onClose);
    }

    private void confirmOffering() {
        var trial = god.trials.get(step);
        var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(trial.target()));
        var client = Minecraft.getInstance();
        client.gui.setScreen(new ConfirmScreen(accepted -> {
            client.gui.setScreen(this);
            if (accepted) command(" offer " + step);
        }, Component.translatable("ascent.offer"), Component.translatable("ascent.offer.confirm",
                trial.total(), item.getDefaultInstance().getHoverName())));
    }

    private void refreshPlaces() {
        var entries = state.getCompoundOrEmpty("returns");
        places = entries.keySet().stream().map(key -> Place.from(key, entries.getCompoundOrEmpty(key)))
                .sorted(Comparator.comparing(Place::unknown).thenComparing(p -> p.name().getString())
                        .thenComparing(p -> p.location().getString()).thenComparingLong(Place::ready))
                .toList();
    }

    private record Place(String key, Component name, Component location, ItemStack icon, long ready, boolean unknown, boolean blessed) {
        static Place from(String key, CompoundTag entry) {
            String id = entry.getStringOr("dungeon", "");
            var icon = switch (id) {
                case "celestial_parthenon" -> OlympusItems.PARTHENON_KEY;
                case "gorgon_temple" -> OlympusItems.GORGON_SCALE;
                case "minotaur_labyrinth" -> OlympusItems.MINOTAUR_HORN;
                case "hydra_lair" -> OlympusItems.HYDRA_FANG;
                case "spartan_barracks" -> OlympusItems.ARES_HELMET;
                case "sunken_temple" -> OlympusItems.POSEIDON_CROWN;
                case "artemis_spring" -> OlympusItems.BOW_OF_ARTEMIS;
                case "hephaestus_forge" -> OlympusItems.INSTRUMENTS_OF_HEPHAESTUS;
                case "hermes_waystation" -> OlympusItems.HERMES_SANDALS;
                default -> OlympusItems.DUNGEON_KEY;
            };
            boolean unknown = !entry.contains("home");
            var pos = BlockPos.of(entry.getLongOr("home", 0));
            String prefix = entry.getBooleanOr("approximate", false) ? "≈ " : "";
            var location = unknown ? Component.translatable("olympus.arena.unknown")
                    : Component.literal(prefix + "X " + pos.getX() + "   Z " + pos.getZ());
            return new Place(key, Component.translatable("structure.olympus." + id), location,
                    icon.get().getDefaultInstance(), entry.getLongOr("ready", -1), unknown, entry.getBooleanOr("blessed", false));
        }

        Component status(long now) {
            if (blessed) return Component.translatable("olympus.spring.blessed");
            if (ready < 0) return Component.translatable("olympus.arena.landmark");
            if (ready <= now) return Component.translatable("olympus.arena.ready");
            long hours = (ready - now + 999) / 1000;
            return hours < 24 ? Component.translatable("olympus.arena.hours", hours)
                    : Component.translatable("olympus.arena.time", hours / 24, hours % 24);
        }
    }

    private void drawBosses(GuiGraphicsExtractor g, int x, int y) {
        g.text(font, Component.translatable("olympus.arena.title"), x - 133, y - 86, GOLD);
        var count = Component.translatable("olympus.arena.count", places.stream().filter(p -> !p.unknown()).count());
        g.text(font, count, x + 133 - font.width(count), y - 86, 0xffafbed3);
        if (places.isEmpty()) {
            g.centeredText(font, Component.translatable("olympus.arena.empty"), x, y, 0xffafbed3);
        }
    }

    private final class PlaceList extends AbstractScrollArea {
        private static final int ROW_HEIGHT = 27;

        PlaceList(int x, int y) {
            super(x, y, 275, 5 * ROW_HEIGHT - 2, Component.translatable("olympus.arena.title"), defaultSettings(ROW_HEIGHT));
        }

        @Override
        protected int contentHeight() {
            return Math.max(0, places.size() * ROW_HEIGHT - 2);
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
            if (updateScrolling(event)) return true;
            if (event.button() != InputConstants.MOUSE_BUTTON_LEFT || places.isEmpty()) return false;
            int right = rowRight();
            if (event.x() < getX() || event.x() >= right || event.y() < getY() || event.y() >= getBottom()) return false;
            int offset = (int) scrollAmount();
            int index = ((int) event.y() - getY() + offset) / ROW_HEIGHT;
            if (index < 0 || index >= places.size()) return false;
            int row = getY() + index * ROW_HEIGHT - offset;
            Place place = places.get(index);
            if (event.x() >= right - 16 && event.x() < right - 4
                    && event.y() >= row + 5 && event.y() < row + 20) {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                state.getCompoundOrEmpty("returns").remove(place.key());
                refreshPlaces();
                setScrollAmount(scrollAmount());
                command(" forget " + place.key());
                return true;
            }
            return false;
        }

        private int rowRight() {
            return scrollable() ? scrollBarX() - 3 : getRight() - 3;
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            output.add(NarratedElementType.TITLE, getMessage());
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
            if (places.isEmpty()) return;
            int offset = (int) scrollAmount();
            int right = rowRight();
            long now = minecraft.level.getOverworldClockTime();
            g.enableScissor(getX(), getY(), right, getBottom());
            for (int i = offset / ROW_HEIGHT; i < places.size(); i++) {
                int row = getY() + i * ROW_HEIGHT - offset;
                if (row >= getBottom()) break;
                drawPlace(g, places.get(i), getX() + 136, right, row, now, mouseX, mouseY);
            }
            g.disableScissor();
            if (scrollable()) extractScrollbar(g, mouseX, mouseY);
        }

        private void drawPlace(GuiGraphicsExtractor g, Place place, int x, int right, int row, long now, int mouseX, int mouseY) {
            int color = place.ready() < 0 ? 0xff94c9ff : place.ready() > now ? GOLD : 0xff8adbaa;
            g.fill(x - 136, row, right, row + 25, 0xff111929);
            g.fill(x - 136, row, x - 134, row + 25, color);
            g.item(place.icon(), x - 129, row + 4);
            g.text(font, place.name(), x - 106, row + 3, 0xffecf1f8);
            g.text(font, place.location(), x - 106, row + 14, 0xff9caec8);
            var status = place.status(now);
            int width = font.width(status);
            int pillRight = right - 20;
            g.fill(pillRight - 10 - width, row + 5, pillRight, row + 20, 0x24000000 | (color & 0xffffff));
            g.text(font, status, pillRight - 5 - width, row + 9, color);
            int bx = right - 16, by = row + 5;
            boolean hovered = mouseX >= bx && mouseX < bx + 12 && mouseY >= by && mouseY < by + 15
                    && mouseY >= getY() && mouseY < getBottom();
            if (hovered) g.fill(bx, by, bx + 12, by + 15, 0x44e05a5a);
            g.centeredText(font, Component.literal("×"), bx + 6, row + 9, hovered ? 0xffff6b6b : 0xffb86b6b);
        }
    }

    private void drawRoster(GuiGraphicsExtractor g, int x, int y) {
        boolean pendingGate = state.contains("pendingPortal");
        var portal = state.getCompoundOrEmpty(pendingGate ? "pendingPortal" : "portal");
        var gate = portal.isEmpty() ? Component.translatable("ascent.gate.closed")
                : Component.translatable(pendingGate ? "ascent.gate.pending" : "ascent.gate", portal.getStringOr("dimension", "")
                + " " + BlockPos.of(portal.getLongOr("pos", 0)).toShortString());
        var lines = font.split(gate, 272);
        for (int i = 0; i < Math.min(lines.size(), 2); i++) {
            g.centeredText(font, lines.get(i), x, y - (lines.size() == 1 ? 84 : 91) + 10 * i, GOLD);
        }
        for (God option : God.values()) {
            int row = y - 64 + option.ordinal() * 32;
            int color = 0xff000000 | option.color();
            g.fill(x - 136, row, x + 136, row + 29, 0xff111929);
            g.fill(x - 136, row, x - 134, row + 29, color);
            g.text(font, option.label(), x - 127, row + 5, color);
            if (!roster.contains(option.id())) {
                g.text(font, Component.translatable("ascent.roster.free"), x - 62, row + 5, 0xff8adbaa);
                continue;
            }
            var entry = roster.getCompoundOrEmpty(option.id());
            boolean online = entry.getBooleanOr("online", false);
            var status = Component.translatable(online ? "ascent.roster.online" : "ascent.roster.offline");
            g.text(font, entry.getStringOr("name", ""), x - 62, row + 5, 0xffecf1f8);
            g.text(font, status, x + 127 - font.width(status), row + 5, online ? 0xff8adbaa : 0xffafbed3);
            int done = entry.getIntOr("step", 0);
            g.text(font, Component.translatable("ascent.roster.chapter", CHAPTERS[Math.min(entry.getBooleanOr("unlocked", false) ? 9 : 4, done / 3)]),
                    x - 127, row + 17, 0xffafbed3);
            g.fill(x - 62, row + 19, x + 84, row + 22, 0xff303e55);
            g.fill(x - 62, row + 19, x - 62 + 146 * done / God.STEPS, row + 22, color);
            String count = done + "/" + God.STEPS;
            g.text(font, count, x + 127 - font.width(count), row + 17, 0xffecf1f8);
        }
    }

    private boolean canRecall() {
        if (chapter >= 5 && chapter <= 8) return state.getBooleanOr("issued" + (chapter + 1), false);
        return god != null && chapter >= 1 && chapter <= god.relics.size() && step >= (chapter + 1) * 3;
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
        if (god == God.ZEUS && chapter == 3) return Component.translatable(key, config.thunderboltDamage.get(), config.thunderboltPlayerDamage.get(), config.relicRange.get(), config.thunderboltCooldown.get());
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
            g.item(guide.rewardStack(ability), x - 129, y - 14);
        }
        var description = guideDescription(guide, ability);
        int row = y + (power ? 16 : 8);
        for (var line : font.split(description, 254)) {
            g.text(font, line, x - 127, row, 0xffecf1f8);
            row += 10;
        }
    }

    public static Component trialHint(God.Trial trial) {
        if (!trial.implemented()) return Component.translatable("ascent.pending");
        String target = trial.kind().equals("height") ? "" : "." + trial.target().replace("olympus:", "");
        var text = Component.translatable("ascent.hint." + trial.kind() + target);
        if (trial.kind().equals("region")) {
            var config = dev.xylonity.olympus.config.OlympusConfig.INSTANCE;
            return switch (trial.target()) {
                case "hades_vi_1", "hades_vi_2" -> Component.translatable("ascent.hint.region" + target,
                        config.escortRange.get(), config.escortSeconds.get(), config.escortWaveSize.get());
                case "poseidon_vi_2" -> Component.translatable("ascent.hint.region" + target, config.tideSeconds.get());
                case "poseidon_vi_3" -> Component.translatable("ascent.hint.region" + target, config.bellSeconds.get());
                case "hades_vi_3" -> Component.translatable("ascent.hint.region" + target,
                        config.soulHealthPercent.get(), config.soulDamagePercent.get());
                case "ares_vi_1" -> Component.translatable("ascent.hint.region" + target,
                        config.raidBuildSeconds.get(), config.raidRepairSeconds.get(), config.raidWallHits.get());
                case "ares_vi_2" -> Component.translatable("ascent.hint.region" + target, config.chargeSeconds.get());
                case "ares_vi_3" -> Component.translatable("ascent.hint.region" + target, config.holdSeconds.get());
                default -> text;
            };
        }
        if (trial.kind().equals("storm")) {
            var config = dev.xylonity.olympus.config.OlympusConfig.INSTANCE;
            int seconds = switch (trial.target()) {
                case "zeus_vi_1" -> config.anchorSeconds.get();
                case "zeus_vi_2" -> config.conductorSeconds.get();
                default -> config.spireSeconds.get();
            };
            return Component.translatable("ascent.hint.storm" + target, seconds);
        }
        if (trial.kind().equals("offer")) {
            text.append("\n").append(Component.translatable("ascent.hint.offer_hand").withColor(GOLD));
        }
        return text;
    }

    private void drawReward(GuiGraphicsExtractor g, int x, int y) {
        ItemStack stack = god.rewardStack(chapter);
        var label = chapter >= 5 && state.getBooleanOr("pending" + (chapter + 1), false) ? Component.translatable("ascent.storm.pending")
                : Component.translatable("ascent.reward", god.reward(chapter));
        g.centeredText(font, label, stack.isEmpty() ? x : x - 16, y + 31, GOLD);
        if (!stack.isEmpty()) g.item(stack, x + 106, y + 27);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        int x = width / 2, y = height / 2;
        God shown = guide == null ? god : guide;
        int accent = shown == null ? GOLD : (0xff000000 | shown.color());
        g.fill(x - 151, y - 102, x + 151, y + 102, accent);
        g.fill(x - 150, y - 101, x + 150, y + 101, 0xff111929);
        g.fill(x - 144, y - 95, x + 144, y + 95, 0xff1a2435);
        if (overview || guide != null) {
            if (bosses) drawBosses(g, x, y);
            else if (overview) drawRoster(g, x, y);
            else drawGuide(g, x, y, accent);
            super.extractRenderState(g, mouseX, mouseY, delta);
            return;
        }
        g.centeredText(font, god == null ? title : Component.translatable("ascent.rank", god.label(),
                Component.translatable("ascent.rank." + (step >= God.ASCENT ? 4 : Math.min(3, step / 3)))), x, y - 82, accent);
        if (god == null && pending == null) {
            for (God option : God.values()) {
                int row = y - 61 + option.ordinal() * 33;
                g.item(option.relics.get(0).get().getDefaultInstance(), x - 134, row + (int)(2 * Math.sin(System.nanoTime() / 4e8 + option.ordinal())));
                String owner = roster.getCompoundOrEmpty(option.id()).getStringOr("name", "");
                g.text(font, owner.isEmpty() ? Component.translatable("ascent." + option.id() + ".role") : Component.literal(owner),
                        x, row + 4, owner.isEmpty() ? (0xff000000 | option.color()) : 0xff98a0ac);
            }
            g.centeredText(font, Component.translatable(state.getBooleanOr("full", false) ? "ascent.no_seats" : "ascent.once"), x, y + 78, GOLD);
        } else if (pending != null) {
            g.centeredText(font, pending.label(), x, y - 60, (0xff000000 | pending.color()));
            for (int i = 0; i < 5; i++) {
                g.centeredText(font, pending.reward(i), x, y - 40 + i * 13, 0xffecf1f8);
            }
            g.centeredText(font, Component.translatable("ascent.once"), x, y + 32, GOLD);
        } else {
            int first = HudLayout.showCompleted ? chapter * 3 : Math.max(chapter * 3, step);
            int end = chapter * 3 + 3;
            if (first >= end) {
                g.centeredText(font, Component.translatable("ascent.chapter_done"), x, y - 17, 0xff8adbaa);
            }
            for (int index = first; index < end; index++) {
                int row = y - 34 + (index - first) * 17;
                var trial = god.trials.get(index);
                if (!trial.implemented() || index >= God.ASCENT && !state.getBooleanOr("unlocked", false)) {
                    String key = state.getBooleanOr("unlocked", false) ? "ascent.pending" : "ascent.chapter.locked";
                    g.text(font, CHAPTERS[chapter] + "." + (index % 3 + 1) + "  " + Component.translatable(key).getString(),
                            x - 135, row, index == step ? accent : 0xffa5aec0);
                    continue;
                }
                if (mouseX >= x - 137 && mouseX < x + 137 && mouseY >= row - 4 && mouseY < row + 13) {
                    g.fill(x - 137, row - 4, x + 137, row + 13, 0xff303e55);
                    g.setTooltipForNextFrame(font.split(index > step && index >= God.ASCENT
                            ? Component.translatable("ascent.storm.previous").append(" ").append(trialHint(trial)) : trialHint(trial), Math.min(220, width / 2 - 20)), mouseX, mouseY);
                }
                String status = index < step ? "✓" : index == step ? "◆" : "·";
                int color = index < step ? 0xff8adbaa : index == step ? accent : 0xffa5aec0;
                g.text(font, status, x - 135, row, color);
                g.text(font, Component.translatable("ascent." + god.id() + "." + index), x - 123, row, color);
                if (trial.total() > 1 && !trial.kind().equals("offer")) {
                    String count = (index < step ? trial.total() : index == step ? state.getIntOr("progress", 0) : 0) + "/" + trial.total();
                    g.text(font, count, x + 134 - font.width(count), row, color);
                }
            }
            g.fill(x - 125, y + 17, x + 94, y + 20, 0xff0a1220);
            g.fill(x - 125, y + 17, x - 125 + 219 * step / God.STEPS, y + 20, accent);
            String percent = Math.round(100f * step / God.STEPS) + "%";
            g.text(font, percent, x + 125 - font.width(percent), y + 13, accent);
            drawReward(g, x, y);
            var keys = Component.translatable("ascent.keys", JOURNAL.getTranslatedKeyMessage(),
                    GIFT.getTranslatedKeyMessage(), ULTIMATE.getTranslatedKeyMessage());
            var lines = font.split(keys, 146);
            for (int i = 0; i < Math.min(2, lines.size()); i++) {
                g.centeredText(font, lines.get(i), x, y + (lines.size() == 1 ? 80 : 75) + 10 * i, 0xffafbed3);
            }
            if (lines.size() > 2 && Math.abs(mouseX - x) < 75 && mouseY >= y + 74 && mouseY < y + 94) {
                g.setTooltipForNextFrame(lines, mouseX, mouseY);
            }
        }
        super.extractRenderState(g, mouseX, mouseY, delta);
    }
}
