package dev.xylonity.olympus.common.tartaros;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Local coordinates face away from the arrival plaza. Positive lateral offsets are to the right. */
public enum TrialGate {
    ZEUS(Direction.NORTH, "zeus", 0xffdf70),
    POSEIDON(Direction.EAST, "poseidon", 0x54f5ec),
    HADES(Direction.SOUTH, "hades", 0xd599ff),
    ARES(Direction.WEST, "ares", 0xff7357);

    public static final List<TrialGate> ALL = List.of(values());
    public final Direction direction;
    public final String id;
    public final int color;
    public final BlockPos center;
    public final AABB bounds;
    public final Vec3 pivot;

    TrialGate(Direction direction, String id, int color) {
        this.direction = direction;
        this.id = id;
        this.color = color;
        center = at(0, 95, 58);
        bounds = new AABB(Vec3.atCenterOf(at(-12, 72, 32)), Vec3.atCenterOf(at(12, 137, 69))).inflate(1);
        pivot = Vec3.atCenterOf(at(0, 113, 36)).subtract(direction.getStepX() * 0.7, 0, direction.getStepZ() * 0.7);
    }

    public BlockPos at(int lateral, int y, int distance) {
        return new BlockPos(direction.getStepX() * distance - direction.getStepZ() * lateral, y,
                direction.getStepZ() * distance + direction.getStepX() * lateral);
    }

    public static TrialGate forColumn(int x, int z) {
        if (Math.abs(x) > Math.abs(z)) return x > 0 ? POSEIDON : ARES;
        return z > 0 ? HADES : ZEUS;
    }

    public int lateral(int x, int z) {
        return direction.getStepX() * z - direction.getStepZ() * x;
    }
}
