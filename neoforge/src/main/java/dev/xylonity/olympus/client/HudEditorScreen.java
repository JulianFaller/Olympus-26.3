package dev.xylonity.olympus.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.xylonity.olympus.client.util.CameraShake;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class HudEditorScreen extends Screen {
    private static final int GOLD = 0xfff1cc7d;
    private HudLayout selected = HudLayout.GIFT;
    private Button selector;
    private final java.util.List<Button> profileButtons = new java.util.ArrayList<>();
    private enum Category {
        HUD, EFFECTS, AUDIO, GAMEPLAY, ACCESSIBILITY;

        String key() {
            return "olympus.hud.category." + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private Category category;
    private boolean dragging;
    private int guideX = -1;
    private int guideY = -1;
    private double grabX;
    private double grabY;

    public HudEditorScreen() {
        this(false);
    }

    public HudEditorScreen(boolean openOptions) {
        super(Component.translatable("key.olympus.hud_editor"));
        if (openOptions) category = Category.HUD;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, width, height, 0x5010192b);
    }

    @Override
    protected void init() {
        dragging = false;
        profileButtons.clear();
        if (category != null) {
            initSettings();
            return;
        }
        int x = width / 2 - 149;
        selector = button(x, 72, label(), () -> select(HudLayout.values()[(selected.ordinal() + 1) % HudLayout.values().length]));
        button(x + 74, 20, Component.literal("−"), () -> resize(-10));
        button(x + 130, 20, Component.literal("+"), () -> resize(10));
        button(x + 152, 55, Component.translatable("olympus.hud.options"), () -> {
            category = Category.HUD;
            rebuildWidgets();
        });
        button(x + 209, 49, Component.translatable("olympus.hud.reset"), () -> {
            for (var part : HudLayout.values()) part.reset();
            HudLayout.snap = true;
            HudLayout.readySound = false;
        });
        button(x + 260, 38, Component.translatable("gui.done"), this::onClose);
        for (var profile : HudLayout.Profile.values()) {
            var tab = button(width / 2 - 119 + profile.ordinal() * 80, 78,
                    Component.translatable("olympus.hud.profile." + profile.id), () -> {
                        HudLayout.switchProfile(profile);
                        rebuildWidgets();
                    });
            tab.active = profile != HudLayout.profile;
            tab.setY(toolbarY() + 26);
            profileButtons.add(tab);
        }
    }

    private void initSettings() {
        for (var page : Category.values()) {
            settingButton(-143, page.ordinal(), 105, Component.translatable(page.key()), () -> category = page)
                    .active = page != category;
        }
        settingButton(-143, 5, 105, Component.translatable("gui.back"), () -> category = null);
        switch (category) {
            case HUD -> {
                option(0, toggle("visible", selected.visible), () -> selected.visible = !selected.visible);
                option(1, Component.translatable("olympus.hud.opacity", selected.opacity),
                        () -> selected.opacity = (selected.opacity + 25) % 125);
                option(2, toggle("snap", HudLayout.snap), () -> HudLayout.snap = !HudLayout.snap);
                option(3, toggle("dynamic", selected.dynamic), () -> selected.dynamic = !selected.dynamic);
                option(5, Component.translatable("olympus.hud.reset_part"), selected::reset);
            }
            case EFFECTS -> {
                option(0, toggle("hades", HudLayout.hadesFilter), () -> HudLayout.hadesFilter = !HudLayout.hadesFilter);
                option(1, toggle("stun", HudLayout.stunFilter), () -> HudLayout.stunFilter = !HudLayout.stunFilter);
                option(2, Component.translatable("olympus.hud.particles", ClientPreferences.particles),
                        () -> ClientPreferences.particles = (ClientPreferences.particles + 100) % 125);
            }
            case AUDIO -> {
                option(0, toggle("ready", HudLayout.readySound), () -> HudLayout.readySound = !HudLayout.readySound);
                option(1, Component.translatable("olympus.hud.abilities_volume", ClientPreferences.abilities),
                        () -> ClientPreferences.abilities = (ClientPreferences.abilities + 100) % 125);
                option(2, Component.translatable("olympus.hud.warnings", ClientPreferences.warnings),
                        () -> ClientPreferences.warnings = (ClientPreferences.warnings + 100) % 125);
            }
            case GAMEPLAY -> {
                option(0, toggle("completed", HudLayout.showCompleted), () -> HudLayout.showCompleted = !HudLayout.showCompleted);
                option(1, toggle("flight", ClientPreferences.toggleFlight), () -> ClientPreferences.toggleFlight = !ClientPreferences.toggleFlight);
                option(2, toggle("messages", ClientPreferences.questMessages), () -> ClientPreferences.questMessages = !ClientPreferences.questMessages);
                option(3, toggle("damage", ClientPreferences.damageNumbers), () -> ClientPreferences.damageNumbers = !ClientPreferences.damageNumbers);
                option(4, toggle("bank", ClientPreferences.bank), () -> ClientPreferences.bank = !ClientPreferences.bank);
            }
            case ACCESSIBILITY -> {
                option(0, toggle("shake", HudLayout.shake), () -> {
                    HudLayout.shake = !HudLayout.shake;
                    if (!HudLayout.shake) CameraShake.clear();
                });
                option(1, Component.translatable("olympus.hud.palette." + ClientPreferences.palette),
                        () -> ClientPreferences.palette = (ClientPreferences.palette + 1) % 3);
                option(2, toggle("reduced", ClientPreferences.reducedLightning), () -> ClientPreferences.reducedLightning = !ClientPreferences.reducedLightning);
            }
        }
    }

    private Component toggle(String key, boolean active) {
        return Component.translatable("olympus.hud." + key + (active ? ".on" : ".off"));
    }

    private void option(int row, Component message, Runnable change) {
        settingButton(-24, row, 167, message, change);
    }

    private Button settingButton(int x, int row, int w, Component message, Runnable change) {
        return addRenderableWidget(Button.builder(message, b -> {
            change.run();
            rebuildWidgets();
        }).bounds(width / 2 + x, height / 2 - 56 + row * 22, w, 20).build());
    }

    private Button button(int x, int w, Component message, Runnable action) {
        return addRenderableWidget(Button.builder(message, b -> action.run()).bounds(x, 8, w, 20).build());
    }

    private Component label() {
        return Component.translatable("olympus.hud." + selected.id);
    }

    private void select(HudLayout part) {
        selected = part;
        selector.setMessage(label());
    }

    private void resize(int delta) {
        selected.percent = Math.clamp(selected.percent + delta, 50, 200);
    }

    private HudLayout at(double x, double y) {
        if (selected.preview(width, height).contains(x, y)) return selected;
        for (var part : HudLayout.values()) {
            if (part.preview(width, height).contains(x, y)) return part;
        }
        return null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        if (category != null) return false;
        var hit = at(event.x(), event.y());
        if (hit == null || event.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;
        select(hit);
        var box = selected.preview(width, height);
        guideX = guideY = -1;
        grabX = event.x() - box.x();
        grabY = event.y() - box.y();
        dragging = true;
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (!dragging) return super.mouseDragged(event, dx, dy);
        double x = event.x() - grabX;
        double y = event.y() - grabY;
        if (HudLayout.snap) {
            x = align(x, true);
            y = align(y, false);
        }
        selected.move(width, height, x, y);
        return true;
    }

    private double align(double position, boolean horizontal) {
        int limit = horizontal ? width : height;
        var box = selected.preview(width, height);
        int size = horizontal ? box.width() : box.height();
        var axis = new SnapAxis(position, size, limit);
        axis.match(0, 0);
        axis.match(limit / 2, size / 2);
        axis.match(limit, size);
        for (var part : HudLayout.values()) {
            if (part == selected || !part.visible) continue;
            var other = part.preview(width, height);
            int start = horizontal ? other.x() : other.y();
            int extent = horizontal ? other.width() : other.height();
            axis.match(start, 0);
            axis.match(start + extent, size);
            axis.match(start + extent / 2, size / 2);
            axis.match(start, size + 3);
            axis.match(start + extent, -3);
        }
        if (horizontal) guideX = axis.guide;
        else guideY = axis.guide;
        return axis.result;
    }

    private static final class SnapAxis {
        private final double position;
        private final int max;
        private double distance = 5;
        private double result;
        private int guide = -1;

        SnapAxis(double position, int size, int limit) {
            this.position = position;
            this.result = position;
            this.max = limit - size;
        }

        void match(int line, int offset) {
            int candidate = line - offset;
            double gap = Math.abs(candidate - position);
            if (candidate < 0 || candidate > max || gap >= distance) return;
            result = candidate;
            distance = gap;
            guide = line;
        }
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (!dragging) return super.mouseReleased(event);
        dragging = false;
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (category != null || vertical == 0) return false;
        var hit = at(x, y);
        if (hit != null) select(hit);
        resize(vertical > 0 ? 10 : -10);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (AscentScreen.HUD_EDITOR.matches(event) || (category != null && AscentScreen.OPTIONS.matches(event))) {
            onClose();
            return true;
        }
        if (category == null && AscentScreen.OPTIONS.matches(event)) {
            category = Category.HUD;
            rebuildWidgets();
            return true;
        }
        if (category != null) return super.keyPressed(event);
        var box = selected.preview(width, height);
        switch (event.key()) {
            case InputConstants.KEY_LEFT -> selected.move(width, height, box.x() - 1, box.y());
            case InputConstants.KEY_RIGHT -> selected.move(width, height, box.x() + 1, box.y());
            case InputConstants.KEY_UP -> selected.move(width, height, box.x(), box.y() - 1);
            case InputConstants.KEY_DOWN -> selected.move(width, height, box.x(), box.y() + 1);
            default -> { return super.keyPressed(event); }
        }
        return true;
    }

    @Override
    public void removed() {
        HudLayout.save();
    }

    private int toolbarY() {
        // Keep the grab area accessible even when a panel is dragged under the buttons.
        for (var part : HudLayout.values()) {
            var box = part.preview(width, height);
            int reach = box.y() < 33 ? 153 : 123;
            if (box.y() < 55 && box.x() < width / 2 + reach && box.x() + box.width() > width / 2 - reach) {
                return height - 79;
            }
        }
        return 4;
    }

    private void drawSettings(GuiGraphicsExtractor g, int x, int y) {
        g.fill(x - 151, y - 82, x + 151, y + 82, 0xff111929);
        g.outline(x - 151, y - 82, 302, 164, GOLD);
        g.fill(x - 32, y - 75, x - 31, y + 75, 0xff48536a);
        int top = y - 56 + category.ordinal() * 22;
        g.fill(x - 147, top, x - 145, top + 20, GOLD);
        g.centeredText(font, Component.translatable("olympus.hud.options"), x - 91, y - 73, GOLD);
        var profile = Component.translatable("olympus.hud.profile." + HudLayout.profile.id);
        var scope = switch (category) {
            case HUD -> label().copy().append(" · ").append(profile);
            case AUDIO -> Component.translatable("olympus.hud.audio_scope", profile);
            default -> Component.translatable("olympus.hud.all_profiles");
        };
        g.centeredText(font, scope, x + 59, y - 73, GOLD);
        if (category == Category.HUD) {
            g.centeredText(font, Component.translatable("olympus.hud.dynamic.hint"), x + 59, y + 36, 0xffafbed3);
        } else {
            int lineY = y + (category == Category.GAMEPLAY ? 56 : 15);
            for (var line : font.split(Component.translatable(category.key() + ".hint"), 159)) {
                g.text(font, line, x - 20, lineY, 0xffafbed3);
                lineY += 11;
            }
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        if (dragging) {
            if (guideX >= 0) g.fill(guideX, 0, guideX + 1, height, 0x99f1cc7d);
            if (guideY >= 0) g.fill(0, guideY, width, guideY + 1, 0x99f1cc7d);
        }
        for (var part : HudLayout.values()) {
            if (part != selected) draw(g, part);
        }
        draw(g, selected);
        int middle = width / 2;
        if (category != null) {
            drawSettings(g, middle, height / 2);
            super.extractRenderState(g, mouseX, mouseY, delta);
            return;
        }
        int top = toolbarY();
        for (var widget : children()) {
            if (widget instanceof Button button) button.setY(top + (profileButtons.contains(button) ? 26 : 4));
        }
        g.fill(middle - 153, top, middle + 153, top + 28, 0xf0111929);
        g.fill(middle - 123, top + 28, middle + 123, top + 50, 0xf0111929);
        int tab = middle - 118 + 80 * HudLayout.profile.ordinal();
        g.fill(tab, top + 46, tab + 76, top + 48, GOLD);
        g.fill(middle - 153, top, middle + 153, top + 1, GOLD);
        g.centeredText(font, selected.percent + "%", middle - 37, top + 10, GOLD);
        if (!dragging) {
            var hint = Component.translatable("olympus.hud.hint");
            int half = font.width(hint) / 2 + 5;
            g.fill(middle - half, top + 50, middle + half, top + 63, 0xe0111929);
            g.centeredText(font, hint, middle, top + 52, 0xfff5e7c7);
        }
        super.extractRenderState(g, mouseX, mouseY, delta);
    }

    private void draw(GuiGraphicsExtractor g, HudLayout part) {
        var box = part.preview(width, height);
        box.begin(g);
        AscentHud.preview(g, part);
        box.end(g);
        if (!part.visible) {
            g.fill(box.x(), box.y(), box.x() + box.width(), box.y() + box.height(), 0xc0111929);
            var hidden = Component.translatable("olympus.hud.hidden");
            Component badge = font.width(hidden) + 4 <= box.width() ? hidden : Component.literal("✕");
            g.centeredText(font, badge, box.x() + box.width() / 2,
                    box.y() + box.height() / 2 - 4, 0xffffb3a5);
        }
        g.outline(box.x() - 1, box.y() - 1, box.width() + 2, box.height() + 2, part == selected ? GOLD : 0x9996b2cd);
    }
}
