package dev.xylonity.olympus.common.tartaros;

import dev.xylonity.olympus.registry.OlympusBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.BitSet;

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
    private final BitSet placed = new BitSet();
    private final long seed;
    private int placedX = Integer.MIN_VALUE;
    private int placedZ = Integer.MIN_VALUE;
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

    private void put(int y, BlockState state) {
        if (level instanceof net.minecraft.server.level.ServerLevel) {
            if (x != placedX || z != placedZ) {
                placed.clear();
                placedX = x;
                placedZ = z;
            }
            int index = y - level.getMinY();
            if (index < 0) return;
            if (!placed.get(index)) {
                if (!level.isEmptyBlock(pos.set(x, y, z))) return;
                placed.set(index);
            }
        }
        level.setBlock(pos.set(x, y, z), state, Block.UPDATE_CLIENTS);
    }

    private void put(int y, Block block) {
        put(y, block.defaultBlockState());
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
        if (z >= 238 && z <= 342 && ax <= 19) {
            riverOfSouls();
            return;
        }
        if (x >= 203 && x <= TideCourse.EAST + 4 && az <= 8) {
            if (x <= 238 && Math.hypot(x - DISTANCE, az) <= 46) region(x - DISTANCE, az);
            channel();
            return;
        }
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
        if (radius <= 48 || (minor <= 12 && major <= 48 && major >= 38)) {
            plaza(radius, ax, minor, major);
        } else if (major >= DISTANCE - 46 && Math.hypot(major - DISTANCE, minor) <= 46) {
            region(major - DISTANCE, minor);
        } else if (major >= 67 && major <= DISTANCE && (minor <= 3 || (major <= 76 && minor <= 8))) {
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
        if (major >= 33 && major <= 48 && minor <= 12) {
            var gate = TrialGate.forColumn(x, z);
            tower(gate, gate.lateral(x, z), major);
        }
    }

    // Work on loaded chunks only. Never remove an edited pier or a column supporting a player build.
    static void upgradeGate(net.minecraft.server.level.ServerLevel level, TrialGate gate, int cx, int cz) {
        var terrain = new TartarosTerrain(level);
        for (int u = 0; u < 16; u++) {
            for (int v = 0; v < 16; v++) {
                terrain.x = cx * 16 + u;
                terrain.z = cz * 16 + v;
                int distance = Math.max(Math.abs(terrain.x), Math.abs(terrain.z));
                int lateral = gate.lateral(terrain.x, terrain.z);
                int side = Math.abs(lateral);
                if (side > 12 || distance < 34 || distance > 76) continue;
                if (distance <= 48) {
                    if (Math.hypot(distance, side) > 48) {
                        terrain.stack(91, 94, Blocks.BASALT);
                        terrain.put(95, DARK);
                    }
                    terrain.tower(gate, lateral, distance);
                } else if (gate != TrialGate.ZEUS) {
                    if (distance < 67 && side <= 3) {
                        removeOriginalPier(level, gate.at(lateral, FLOOR, distance), side, distance);
                    } else if (distance >= 67 && side > 3 && side <= 8) {
                        terrain.stack(92, 94, Blocks.POLISHED_BASALT);
                        terrain.put(95, DARK);
                    }
                }
            }
        }
    }

    private static void removeOriginalPier(net.minecraft.server.level.ServerLevel level, BlockPos floor,
                                           int side, int distance) {
        int depth = 2 + Math.max(0, 7 - Math.abs(distance % 24 - 12));
        Block surface = side == 2 ? BRONZE : side == 3 && distance % 4 == 0 && distance % 12 != 0 ? LIGHT : DARK;
        if (!level.getBlockState(floor).is(surface) || !level.isEmptyBlock(floor.below(depth + 1))) return;
        for (int i = 1; i <= depth; i++) {
            if (!level.getBlockState(floor.below(i)).is(Blocks.POLISHED_BASALT)) return;
        }
        int height = side == 3 && distance % 12 == 0 ? 3 : 0;
        if (height == 3 && (!level.getBlockState(floor.above()).is(BRONZE)
                || !level.getBlockState(floor.above(2)).is(BRONZE)
                || !level.getBlockState(floor.above(3)).is(Blocks.SOUL_LANTERN))) return;
        if (!level.isEmptyBlock(floor.above(height + 1))) return;
        for (int i = height; i >= -depth; i--) {
            level.setBlock(floor.above(i), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    private static final String[][] CRESTS = {
            {".....###.", "....###..", "...###...", "..###....", ".#######.", "....###..", "...##....", "..##.....", ".#......."},
            {"....#....", ".#..#..#.", "###.#.###", ".#..#..#.", ".#..#..#.", "..#####..", "....#....", "....#....", "...###..."},
            {"..#####..", ".#######.", "#########", "#..###..#", "#..###..#", ".###.###.", "..#####..", "..#.#.#..", "..#.#.#.."},
            {"##.....##", ".##...##.", "..##.##..", "...###...", "....#....", "#..#.#..#", ".##...##.", ".##...##.", "#..#.#..#"}
    };

    private void tower(TrialGate gate, int lateral, int distance) {
        int ax = Math.abs(lateral);
        int dz = Math.abs(distance - 41);
        Block stone = switch (gate) {
            case ZEUS -> WHITE;
            case POSEIDON -> Blocks.DARK_PRISMARINE;
            case HADES -> Blocks.POLISHED_BLACKSTONE_BRICKS;
            case ARES -> Blocks.RED_NETHER_BRICKS;
        };
        Block trim = switch (gate) {
            case ZEUS -> BRONZE;
            case POSEIDON -> Blocks.PRISMARINE_BRICKS;
            case HADES -> Blocks.CRYING_OBSIDIAN;
            case ARES -> BRONZE;
        };
        Block glow = switch (gate) {
            case ZEUS -> LIGHT;
            case POSEIDON -> Blocks.SEA_LANTERN;
            case HADES -> Blocks.PEARLESCENT_FROGLIGHT;
            case ARES -> Blocks.SHROOMLIGHT;
        };
        if (distance == 48 && ax >= 3 && ax <= 12 || ax == 12 && distance >= 39) {
            put(96, trim);
            if (ax % 4 == 0 && distance == 48) put(97, glow);
        }
        if (ax <= 7 && dz <= 4) {
            int arch = ax >= 5 ? 96 : 105 - ax * ax / 5;
            put(arch, trim);
            stack(arch + 1, 105, stone);
            put(106, trim);
            stack(107, 119, stone);
            put(120, trim);
            put(121, stone);
            stack(122, 128 - Math.max(ax, dz), Blocks.POLISHED_BLACKSTONE);
            put(129 - Math.max(ax, dz), trim);
            if (ax == 0 && dz == 0) {
                stack(130, 134, Blocks.IRON_CHAIN);
                put(135, glow);
            }
        }
        if ((ax == 8 || ax == 9) && dz <= 5 && dz >= 4) {
            for (int h = 96; h <= 123; h++) {
                boolean band = h == 96 || h == 103 || h == 105 || h == 119 || h == 122;
                put(h, band ? trim : stone);
            }
            put(124, glow);
        }
        if (distance == 36 && ax <= 7) {
            for (int dy = -7; dy <= 7; dy++) {
                double r = Math.hypot(ax, dy);
                if (r <= 7.3) put(113 + dy, r > 6.4 ? trim : Blocks.POLISHED_BLACKSTONE);
            }
            for (int tick = 0; tick < 13; tick++) {
                double angle = (tick == 12 ? 0.5 : tick) * Math.PI / 6;
                if (Math.round(6 * Math.sin(angle)) == lateral) {
                    put(113 + (int) Math.round(6 * Math.cos(angle)), tick == 12 ? Blocks.SEA_LANTERN : glow);
                }
            }
        }
        // Raised emblems sit above the moving hand, silhouetted against a dark tympanum.
        if (distance == 35 && ax <= 5) {
            for (int row = 0; row <= 10; row++) {
                boolean rim = row == 0 || row == 10 || ax == 5;
                boolean lit = !rim && CRESTS[gate.ordinal()][row - 1].charAt(lateral + 4) == '#';
                put(131 - row, rim ? trim : lit ? glow : Blocks.BLACKSTONE);
            }
        }
        if (distance == 36 && ax <= 5) stack(121, 131, stone);
        if (distance == 35 && ax >= 5 && ax <= 9) {
            int arch = ax == 5 ? 100 : 96;
            for (int y = arch; y <= 105; y++) put(y, y == arch || y == 105 ? trim : stone);
            if (ax >= 8) {
                stack(106, 122, ax == 8 ? trim : stone);
                put(123, glow);
            }
        }
        if (distance == 34 && ax >= 6 && ax <= 10) {
            put(96, trim);
            put(97, stone);
            if (ax == 8) {
                stack(98, 120, gate == TrialGate.ZEUS ? Blocks.QUARTZ_PILLAR : stone);
                put(121, trim);
                put(122, glow);
            }
            if (gate == TrialGate.ARES && ax >= 6 && ax <= 7) {
                stack(98 + ax % 2, 104, Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.RED));
                put(105, trim);
            }
            if (gate == TrialGate.HADES && ax == 7) {
                stack(100, 105, Blocks.IRON_CHAIN);
                put(99, Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
            }
            if (gate == TrialGate.POSEIDON) {
                int top = 100 + (ax - 6) * 2;
                stack(98, top, trim);
                put(top + 1, glow);
            }
            if (ax == 10) {
                int height = switch (gate) {
                    case ZEUS -> 126;
                    case POSEIDON -> 120;
                    case HADES -> 124;
                    case ARES -> 116;
                };
                stack(98, height - 2, stone);
                put(height - 1, trim);
                put(height, glow);
                if (gate == TrialGate.HADES || gate == TrialGate.ARES) {
                    put(height + 1, gate == TrialGate.HADES ? Blocks.SOUL_SOIL : Blocks.NETHERRACK);
                    put(height + 2, gate == TrialGate.HADES ? Blocks.SOUL_FIRE : Blocks.FIRE);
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

    static void ensureTrials(net.minecraft.server.level.ServerLevel level, BlockPos pos) {
        if (pos.getX() >= 178 && pos.getX() <= 312 && Math.abs(pos.getZ()) <= 26) {
            extendChannel(level);
        }
        if (pos.getZ() >= 175 && pos.getZ() <= 370 && Math.abs(pos.getX()) < 50) {
            extendRoad(level, pos);
        }
        int cx = pos.getX() > 140 ? 192 : pos.getX() < -140 ? -192 : 0;
        int cz = cx == 0 ? 192 : 0;
        if (!pos.closerThan(new BlockPos(cx, 96, cz), 44)) return;
        var data = dev.xylonity.olympus.common.ascent.Pantheon.get(level.getServer());
        String key = cx == -192 ? "westernOutpost" : "regionVI_" + cx;
        if (data.afterHours().getBooleanOr(key, false)) return;
        var terrain = new TartarosTerrain(level);
        // Place the complete rim before filling the basin in an older world.
        for (int pass = 0; pass <= (cx == 192 ? 1 : 0); pass++) {
            if (pass == 1) {
                // A missing floor or a non-solid player block in the rim must never flood a legacy build.
                for (BlockPos block : BlockPos.betweenClosed(184, 95, -4, 202, 104, 4)) {
                    if ((block.getY() == 95 || block.getX() == 184 || block.getX() == 202 || Math.abs(block.getZ()) == 4)
                            && !level.getBlockState(block).isCollisionShapeFullBlock(level, block)) {
                        data.afterHours().putBoolean(key, true);
                        data.setDirty();
                        return;
                    }
                }
            }
            terrain.fillWater = pass == 1;
            for (terrain.x = cx - 18; terrain.x <= cx + 18; terrain.x++) {
                for (terrain.z = cz - 14; terrain.z <= cz + 14; terrain.z++) terrain.trialColumn();
            }
        }
        data.afterHours().putBoolean(key, true);
        data.setDirty();
    }

    // Migrate nearby strips as the player travels. Never carve into occupied blocks.
    private static void extendRoad(net.minecraft.server.level.ServerLevel level, BlockPos pos) {
        var data = dev.xylonity.olympus.common.ascent.Pantheon.get(level.getServer());
        for (int strip = 12; strip <= 21; strip++) {
            if (Math.abs(strip * 16 + 8 - pos.getZ()) > 44) continue;
            if (strip == 20 && !data.afterHours().getBooleanOr("tributeLantern", false)) {
                var terrain = new TartarosTerrain(level);
                terrain.x = SoulRoad.LANTERN.getX();
                terrain.z = SoulRoad.LANTERN.getZ();
                terrain.tributeLantern();
                data.afterHours().putBoolean("tributeLantern", true);
                data.setDirty();
            }
            String key = "soulRoad_" + strip;
            if (data.afterHours().getBooleanOr(key, false)) continue;
            var terrain = new TartarosTerrain(level);
            for (terrain.z = Math.max(207, strip * 16); terrain.z <= Math.min(342, strip * 16 + 15); terrain.z++) {
                int radius = terrain.z < 239 ? 7 : 19;
                for (terrain.x = -radius; terrain.x <= radius; terrain.x++) terrain.riverOfSouls();
            }
            data.afterHours().putBoolean(key, true);
            data.setDirty();
        }
    }

    private void tributeLantern() {
        put(SoulRoad.LANTERN.getY() - 1, Blocks.CHISELED_POLISHED_BLACKSTONE);
        put(SoulRoad.LANTERN.getY(), Blocks.SOUL_LANTERN);
    }

    private void riverOfSouls() {
        int y = SoulRoad.height(z) - 1;
        int d = Math.abs(x - SoulRoad.center(z));
        int distance = 100;
        for (int i = 0; i < SoulRoad.BATTLES; i++) distance = Math.min(distance, Math.abs(z - SoulRoad.arena(i)));
        boolean court = z >= 321;
        int width = court ? 10 : z <= 238 ? 4 : Math.max(3, 8 - Math.max(0, distance - 4));
        int variation = noise(x, z, 5);
        if (d <= width) {
            boolean edge = d == width;
            boolean vein = d == 2 && z % 4 == 0 || court && (int) Math.hypot(x, z - 330) == 6;
            int depth = court || distance <= 6 ? 6 + width - d + variation : 2;
            if (z >= 238) stack(y - depth, y - 1, Blocks.BASALT);
            put(y, z == 332 && d == 0 ? Blocks.LODESTONE : vein ? Blocks.VERDANT_FROGLIGHT : edge ? Blocks.CHISELED_POLISHED_BLACKSTONE
                    : d == 2 ? Blocks.CRYING_OBSIDIAN : variation == 1 ? ASH : DARK);
            if (edge && !court && z % 4 == 0) {
                stack(y + 1, y + 2, Blocks.POLISHED_BASALT);
                put(y + 3, Blocks.SOUL_LANTERN);
            }
            if (edge && !court && distance == 2) {
                stack(y + 1, y + 5, Blocks.POLISHED_BLACKSTONE_BRICKS);
                put(y + 6, Blocks.CRYING_OBSIDIAN);
                stack(y + 7, y + 25, Blocks.IRON_CHAIN);
            }
        } else if (z >= 239 && d <= 17) {
            // A broken bed of glowing rock far beneath the chains.
            if (variation != 0) {
                stack(38, 42 + variation, Blocks.BLACKSTONE);
                put(43 + variation, variation == 1 ? Blocks.SHROOMLIGHT : Blocks.MAGMA_BLOCK);
            }
            if (d >= 11 && noise(x, z, 10) < 3) {
                int top = y - 7 + noise(x, z, 20);
                stack(40, top, Blocks.BASALT);
                put(top + 1, Blocks.AMETHYST_BLOCK);
            }
        }
        if (z >= 240 && z < 320 && z % 8 == 0 && d == width + 1) {
            stack(y - 4, y + 15, Blocks.IRON_CHAIN);
            put(y + 16, Blocks.CRYING_OBSIDIAN);
        }
        if (!court) return;
        if (x == SoulRoad.LANTERN.getX() && z == SoulRoad.LANTERN.getZ()) tributeLantern();
        if (d == 8 && z % 5 == 0) {
            stack(y + 1, y + 7, Blocks.POLISHED_BASALT);
            put(y + 8, Blocks.SOUL_SOIL);
            put(y + 9, Blocks.SOUL_FIRE);
        }
        int dz = Math.abs(z - 332);
        if (d >= 4 && d <= 6 && dz <= 1) {
            int top = y + 14 - 2 * Math.abs(d - 5);
            stack(y + 1, top, d == 5 ? Blocks.CRYING_OBSIDIAN : Blocks.POLISHED_BLACKSTONE_BRICKS);
            put(top + 1, Blocks.VERDANT_FROGLIGHT);
            stack(top + 2, top + 20, Blocks.IRON_CHAIN);
        } else if (d <= 3 && dz <= 1) {
            int arch = y + 11 - d;
            stack(arch, arch + 2, DARK);
            put(arch - 1, d == 0 ? Blocks.VERDANT_FROGLIGHT : Blocks.CRYING_OBSIDIAN);
            if (z == 332 && d % 2 == 1) stack(arch - 3, arch - 2, Blocks.IRON_CHAIN);
        }
        if (z == 336 && d <= 6) stack(y + 1, y + 10 - d, d % 2 == 0 ? Blocks.OBSIDIAN : Blocks.CRYING_OBSIDIAN);
    }

    // The channel is one connected volume. Validate the entire shell before adding sources.
    private static void extendChannel(net.minecraft.server.level.ServerLevel level) {
        var data = dev.xylonity.olympus.common.ascent.Pantheon.get(level.getServer());
        if (data.afterHours().getBooleanOr("tideChannel", false)) return;
        var terrain = new TartarosTerrain(level);
        for (int pass = 0; pass < 2; pass++) {
            terrain.fillWater = pass == 1;
            for (terrain.x = 203; terrain.x <= TideCourse.EAST + 4; terrain.x++) {
                for (terrain.z = -8; terrain.z <= 8; terrain.z++) terrain.channel();
            }
            if (pass == 0 && !sealed(level)) break;
        }
        data.afterHours().putBoolean("tideChannel", true);
        data.setDirty();
    }

    private static boolean sealed(net.minecraft.server.level.ServerLevel level) {
        int width = TideCourse.WIDTH;
        for (var b : BlockPos.betweenClosed(TideCourse.WEST, 99, -width, TideCourse.EAST, 105, width)) {
            if ((b.getY() == 99 || b.getX() == TideCourse.WEST || b.getX() == TideCourse.EAST
                    || Math.abs(b.getZ()) == width)
                    && !level.getBlockState(b).isCollisionShapeFullBlock(level, b)) return false;
        }
        return true;
    }

    private void channel() {
        int side = Math.abs(z);
        int east = TideCourse.EAST;
        int gun = TideCourse.battery(x);
        boolean rib = x == gun;
        if (x == 203 || x > east) {
            if (side <= (x == 203 ? 4 : east + 5 - x)) {
                stack(102, 104, Blocks.DARK_PRISMARINE);
                if (x > east) put(105, side == east + 5 - x ? BRONZE : Blocks.DARK_OAK_PLANKS);
            }
            return;
        }
        if (side > TideCourse.WIDTH) {
            if (side == 7) put(105, rib ? Blocks.SEA_LANTERN : Blocks.DARK_OAK_PLANKS);
            if (side == 8 && (rib || x % 3 == 0)) {
                stack(103, rib ? 110 : 106, Blocks.STRIPPED_DARK_OAK_LOG);
                if (rib) {
                    put(111, BRONZE);
                    put(112, Blocks.SEA_LANTERN);
                    if (x > 220) stack(113, 141, Blocks.IRON_CHAIN);
                }
            }
            return;
        }
        stack(97 - (rib ? 4 : 0), 98, rib ? Blocks.DARK_PRISMARINE : Blocks.PRISMARINE_BRICKS);
        put(99, side == 0 && x % 3 == 0 ? Blocks.SEA_LANTERN : side == 5 ? BRONZE : Blocks.DARK_PRISMARINE);
        if (x == east || x == TideCourse.WEST || side == TideCourse.WIDTH) {
            stack(100, 104, rib || x == east || x == TideCourse.WEST ? Blocks.PRISMARINE_BRICKS : Blocks.GLASS);
            if (rib) {
                put(102, Blocks.SEA_LANTERN);
                put(103, BRONZE);
                put(104, Blocks.SEA_LANTERN);
            }
            put(105, rib ? Blocks.SEA_LANTERN : BRONZE);
            if (x == east) {
                if (side == 0) put(106, Blocks.BELL);
                if (side == 3) stack(106, 112, Blocks.DARK_OAK_LOG);
                if (side <= 3) put(110, side == 0 ? Blocks.SEA_LANTERN : BRONZE);
                if (side <= 2) put(111 + 2 - side, Blocks.DARK_PRISMARINE);
                if (side == 0) stack(114, 139, Blocks.IRON_CHAIN);
            }
            return;
        }
        BlockPos hatch = null;
        for (var opening : TideCourse.HATCHES) {
            if (x == opening.getX()) hatch = opening;
        }
        for (int y = 100; y <= 105; y++) {
            if (hatch != null) {
                int dz = Math.abs(z - hatch.getZ());
                int dy = Math.abs(y - hatch.getY());
                if (dz > 1 || dy > 1) {
                    put(y, Math.max(dz, dy) == 2 ? (dz == dy ? BRONZE : Blocks.SEA_LANTERN)
                            : side % 3 == 0 ? Blocks.STRIPPED_DARK_OAK_LOG : Blocks.DARK_PRISMARINE);
                    continue;
                }
            }
            if (fillWater) put(y, Blocks.WATER);
        }
        if (hatch != null) {
            put(106, Math.abs(z - hatch.getZ()) <= 1 ? BRONZE : Blocks.DARK_OAK_PLANKS);
            if (side == 5) stack(107, 108, Blocks.STRIPPED_DARK_OAK_LOG);
        }
    }

    private boolean fillWater = true;

    private boolean trialColumn() {
        int side = Math.abs(z);
        if (x >= 175 && x <= 205 && side <= 5) {
            if (x < 184) {
                if (side <= 2) stack(96, x - 79, side == 2 ? BRONZE : SALT);
            } else if (x <= 202 && side <= 4) {
                if (x == 184 || x == 202 || side == 4) {
                    stack(96, 103, x % 4 == 0 || side == 4 && x % 3 == 0 ? Blocks.PRISMARINE_BRICKS : Blocks.GLASS);
                    put(104, x % 4 == 0 ? Blocks.SEA_LANTERN : BRONZE);
                    if (x == 202 && z == 0) put(105, Blocks.SEA_LANTERN);
                } else {
                    for (int y = 96; y <= 104; y++) {
                        Block block = Blocks.WATER;
                        if (y == 96 && Math.max(Math.abs(x - 186), side) == 1) block = BRONZE;
                        if (x == 186 && side == 0 && y == 96) block = Blocks.GILDED_BLACKSTONE;
                        if (x == 186 && z == -1) block = BRONZE;
                        if (x == 190 || x == 197) {
                            int dy = y - (x == 190 ? 99 : 102);
                            if (side >= 2 || dy < -1 || dy > 1) {
                                block = side == 2 && Math.abs(dy) <= 1 ? Blocks.SEA_LANTERN
                                        : side == 3 ? Blocks.STRIPPED_DARK_OAK_LOG : Blocks.DARK_PRISMARINE;
                            }
                        }
                        if (block != Blocks.WATER || fillWater) put(y, block);
                    }
                }
            }
            if (x == 186 && z == -1) stack(105, 108, Blocks.IRON_CHAIN);
            if ((x == 190 || x == 197) && side == 4) {
                stack(105, 107, Blocks.STRIPPED_DARK_OAK_LOG);
                put(108, BRONZE);
            }
            if ((x == 190 || x == 197) && side < 4) {
                put(108, side == 0 ? Blocks.SEA_LANTERN : Blocks.DARK_OAK_PLANKS);
            }
            if (x == 202 && side <= 1) {
                if (side == 1) stack(105, 107, Blocks.DARK_PRISMARINE);
                put(108, BRONZE);
            }
            if (side == 5 && x >= 187 && x <= 202) {
                int keel = 98 + (x - 187) / 3;
                stack(keel, keel + (x % 3 == 0 ? 3 : 1), x % 3 == 0 ? Blocks.DARK_OAK_LOG : Blocks.DARK_OAK_PLANKS);
            }
            return true;
        }
        int ax = Math.abs(x);
        if (ax <= 9 && z >= 181 && z <= 206) {
            int dx = Math.min(ax, Math.abs(ax - 6));
            if (z >= 193 && z <= 197 && dx <= 2) {
                if (dx == 2 || z == 197) stack(96, 100, dx == 2 ? Blocks.POLISHED_BASALT : DARK);
                else if (z == 193) stack(96, 99, Blocks.IRON_BARS);
                put(100, dx == 0 ? Blocks.CRYING_OBSIDIAN : DARK);
                if (z == 193 && dx == 0) put(101, Blocks.SOUL_LANTERN);
                if (dx == 2 && (z == 193 || z == 197)) {
                    stack(101, 103 + (ax == 2 ? 2 : 0), Blocks.POLISHED_BASALT);
                    put(104 + (ax == 2 ? 2 : 0), Blocks.CHISELED_POLISHED_BLACKSTONE);
                    if (z == 193) stack(105 + (ax == 2 ? 2 : 0), 122 + ax, Blocks.IRON_CHAIN);
                }
                if (z == 193 && dx <= 1) {
                    put(103, dx == 0 ? Blocks.VERDANT_FROGLIGHT : Blocks.CHISELED_POLISHED_BLACKSTONE);
                    if (dx == 0) put(104, Blocks.AMETHYST_BLOCK);
                }
                if (z == 195 && dx == 0) put(96, Blocks.SOUL_LANTERN);
            }
            if (z == 192 && dx == 0) put(96, Blocks.CRYING_OBSIDIAN);
            if (x == 0 && (z == 187 || z == 205)) put(96, z == 187 ? Blocks.SOUL_LANTERN : Blocks.CHISELED_POLISHED_BLACKSTONE);
            if (ax == 9 && x < 0 && z % 4 == 0) {
                stack(96, 98, DARK);
                put(99, Blocks.SOUL_LANTERN);
            }
            return true;
        }
        if (Math.abs(x + 185) <= 4 && Math.abs(z - 10) <= 4) {
            outpost(Math.abs(x + 185), Math.abs(z - 10));
            return true;
        }
        if (x >= -209 && x <= -175 && side <= 8) {
            if (x == -177 && side == 0) put(96, Blocks.LODESTONE);
            if (x == -184 && side == 0) {
                put(96, Blocks.GILDED_BLACKSTONE);
                stack(97, 102, BRONZE);
            }
            if (x == -184 && z >= 1 && z <= 3) stack(99 + z % 2, 102, Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.RED));
            if ((x == -192 || x == -205) && side >= 2 && side % 2 == 0) {
                stack(96, 97, Blocks.CHISELED_POLISHED_BLACKSTONE);
                put(98, Blocks.CHISELED_TUFF);
                put(99, x == -192 ? BRONZE : ASH);
                put(100, x == -192 ? Blocks.NETHER_BRICKS : Blocks.RED_NETHER_BRICKS);
            }
            if ((x == -193 || x == -204) && side >= 2) stack(96, 97, side % 2 == 0 ? BRONZE : ASH);
            if ((x == -191 || x == -206) && side >= 2 && side % 2 == 0) {
                stack(96, 100, Blocks.IRON_CHAIN);
                put(101, Blocks.END_ROD);
            }
            if (x == -192 && side == 1) put(96, LIGHT);
            return true;
        }
        return false;
    }

    // Four open gates, lit copper jambs and a stepped red roof with a bronze ridge.
    private void outpost(int dx, int dz) {
        int edge = Math.max(dx, dz);
        int along = Math.min(dx, dz);
        if (edge == 3) {
            if (along == 3) {
                stack(96, 99, Blocks.STRIPPED_DARK_OAK_LOG);
                put(100, BRONZE);
            } else if (along == 1) {
                put(96, BRONZE);
                put(97, BRONZE);
                put(98, LIGHT);
            } else if (along == 2) {
                put(96, ASH);
                put(97, Blocks.IRON_BARS);
                put(98, ASH);
            }
            put(99, along == 0 ? Blocks.GILDED_BLACKSTONE : Blocks.POLISHED_BLACKSTONE_BRICKS);
        }
        if (edge == 2 && along == 2) put(99, LIGHT);
        if (edge == 4 && along == 3) put(99, BRONZE);
        int roof = 100 + (4 - dx) / 2;
        put(roof, dx == 0 || dz == 4 ? BRONZE : dx == 4 ? Blocks.NETHER_BRICKS : Blocks.RED_NETHER_BRICKS);
        if (dx == 0 && dz == 4) {
            put(roof + 1, Blocks.GILDED_BLACKSTONE);
            put(roof + 2, Blocks.LANTERN);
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
        if (south && z >= 207 && z < 238 && minor <= 7) {
            riverOfSouls();
            return;
        }
        if (trialColumn()) return;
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
