package dev.xylonity.olympus.mixins;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.BossEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BossHealthOverlay.class)
abstract class BossHealthOverlayMixin {
    @Inject(method = "extractBar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IILnet/minecraft/world/BossEvent;)V",
            at = @At("TAIL"))
    private void olympus$phases(GuiGraphicsExtractor graphics, int x, int y, BossEvent bar, CallbackInfo ci) {
        if (!(bar.getName().getContents() instanceof TranslatableContents text)
                || !text.getKey().equals("olympus.boss.health") || text.getArgs().length != 4) return;
        String layout = text.getArgs()[3].toString();
        if (layout.equals("kronos")) {
            graphics.fill(x + 27, y - 1, x + 28, y + 6, 0xffffdc72);
            layout = "2";
        }
        if (layout.length() != 1) return;
        int segments = layout.charAt(0) - '0';
        if (segments > 6) return;
        for (int i = 1; i < segments; i++) {
            int mark = x + Math.round(182f * i / segments);
            graphics.fill(mark, y - 1, mark + 1, y + 6, 0xffffdc72);
        }
    }
}
