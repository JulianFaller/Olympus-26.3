package dev.xylonity.olympus.mixins;

import dev.xylonity.olympus.common.event.PersonalChest;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChestBlock.class)
public abstract class ChestBlockMixin {
    // When a player attaches a second chest, keep both halves independently accessible.
    @Inject(method = "getMenuProvider", at = @At("HEAD"), cancellable = true)
    private void olympus$separateLoot(BlockState state, Level level, BlockPos pos, CallbackInfoReturnable<MenuProvider> result) {
        if (state.getValue(ChestBlock.TYPE) == ChestType.SINGLE) return;
        if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest
                && level.getBlockEntity(pos.relative(ChestBlock.getConnectedDirection(state))) instanceof ChestBlockEntity other
                && (PersonalChest.matches(chest) || PersonalChest.matches(other))) {
            result.setReturnValue(ChestBlock.isChestBlockedAt(level, pos) ? null : chest);
        }
    }

    // Keep hoppers and comparators from wrapping a personal chest in a CompoundContainer.
    @Inject(method = "getContainer", at = @At("HEAD"), cancellable = true)
    private static void olympus$separateContainer(ChestBlock block, BlockState state, Level level, BlockPos pos,
            boolean ignoreBlocked, CallbackInfoReturnable<Container> result) {
        if (state.getValue(ChestBlock.TYPE) == ChestType.SINGLE) return;
        if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest
                && level.getBlockEntity(pos.relative(ChestBlock.getConnectedDirection(state))) instanceof ChestBlockEntity other
                && (PersonalChest.matches(chest) || PersonalChest.matches(other))) {
            result.setReturnValue(!ignoreBlocked && ChestBlock.isChestBlockedAt(level, pos) ? null : chest);
        }
    }
}
