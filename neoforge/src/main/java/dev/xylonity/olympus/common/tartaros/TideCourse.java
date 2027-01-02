package dev.xylonity.olympus.common.tartaros;

import net.minecraft.core.BlockPos;

import java.util.List;

public final class TideCourse {
    public static final List<BlockPos> HATCHES = List.of(
            new BlockPos(190, 99, 0), new BlockPos(197, 102, 0),
            new BlockPos(215, 101, -3), new BlockPos(226, 104, 3),
            new BlockPos(237, 101, 1), new BlockPos(248, 103, -3),
            new BlockPos(259, 104, 3), new BlockPos(270, 101, -3),
            new BlockPos(281, 103, 2));
    public static final BlockPos BELL = new BlockPos(294, 106, 0);
    public static final int WEST = 204;
    public static final int EAST = BELL.getX();
    public static final int WIDTH = 6;

    public static int battery(int x) {
        return 209 + 11 * Math.clamp((x - WEST) / 11, 0, 7);
    }

    private TideCourse() {}
}
