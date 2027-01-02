package dev.xylonity.olympus.common.tartaros;

import net.minecraft.core.BlockPos;

/** Shared coordinates for the causeway, ambushes and the gate. */
public final class SoulRoad {
    public static final BlockPos GATE = new BlockPos(0, 72, 330);
    public static final BlockPos LANTERN = GATE.east(2).above();
    public static final BlockPos START = new BlockPos(0, 96, 187);
    public static final int BATTLES = 4;

    public static int arena(int index) {
        return switch (index) {
            case 0 -> 216;
            case 1 -> 251;
            case 2 -> 282;
            case 3 -> 314;
            default -> throw new IllegalArgumentException();
        };
    }

    public static int center(int z) {
        if (z < 239 || z > 322) return 0;
        return (int) Math.round(5 * Math.sin((z - 239) * Math.PI / 41.5));
    }

    public static int height(int z) {
        // Eight steps between each pair of level fighting platforms.
        return 96 - Math.clamp(z - 238, 0, 8) - Math.clamp((z - 261) / 2, 0, 8)
                - Math.clamp((z - 293) / 2, 0, 8);
    }

    public static BlockPos point(int z) {
        return new BlockPos(center(z), height(z), z);
    }

    private SoulRoad() {}
}
