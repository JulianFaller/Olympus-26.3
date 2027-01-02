package dev.xylonity.olympus.common.tartaros;

import dev.xylonity.olympus.registry.OlympusBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Every operation writes only its own column. Neither generation order nor neighboring
 * chunks affect the paths. All surfaces use the y of the floor, feet are one block above.
 */
final class TartarosTerrain {
    private static final Block DARK = OlympusBlocks.PRISON_STONE.get();
    private static final Block BRONZE = OlympusBlocks.BRONZE_PLATE.get();
    private static final Block WHITE = OlympusBlocks.LIMESTONE.get();
    private static final Block SALT = OlympusBlocks.SALTSTONE.get();
    private static final Block ASH = OlympusBlocks.ASH_BRICKS.get();
    private static final Block LIGHT = Blocks.OCHRE_FROGLIGHT;
    private static final int FLOOR = 95;
    private static final int DISTANCE = 192;

    private final WorldGenLevel level;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    private final long seed;
    private int x;
    private int z;

    TartarosTerrain(WorldGenLevel level) {
        this.level = level;
        seed = level.getSeed();
    }

    // Upgrade previously generated alpha terrain once. Never replace a player's construction.
    static void ensureChains(net.minecraft.server.level.ServerLevel level) {
        var data = dev.xylonity.olympus.common.ascent.Pantheon.get(level.getServer());
        if (data.afterHours().getBooleanOr("chainsPlaced", false)) return;
        var terrain = new TartarosTerrain(level);
        for (terrain.x = -16; terrain.x <= 16; terrain.x++) {
            for (terrain.z = -223; terrain.z <= -179; terrain.z++) terrain.chains();
        }
        data.afterHours().putBoolean("chainsPlaced", true);
        data.setDirty();
    }

    private void put(int y, Block block) {
        if (level instanceof net.minecraft.server.level.ServerLevel && !level.isEmptyBlock(pos.set(x, y, z))) return;
        level.setBlock(pos.set(x, y, z), block.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    private void stack(int low, int high, Block block) {
        for (int y = low; y <= high; y++) {
            put(y, block);
        }
    }

    private int noise(int u, int v, int bound) {
        long value = seed ^ (341873128712L * u + 132897987541L * v);
        value = (value ^ value >>> 33) * 0xff51afd7ed558ccdL;
        value = (value ^ value >>> 33) * 0xc4ceb9fe1a85ec53L;
        return Math.floorMod(value ^ value >>> 33, bound);
    }

    void column(int x, int z) {
        this.x = x;
        this.z = z;
        int ax = Math.abs(x);
        int az = Math.abs(z);
        int major = Math.max(ax, az);
        int minor = Math.min(ax, az);
        if (major > 248 || (minor > 54 && major > 150)) {
            outskirts();
            return;
        }
        depths();
        double radius = Math.hypot(ax, az);
        // Keep the stairwell open, even where it intersects the lip of the arrival island.
        if (x >= 18 && x < 76 && z >= 23 && z <= 29) {
            return;
        }
        if (radius <= 48 || (ax <= 12 && z >= -48 && z <= -38)) {
            plaza(radius, ax, minor, major);
        } else if (major >= DISTANCE - 46 && Math.hypot(major - DISTANCE, minor) <= 46) {
            region(major - DISTANCE, minor);
        } else if (major <= DISTANCE && (z >= -48 || z <= -67)
                && (minor <= 3 || (z <= -67 && z >= -76 && ax <= 8))) {
            int depth = 2 + Math.max(0, 7 - Math.abs(major % 24 - 12));
            stack(FLOOR - depth, FLOOR - 1, Blocks.POLISHED_BASALT);
            path(minor, major);
        }
    }

    private void path(int minor, int major) {
        put(FLOOR, minor == 2 ? BRONZE : DARK);
        if (minor == 3 && major % 12 == 0) {
            stack(96, 97, BRONZE);
            put(98, Blocks.SOUL_LANTERN);
        } else if (minor == 3 && major % 4 == 0) {
            put(95, LIGHT);
        }
    }

    private void plaza(double radius, int ax, int minor, int major) {
        int depth = (int) (4 + Math.max(0, 48 - radius) * 0.43) + noise(x, z, 5);
        stack(FLOOR - depth, FLOOR - 1, Blocks.BASALT);
        int ring = (int) radius;
        if (minor <= 3 && major > 12) {
            path(minor, major);
        } else {
            put(FLOOR, switch (ring) {
                case 3, 10, 12, 31, 47 -> BRONZE;
                case 11 -> LIGHT;
                default -> noise(x, z, 8) == 0 ? Blocks.POLISHED_BLACKSTONE : DARK;
            });
        }
        if (ring == 32 && minor >= 6 && (ax % 8 == 0 || Math.abs(z) % 8 == 0)) {
            stack(96, 97, BRONZE);
            stack(98, 102 + noise(x, z, 6), Blocks.POLISHED_BASALT);
            put(103 + noise(x, z, 6), LIGHT);
        }
        // The gate itself is installed after all four arrival chunks are loaded.
        if (ax <= 5 && Math.abs(z - 6) <= 2) {
            put(95, ax == 5 || Math.abs(z - 6) == 2 ? LIGHT : BRONZE);
        }
        if (z <= -35 && z >= -46 && ax <= 9) {
            tower(ax);
        }
        if ((z == -48 && ax >= 3 && ax <= 12) || (ax == 12 && z <= -39)) {
            put(96, BRONZE);
            if (ax % 4 == 0 && z == -48) {
                put(97, Blocks.SOUL_LANTERN);
            }
        }
    }

    private void tower(int ax) {
        int dz = Math.abs(z + 41);
        if (ax <= 7 && dz <= 4) {
            int arch = ax >= 5 ? 96 : 105 - ax * ax / 5;
            stack(arch, 121, DARK);
            put(arch, BRONZE);
            put(106, BRONZE);
            put(120, BRONZE);
            stack(122, 128 - Math.max(ax, dz), Blocks.POLISHED_BLACKSTONE);
            put(129 - Math.max(ax, dz), BRONZE);
            if (ax == 0 && dz == 0) {
                stack(130, 134, Blocks.IRON_CHAIN);
                put(135, LIGHT);
            }
        }
        if ((ax == 8 || ax == 9) && dz <= 5 && dz >= 4) {
            stack(96, 123, Blocks.POLISHED_BASALT);
            for (int h : new int[]{96, 103, 105, 119, 122}) {
                put(h, BRONZE);
            }
            put(124, LIGHT);
        }
        if (z == -36) {
            for (int dy = -7; dy <= 7; dy++) {
                double r = Math.hypot(ax, dy);
                if (r <= 7.3) {
                    put(113 + dy, r > 6.4 ? BRONZE : Blocks.POLISHED_BLACKSTONE);
                }
            }
            for (int tick = 0; tick < 13; tick++) {
                double angle = (tick == 12 ? 0.5 : tick) * Math.PI / 6;
                if (Math.round(6 * Math.sin(angle)) == x) {
                    put(113 + (int) Math.round(6 * Math.cos(angle)), tick == 12 ? Blocks.SEA_LANTERN : LIGHT);
                }
            }
        }
    }

    private void chains() {
        int ax = Math.abs(x);
        if (z == -184 && (ax == 5 || ax == 0)) {
            put(95, BRONZE);
            put(96, Blocks.GILDED_BLACKSTONE);
        }
        // Alternating upright and flat links hang between the two limestone needles.
        if (ax >= 12 && Math.abs(z + 195) <= 2) {
            stack(96, 114 - Math.abs(ax - 14) * 2 - Math.abs(z + 195), WHITE);
            if (ax == 14 && z == -195) put(115, LIGHT);
        }
        if (ax <= 14) {
            int height = 106 + ax * ax / 32;
            int link = Math.floorDiv(x + 2, 4);
            int edge = Math.abs(x - link * 4);
            if (link % 2 == 0 && z == -195) {
                put(height - 1, BRONZE);
                put(height + 1, BRONZE);
                if (edge == 2) put(height, BRONZE);
            } else if (link % 2 != 0 && Math.abs(z + 195) == 1) {
                put(height, BRONZE);
            }
            if (z == -195 && edge == 2) stack(height - 1, height + 1, BRONZE);
        }
        if (ax == 8 && z == -195 || ax == 0 && z == -199) {
            int y = ax == 8 ? 99 : 101;
            stack(96, y - 1, BRONZE);
            put(y, Blocks.SEA_LANTERN);
            if (ax != 0) stack(y + 1, 105, Blocks.IRON_CHAIN);
        }
        // Fallen shaft slopes up towards the player. Keep the sight line above B clear.
        if (ax <= 2 && z <= -208) {
            int y = 102 + (z + 208) / 3;
            stack(Math.max(96, y - 2), y + 1, z % 4 == 0 ? BRONZE : WHITE);
            if (ax == 0) put(y + 2, BRONZE);
        }
        if (ax == 0 && z == -207) {
            stack(102, 104, BRONZE);
            put(105, Blocks.SEA_LANTERN);
        }
    }

    private void region(int offset, int minor) {
        boolean north = z < -140;
        boolean east = x > 140;
        boolean south = z > 140;
        Block material = north ? WHITE : east ? SALT : south ? DARK : ASH;
        int radius = (int) Math.hypot(offset, minor);
        int variation = noise(x, z, 5);
        int height = minor <= 4 || radius < 10 ? 0 : (radius - 10) / 8;
        int top = FLOOR + height;
        stack(87 - (46 - radius) / 2 - variation, top - 1, south ? Blocks.BLACKSTONE : Blocks.BASALT);
        if (minor <= 3 && offset < -8) {
            path(minor, DISTANCE + offset);
        } else {
            put(top, material);
        }
        if (north && Math.abs(x) <= 16 && z >= -223 && z <= -179) {
            chains();
            return;
        }
        if (east && radius <= 28) {
            // Complete glass envelope, including rim and underside, before water ticks.
            put(109, (x + z) % 11 == 0 ? Blocks.SEA_LANTERN : Blocks.GLASS);
            stack(110, 112, radius == 28 ? Blocks.GLASS : Blocks.WATER);
            put(113, Blocks.GLASS);
        }
        if (minor < 6 || radius < 10) {
            return;
        }
        int detail = noise(x, z, 100);
        if (north) {
            if (radius > 26 && detail < 10) {
                stack(top + 1, top + 5 + noise(x, z, 16), WHITE);
            } else if (minor == 9 && offset % 14 == 0) {
                stack(top + 1, top + 3, BRONZE);
                stack(top + 4, 137, Blocks.IRON_CHAIN);
                put(138, Blocks.SEA_LANTERN);
                stack(139, 142, WHITE);
            } else if (detail < 18) {
                put(top, Blocks.PALE_MOSS_BLOCK);
                put(top + 1, Blocks.PALE_MOSS_CARPET);
            }
        } else if (east) {
            if (detail < 8) {
                stack(top + 1, top + 1 + variation / 2, Blocks.DEAD_TUBE_CORAL_BLOCK);
            } else if (detail < 12) {
                put(top, Blocks.SEA_LANTERN);
            }
        } else if (south) {
            if (detail < 14) {
                put(top, Blocks.CRYING_OBSIDIAN);
                if (detail < 4) {
                    stack(top + 1, top + variation, Blocks.AMETHYST_BLOCK);
                    put(top + variation + 1, Blocks.AMETHYST_CLUSTER);
                }
            } else if (detail < 30) {
                put(top, Blocks.SCULK);
                put(top + 1, Blocks.MOSS_CARPET);
            }
        } else if (Math.abs(offset % 16) <= 2 && Math.abs(minor % 16) <= 2) {
            // Charred, forked trunks. Each branch uses its trunk's terrace height.
            int rootRadius = (int) Math.hypot(offset / 16 * 16, minor / 16 * 16);
            int root = FLOOR + (rootRadius - 10) / 8;
            int u = Math.abs(offset % 16);
            int v = minor % 16;
            if (u == 0 && v == 0) stack(root + 1, root + 5, Blocks.BASALT);
            if (u == 0 && v == 1) stack(root + 4, root + 6, Blocks.SMOOTH_BASALT);
            if (u == 1 && v == 0) stack(root + 3, root + 4, Blocks.BASALT);
            if (u == 2 && v == 0) stack(root + 4, root + 5, Blocks.SMOOTH_BASALT);
        } else if (offset % 11 == 0 && detail < 82) {
            stack(top + 1, top + 1 + variation, ASH);
        } else if (detail < 3) {
            stack(top + 1, top + 2 + variation, Blocks.BASALT);
        } else if (detail < 8) {
            put(top, Blocks.SHROOMLIGHT);
        }
    }

    private void landing(int y, Block block) {
        stack(y - 3, y - 1, Blocks.BLACKSTONE);
        put(y, block);
    }

    private void depths() {
        if (x >= 18 && x < 76 && z >= 23 && z <= 29) {
            int height = 95 - (x - 18) / 2;
            landing(height, Math.abs(z - 26) == 3 ? LIGHT : DARK);
        }
        // The lowest walkway crosses underneath the first staircase near (64, 26).
        if (x >= 76 && x <= 123 && z >= 17 && z <= 36) {
            landing(66 - (x - 76) / 3, z == 17 || z == 36 ? BRONZE : WHITE);
        } else if (x >= 119 && x <= 123 && z >= 37 && z <= 64) {
            landing(51 - (z - 37) / 2, x == 119 || x == 123 ? LIGHT : DARK);
        } else if (Math.hypot(x - 121, z - 82) <= 18) {
            double r = Math.hypot(x - 121, z - 82);
            if (r <= 16) {
                landing(35, SALT);
                stack(36, 37, Blocks.WATER);
            } else {
                landing(37, BRONZE);
            }
        } else if (x >= 84 && x <= 104 && Math.abs(z - 82) <= 2) {
            landing(37 - (104 - x) / 2, Math.abs(z - 82) == 2 ? LIGHT : DARK);
        } else if (Math.hypot(x - 64, z - 82) <= 20) {
            landing(27, (int) Math.hypot(x - 64, z - 82) % 5 == 0 ? BRONZE : ASH);
        } else if (Math.abs(x - 64) <= 2 && z >= 0 && z <= 63) {
            landing(Math.max(14, 27 - (63 - z) / 3), Math.abs(x - 64) == 2 ? LIGHT : DARK);
        } else if (x >= 32 && x <= 62 && Math.abs(z) <= 2) {
            landing(14, Math.abs(z) == 2 ? LIGHT : DARK);
        } else if (Math.hypot(x, z) <= 32) {
            int radius = (int) Math.hypot(x, z);
            landing(14, radius == 31 || radius == 26 || radius == 5 ? BRONZE : DARK);
            if (radius == 28 || radius == 29) {
                double hour = Math.atan2(x, -z) * 6 / Math.PI;
                if (Math.abs(hour - Math.rint(hour)) < 0.06 || Math.abs(hour - 0.5) < 0.06) {
                    put(14, LIGHT);
                }
            }
        }
    }

    private void outskirts() {
        int gridX = Math.floorDiv(x, 64);
        int gridZ = Math.floorDiv(z, 64);
        int u = Math.floorMod(x, 64) - 24 - noise(gridX, gridZ, 16);
        int v = Math.floorMod(z, 64) - 24 - noise(gridZ, gridX, 16);
        int radius = 8 + noise(gridX, gridZ, 14);
        double distance = Math.hypot(u, v);
        if (distance + noise(x, z, 4) <= radius) {
            int top = 52 + noise(gridZ, gridX, 89);
            stack(top - (int) (radius - distance) * 2 - 3, top, Blocks.BASALT);
            if (noise(x, z, 31) == 0) {
                put(top, Blocks.CRYING_OBSIDIAN);
            }
        }
    }
}
