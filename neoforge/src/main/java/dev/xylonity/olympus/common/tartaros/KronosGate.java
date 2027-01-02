package dev.xylonity.olympus.common.tartaros;

import dev.xylonity.olympus.common.block.TimeGateBlock.Part;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import dev.xylonity.olympus.registry.OlympusBlocks;

import java.util.ArrayList;
import java.util.List;

/** Only the dedicated gate block is used, including the masonry, so closing never mines terrain. */
public final class KronosGate {
    public record Cell(int x, int y, int z, Part part) {
        BlockPos at(BlockPos base) {
            return base.offset(x, y, z);
        }
    }

    // A compact gate can carry its own removable landing when there is no natural floor.
    static final List<Cell> SMALL = List.of(new Cell(0, 0, 0, Part.COMPACT),
            new Cell(0, 1, 0, Part.COMPACT), new Cell(0, 2, 0, Part.COMPACT));
    static final List<Cell> SUPPORTED = supported();
    public static final List<Cell> LARGE = build();

    private static List<Cell> supported() {
        var cells = new ArrayList<Cell>();
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                cells.add(new Cell(x, -1, z, x * z == 0 ? Part.BRICKS : Part.SEAL));
            }
        }
        cells.addAll(SMALL);
        return List.copyOf(cells);
    }

    private static List<Cell> build() {
        var cells = new ArrayList<Cell>();
        for (int x = -2; x <= 2; x++) {
            for (int y = 0; y < 9; y++) cells.add(new Cell(x, y, 0, Part.VORTEX));
        }
        for (int side : new int[]{-1, 1}) {
            for (int y = 0; y < 9; y++) {
                cells.add(new Cell(side * 3, y, 0, y == 1 || y == 8 ? Part.EMBER : Part.OBSIDIAN));
                cells.add(new Cell(side * 4, y, 0, y == 6 ? Part.EMBER : y % 3 == 2 ? Part.CRACKED : Part.BRICKS));
                for (int z : new int[]{-1, 1}) {
                    if (y < 2 || y == 8) cells.add(new Cell(side * 4, y, z, y == 8 ? Part.SEAL : Part.BRICKS));
                    if (y == 0) cells.add(new Cell(side * 3, y, z, Part.CRACKED));
                }
            }
            cells.add(new Cell(side * 5, 0, 0, Part.BRICKS));
            cells.add(new Cell(side * 5, 11, 0, Part.BRICKS));
            cells.add(new Cell(side * 2, 11, 0, Part.CRACKED));
        }
        for (int x = -5; x <= 5; x++) {
            cells.add(new Cell(x, 9, 0, Math.abs(x) < 3 ? Part.OBSIDIAN : Part.BRICKS));
            cells.add(new Cell(x, 10, 0, x % 3 == 0 ? Part.SEAL : Part.CRACKED));
        }
        return List.copyOf(cells);
    }

    static boolean clear(BlockState state) {
        return state.isAir() || state.is(Blocks.SHORT_GRASS) || state.is(Blocks.TALL_GRASS);
    }

    // Only recognize the complete original structure at the fixed return coordinates.
    static boolean oldArch(ServerLevel level) {
        var base = PortalTravel.EXIT;
        for (int x = -2; x <= 2; x++) {
            boolean pillar = Math.abs(x) == 2;
            if (!level.getBlockState(base.offset(x, 4, 0)).is(pillar ? Blocks.OCHRE_FROGLIGHT
                    : OlympusBlocks.BRONZE_PLATE.get())) return false;
            if (pillar) {
                for (int y = 0; y < 4; y++) {
                    if (!level.getBlockState(base.offset(x, y, 0)).is(OlympusBlocks.PRISON_STONE.get())) return false;
                }
            }
        }
        return true;
    }

    static boolean fits(ServerLevel level, BlockPos base) {
        for (int x = -4; x <= 4; x++) {
            if (!PortalTravel.safeColumn(level, base.offset(x, 0, 0), 0)) return false;
        }
        int ceiling = PortalTravel.ceiling(level);
        for (var cell : LARGE) {
            var pos = cell.at(base);
            if (pos.getY() > ceiling || !level.getWorldBorder().isWithinBounds(pos)
                    || !clear(level.getBlockState(pos))) return false;
        }
        return true;
    }
}
