package dev.xylonity.olympus.client;

import dev.xylonity.olympus.common.block.LockedChestBlock;
import dev.xylonity.olympus.network.payload.ChestLocksPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;

import java.util.HashMap;
import java.util.Map;

final class ChestLocks {
    private static final Map<BlockPos, String> unlocked = new HashMap<>();
    private static ClientLevel world;

    private ChestLocks() {}

    static void clear() {
        unlocked.clear();
        world = null;
    }

    static void update(ChestLocksPayload payload) {
        tick();
        if (world == null) return;
        if (payload.positions().isEmpty()) {
            unlocked.entrySet().removeIf(entry -> {
                if (!entry.getValue().equals(payload.site())) return false;
                display(entry.getKey(), false);
                return true;
            });
        } else {
            for (var pos : payload.positions()) {
                if (display(pos, true)) unlocked.put(pos, payload.site());
            }
        }
    }

    static void tick() {
        var current = Minecraft.getInstance().level;
        if (world != current) {
            unlocked.clear();
            world = current;
        }
        // Vanilla sends the shared block state again after interactions. Keep the local view
        // until the chest or chunk disappears, without touching the actual server block.
        if (world != null && !unlocked.isEmpty()) unlocked.keySet().removeIf(pos -> !display(pos, true));
    }

    private static boolean display(BlockPos pos, boolean open) {
        if (!world.hasChunkAt(pos)) return false;
        var state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof LockedChestBlock)) return false;
        if (state.getValue(LockedChestBlock.UNLOCKED) != open) {
            world.setBlock(pos, state.setValue(LockedChestBlock.UNLOCKED, open), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        return true;
    }
}
