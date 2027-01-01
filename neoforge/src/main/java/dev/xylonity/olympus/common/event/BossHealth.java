package dev.xylonity.olympus.common.event;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.world.entity.Mob;

public final class BossHealth {
    private BossHealth() {}

    // The final translation argument carries the phase layout with the bar, even outside entity tracking range.
    public static void update(ServerBossEvent bar, Mob boss, String phases) {
        bar.setProgress(boss.getHealth() / boss.getMaxHealth());
        bar.setName(Component.translatable("olympus.boss.health", boss.getDisplayName(),
                (int) Math.ceil(boss.getHealth()), (int) Math.ceil(boss.getMaxHealth()), phases));
    }
}
