package dev.xylonity.olympus.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.util.ArrayDeque;

public final class DiscoveryTitle {
    private static final ArrayDeque<Component> pending = new ArrayDeque<>();
    private static int started = -1;

    private DiscoveryTitle() {}

    static void show(String site) {
        pending.add(Component.translatable("structure.olympus." + site));
    }

    static void clear() {
        pending.clear();
        started = -1;
    }

    public static boolean visible() {
        return started >= 0;
    }

    static void draw(GuiGraphicsExtractor g, int tick) {
        if (pending.isEmpty()) return;
        if (started < 0 || tick < started) started = tick;
        int age = tick - started;
        if (age >= 70) {
            pending.remove();
            started = -1;
            return;
        }
        int alpha = Math.min(255, Math.min(age * 26, (70 - age) * 13));
        if (alpha < 4) return;
        var font = Minecraft.getInstance().font;
        var name = pending.element();
        var heading = Component.translatable("olympus.discovered");
        int x = g.guiWidth() / 2;
        int y = g.guiHeight() / 4;
        int edge = font.width(heading) / 2 + 7;
        int gold = (alpha << 24) | 0xf1cc7d;
        g.fill(x - edge - 25, y + 4, x - edge, y + 5, gold);
        g.fill(x + edge, y + 4, x + edge + 25, y + 5, gold);
        g.centeredText(font, heading, x, y, gold);
        float scale = Math.min(2f, (g.guiWidth() - 24f) / Math.max(1, font.width(name)));
        g.pose().pushMatrix().translate(x, y + 14).scale(scale);
        g.centeredText(font, name, 0, 0, (alpha << 24) | 0xfff4d9);
        g.pose().popMatrix();
    }
}
