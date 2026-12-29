package dev.xylonity.olympus.common.block;

import dev.xylonity.olympus.common.block.entity.PoppyOfDemeterBlockEntity;
import dev.xylonity.olympus.config.OlympusConfig;
import dev.xylonity.olympus.registry.OlympusBlockEntities;
import dev.xylonity.olympus.registry.OlympusParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.component.SuspiciousStewEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.GrassBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

public final class PoppyOfDemeterBlock extends FlowerBlock implements EntityBlock {

    private static final int CYCLE_STEP_TICKS = 4;

    public PoppyOfDemeterBlock(final BlockBehaviour.Properties properties) {
        super(SuspiciousStewEffects.EMPTY, properties);
    }

    @Override
    public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
        return new PoppyOfDemeterBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, OlympusBlockEntities.POPPY_OF_DEMETER.get(),
                (tickerLevel, pos, tickerState, poppy) -> serverTick((ServerLevel) tickerLevel, pos, poppy));
    }

    @SuppressWarnings("unchecked")
    private static <E extends BlockEntity, A extends BlockEntity> @Nullable BlockEntityTicker<A> createTickerHelper(
            final BlockEntityType<A> givenType,
            final BlockEntityType<E> expectedType,
            final BlockEntityTicker<? super E> ticker) {
        return expectedType == givenType ? (BlockEntityTicker<A>) ticker : null;
    }

    private static void serverTick(final ServerLevel level, final BlockPos pos, final PoppyOfDemeterBlockEntity poppy) {
        if (!poppy.shouldRunCycleTick()) {
            return;
        }

        updateBlockCycle(level, pos, level.getRandom(), poppy);
    }

    private static void updateBlockCycle(final ServerLevel level, final BlockPos origin, final RandomSource random, final PoppyOfDemeterBlockEntity poppy) {
        BlockPos target = poppy.getTargetPos();
        boolean newlyAttached = false;
        // Finds a valid block
        if (!isValidBlock(level, origin, target)) {
            if (!poppy.consumeIdleScanCooldown(CYCLE_STEP_TICKS)) {
                return;
            }

            target = findRandomBlock(level, origin, random, target);
            poppy.attachTo(target);
            if (target == null) {
                poppy.setIdleScanCooldown(idleScanDelay());
                return;
            }

            newlyAttached = true;
        }

        // Performs bone meal acceleration once the cycle is reached and looks for a new block
        final int growthIntervalTicks = Math.max(CYCLE_STEP_TICKS, OlympusConfig.secondsToTicks(OlympusConfig.INSTANCE.demeterPoppyGrowthIntervalSeconds.get()));
        if (!newlyAttached && poppy.advanceCycle(CYCLE_STEP_TICKS) >= growthIntervalTicks) {
            poppy.resetCycle();
            final BlockState targetState = level.getBlockState(target);
            if (targetState.getBlock() instanceof BonemealableBlock bonemealable) {
                if (bonemealable.isBonemealSuccess(level, random, target, targetState, BonemealSource.INTERACTION)) {
                    bonemealable.performBonemeal(level, random, target, targetState, BonemealSource.INTERACTION);
                }

                if (poppy.recordAcceleration() >= OlympusConfig.INSTANCE.demeterPoppyGrowthsPerTarget.get() || !isValidBlock(level, origin, target)) {
                    target = findRandomBlock(level, origin, random, target);
                    poppy.attachTo(target);
                    if (target == null) {
                        poppy.setIdleScanCooldown(idleScanDelay());
                    }
                }
            }
            else {
                target = null;
                poppy.attachTo(null);
                poppy.setIdleScanCooldown(idleScanDelay());
            }

        }

        // Particles
        if (target != null) {
            final BlockState targetState = level.getBlockState(target);
            if (targetState.getBlock() instanceof BonemealableBlock bonemealable) {
                spawnGrowthParticle(level, target, targetState, bonemealable, random);
            }
        }

    }

    private static int idleScanDelay() {
        return Math.max(40, OlympusConfig.INSTANCE.demeterPoppyRadius.get() * 2);
    }

    private static @Nullable BlockPos findRandomBlock(final ServerLevel level, final BlockPos origin, final RandomSource random, final @Nullable BlockPos excludedTarget) {
        final int radius = OlympusConfig.INSTANCE.demeterPoppyRadius.get();
        final int radiusSqr = radius * radius;
        final int minY = Math.max(level.getMinY(), origin.getY() - radius);
        final int maxY = Math.min(level.getMaxY(), origin.getY() + radius);
        final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        BlockPos chosen = null;
        BlockPos fallback = null;
        int matches = 0;

        for (int dx = -radius; dx <= radius; dx++) {
            final int x = origin.getX() + dx;
            final int dxSqr = dx * dx;
            for (int dz = -radius; dz <= radius; dz++) {
                final int horizSqr = dxSqr + dz * dz;
                if (horizSqr > radiusSqr) {
                    continue;
                }

                final int z = origin.getZ() + dz;
                if (!level.hasChunk(x >> 4, z >> 4)) {
                    continue;
                }

                for (int y = minY; y <= maxY; y++) {
                    final int dy = y - origin.getY();
                    if (horizSqr + dy * dy > radiusSqr) {
                        continue;
                    }

                    cursor.set(x, y, z);
                    final BlockState targetState = level.getBlockState(cursor);
                    if (!isBonemealableTarget(level, cursor, targetState)) {
                        continue;
                    }

                    if (excludedTarget != null && cursor.equals(excludedTarget)) {
                        fallback = excludedTarget;
                        continue;
                    }

                    if (random.nextInt(++matches) == 0) {
                        chosen = cursor.immutable();
                    }
                }
            }
        }

        return chosen != null ? chosen : fallback;
    }

    private static boolean isValidBlock(final ServerLevel level, final BlockPos origin, final @Nullable BlockPos target) {
        final int radius = OlympusConfig.INSTANCE.demeterPoppyRadius.get();
        if (target == null || origin.distSqr(target) > radius * radius || !level.hasChunkAt(target)) {
            return false;
        }

        return isBonemealableTarget(level, target, level.getBlockState(target));
    }

    private static boolean isBonemealableTarget(final ServerLevel level, final BlockPos pos, final BlockState state) {
        return !(state.getBlock() instanceof GrassBlock)
                && state.getBlock() instanceof BonemealableBlock bonemealable
                && bonemealable.isValidBonemealTarget(level, pos, state, BonemealSource.INTERACTION);
    }

    private static void spawnGrowthParticle(final ServerLevel level, final BlockPos target, final BlockState state, final BonemealableBlock bonemealable, final RandomSource random) {
        final BlockPos particlePos = bonemealable.getParticlePos(target);
        final double y;
        if (!particlePos.equals(target)) {
            y = particlePos.getY() + 0.15D;
        }
        else {
            final VoxelShape shape = state.getShape(level, target);
            final double blockHeight = shape.isEmpty() ? 0.5D : shape.max(Direction.Axis.Y);
            y = target.getY() + Math.max(0.25D, blockHeight) + 0.1D;
        }

        level.sendParticles(OlympusParticles.POPPY_GROWTH.get(), target.getX() + random.nextDouble(), y, target.getZ() + random.nextDouble(), 1, 0, 0, 0, 0);
    }

}
