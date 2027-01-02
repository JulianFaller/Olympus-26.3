package dev.xylonity.olympus.common.event;

import dev.xylonity.olympus.Olympus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = Olympus.MOD_ID)
public final class DivineExcavation {
    public static final ResourceKey<Enchantment> KEY = ResourceKey.create(Registries.ENCHANTMENT, Olympus.of("divine_excavation"));
    private record Strike(BlockPos pos, Direction.Axis axis) {}
    private static final Map<ServerPlayer, Strike> STRIKES = new WeakHashMap<>();

    private DivineExcavation() {}

    public static boolean enchanted(ItemStack tool) {
        return tool.is(ItemTags.PICKAXES) && tool.getEnchantments().keySet().stream().anyMatch(holder -> holder.is(KEY));
    }

    public static List<BlockPos> previewTargets(Level level, Player player, BlockPos center, Direction face) {
        if (player.isShiftKeyDown() || player.isCreative() || player.isSpectator()) return List.of();
        if (!enchanted(player.getMainHandItem())) return List.of();
        if (!level.hasChunkAt(center) || !level.getWorldBorder().isWithinBounds(center)) return List.of();
        var centerState = level.getBlockState(center);
        if (!centerState.is(BlockTags.MINEABLE_WITH_PICKAXE) || centerState.getDestroySpeed(level, center) < 0
                || !centerState.canHarvestBlock(level, center, player)) return List.of();
        var axis = face.getAxis();
        var span = new BlockPos(axis == Direction.Axis.X ? 0 : 1, axis == Direction.Axis.Y ? 0 : 1, axis == Direction.Axis.Z ? 0 : 1);
        List<BlockPos> targets = new ArrayList<>(8);
        for (var cursor : BlockPos.betweenClosed(center.subtract(span), center.offset(span))) {
            var pos = cursor.immutable();
            if (pos.equals(center) || !canExcavateNeighbor(level, player, pos)) continue;
            targets.add(pos);
        }
        return targets;
    }

    private static boolean canExcavateNeighbor(Level level, Player player, BlockPos pos) {
        if (!level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)
                || !player.isWithinBlockInteractionRange(pos, 1)) return false;
        if (level instanceof ServerLevel serverLevel && !player.mayInteract(serverLevel, pos)) return false;
        var state = level.getBlockState(pos);
        return state.is(BlockTags.MINEABLE_WITH_PICKAXE) && !state.hasBlockEntity()
                && state.getDestroySpeed(level, pos) >= 0 && state.canHarvestBlock(level, pos, player);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void start(PlayerInteractEvent.LeftClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var action = event.getAction();
        if (action == PlayerInteractEvent.LeftClickBlock.Action.STOP) return;
        STRIKES.remove(player);
        if (action == PlayerInteractEvent.LeftClickBlock.Action.START && event.getFace() != null
                && !player.isShiftKeyDown() && !player.isCreative() && enchanted(player.getMainHandItem())) {
            STRIKES.put(player, new Strike(event.getPos().immutable(), event.getFace().getAxis()));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void mined(BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof ServerPlayer player)) return;
        var strike = STRIKES.get(player);
        if (strike == null || !strike.pos().equals(event.getPos())) return;
        // Only the original, successful harvest may start a pass. Secondary breaks fire this event too.
        STRIKES.remove(player);
        var tool = player.getMainHandItem();
        if (player.isShiftKeyDown() || player.isCreative() || player.isSpectator() || !enchanted(tool)
                || !enchanted(event.getTool()) || !event.getState().is(BlockTags.MINEABLE_WITH_PICKAXE)) return;
        var level = event.getLevel();
        var axis = strike.axis();
        var center = strike.pos();
        var span = new BlockPos(axis == Direction.Axis.X ? 0 : 1, axis == Direction.Axis.Y ? 0 : 1, axis == Direction.Axis.Z ? 0 : 1);
        for (var cursor : BlockPos.betweenClosed(center.subtract(span), center.offset(span))) {
            if (tool.isEmpty() || player.getMainHandItem() != tool) break;
            var pos = cursor.immutable();
            if (pos.equals(center) || !canExcavateNeighbor(level, player, pos)) continue;
            player.gameMode.destroyBlock(pos);
        }
    }
}
