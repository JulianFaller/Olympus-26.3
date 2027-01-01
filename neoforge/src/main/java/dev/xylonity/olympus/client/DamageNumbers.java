package dev.xylonity.olympus.client;

import dev.xylonity.olympus.network.payload.DamageNumberPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayDeque;
import java.util.Locale;

final class DamageNumbers {
    private record Hit(String text, boolean incoming, int color, int tick) {}
    private static final ArrayDeque<Hit> hits = new ArrayDeque<>();

    static void clear() {
        hits.clear();
    }

    static void show(DamageNumberPayload payload) {
        var player = Minecraft.getInstance().player;
        if (player == null || !ClientPreferences.damageNumbers || !(payload.amount() > 0)) return;
        if (hits.size() == 5) hits.removeLast();
        String text = String.format(Locale.ROOT, "%.1f", payload.amount());
        String prefix = switch (payload.kind()) {
            case CRITICAL -> "✦";
            case LIGHTNING -> "⚡";
            case HEAL -> "+";
            default -> "";
        };
        int color = switch (payload.kind()) {
            case CRITICAL -> 0xffff9933;
            case LIGHTNING -> 0xff65cdff;
            case HEAL -> 0xff63ec84;
            default -> payload.incoming() ? ClientPreferences.danger() : 0xfff1f5ff;
        };
        if (payload.incoming() && payload.kind() != DamageNumberPayload.Kind.HEAL) prefix += "−";
        hits.addFirst(new Hit(prefix + text, payload.incoming(), color, player.tickCount));
    }

    static void draw(GuiGraphicsExtractor g, int tick) {
        if (!ClientPreferences.damageNumbers) {
            clear();
            return;
        }
        hits.removeIf(hit -> tick < hit.tick || tick - hit.tick >= 24);
        int leftRow = 0;
        int rightRow = 0;
        for (var hit : hits) {
            int age = tick - hit.tick;
            int alpha = Math.min(255, (24 - age) * 32);
            int row = hit.incoming ? leftRow++ : rightRow++;
            g.centeredText(Minecraft.getInstance().font, hit.text, g.guiWidth() / 2 + (hit.incoming ? -32 : 32),
                    g.guiHeight() / 2 - 12 - row * 11 - age / 3, (alpha << 24) | (hit.color & 0xffffff));
        }
    }
}
