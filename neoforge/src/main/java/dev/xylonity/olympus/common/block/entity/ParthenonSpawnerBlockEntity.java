package dev.xylonity.olympus.common.block.entity;

import dev.xylonity.olympus.common.block.ParthenonSpawnerBlock;
import dev.xylonity.olympus.config.OlympusConfig;
import dev.xylonity.olympus.common.event.BossReturns;
import dev.xylonity.olympus.common.event.DungeonLoot;
import dev.xylonity.olympus.registry.OlympusBlockEntities;
import dev.xylonity.olympus.registry.OlympusEntities;
import dev.xylonity.olympus.registry.OlympusItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Shared two-wave encounter. Old block entities default to the original Parthenon. */
public final class ParthenonSpawnerBlockEntity extends BlockEntity {

    private static final String TAG_DUNGEON = "wave_dungeon";
    private static final String TAG_MODE = "mode";
    private static final String TAG_NEXT_ACTION = "next_action";
    private static final String TAG_REWARD_DROPPED = "reward_dropped";
    private static final String TAG_TARGET_PLAYER = "target_player";
    private static final String TAG_MOB_COUNT = "mob_count";
    private static final String TAG_MOB_PREFIX = "mob_";
    private static final String TAG_MOB_POS_PREFIX = "mob_pos_";

    private static final String PARTHENON = "celestial_parthenon";
    private static final String BARRACKS = "spartan_barracks";
    private static final String TEMPLE = "sunken_temple";
    private String dungeon = PARTHENON;
    private Mode mode = Mode.IDLE;

    private long nextActionGameTime;
    private boolean rewardDropped;
    private @Nullable UUID targetPlayer;

    private final Map<UUID, BlockPos> trackedMobs = new LinkedHashMap<>();

    public ParthenonSpawnerBlockEntity(final BlockPos pos, final BlockState state) {
        super(OlympusBlockEntities.PARTHENON_SPAWNER.get(), pos, state);
    }

    public static void serverTick(final ServerLevel level, final BlockPos pos, final BlockState state, final ParthenonSpawnerBlockEntity spawner) {
        switch (spawner.mode) {
            // If the player is close enough, starts the challenge
            case IDLE -> spawner.tryActivate(level, pos, state);
            // Remove defeated wave members
            case FIRST_WAVE -> {
                if (level.getDifficulty() == Difficulty.PEACEFUL) {
                    spawner.resetToIdle(level, pos, state);
                    return;
                }

                spawner.removeDeadMobs(level);
                if (spawner.trackedMobs.isEmpty()) {
                    spawner.mode = Mode.BETWEEN_WAVES;
                    spawner.nextActionGameTime = level.getGameTime() + 40;
                    spawner.markUpdated();
                }

            }
            // Second wave
            case BETWEEN_WAVES -> {
                if (level.getDifficulty() == Difficulty.PEACEFUL) {
                    spawner.resetToIdle(level, pos, state);
                    return;
                }

                if (level.getGameTime() >= spawner.nextActionGameTime) {
                    if (!spawner.spawnWave(level, pos, true)) {
                        // Do not skip the captain or award loot if the room is obstructed.
                        spawner.nextActionGameTime = level.getGameTime() + 40;
                        return;
                    }

                    spawner.mode = Mode.SECOND_WAVE;
                    spawner.markUpdated();
                }

            }
            // Remove defeated wave members
            case SECOND_WAVE -> {
                if (level.getDifficulty() == Difficulty.PEACEFUL) {
                    spawner.resetToIdle(level, pos, state);
                    return;
                }

                spawner.removeDeadMobs(level);
                if (spawner.trackedMobs.isEmpty()) {
                    spawner.beginReward(level, pos, state);
                }

            }
            // Challenge reward
            case REWARD -> spawner.tickReward(level, pos, state);
            // Cooldown before it can be activated again
            case COOLDOWN -> {
                // Migrate the remaining game ticks of an older save to the shared Overworld clock once.
                if (spawner.nextActionGameTime > 0) {
                    BossReturns.wavesCleared(level, pos, spawner.dungeon, spawner.nextActionGameTime - level.getGameTime());
                    spawner.nextActionGameTime = 0;
                    spawner.markUpdated();
                }
                if (BossReturns.wavesReady(level, pos, spawner.dungeon)) {
                    spawner.mode = Mode.IDLE;
                    spawner.nextActionGameTime = 0;
                    spawner.targetPlayer = null;
                    spawner.markUpdated();
                }

            }

        }

    }

    private void tryActivate(final ServerLevel level, final BlockPos pos, final BlockState state) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            return;
        }

        if (level.getGameTime() < nextActionGameTime) return;
        final Player player = level.getNearestPlayer(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 9,
                entity -> entity instanceof Player player1 && player1.isAlive() && !player1.isCreative() && !player1.isSpectator());
        if (player == null) {
            return;
        }

        targetPlayer = player.getUUID();
        if (!spawnWave(level, pos, false)) {
            nextActionGameTime = level.getGameTime() + 20;
            targetPlayer = null;
            return;
        }
        BossReturns.clearWave(level, pos, dungeon);
        DungeonLoot.startWaves(level, pos, dungeon);
        mode = Mode.FIRST_WAVE;

        setVisualState(level, pos, state, true, false);
        level.playSound(null, pos, SoundEvents.TRIAL_SPAWNER_DETECT_PLAYER, SoundSource.BLOCKS, 1.0F, 1.0F);
        level.playSound(null, pos, SoundEvents.TRIAL_SPAWNER_OPEN_SHUTTER, SoundSource.BLOCKS, 1.0F, 1.0F);

        markUpdated();
    }

    private void resetToIdle(final ServerLevel level, final BlockPos pos, final BlockState state) {
        for (final UUID uuid : trackedMobs.keySet()) {
            final Entity entity = level.getEntity(uuid);
            if (entity instanceof Mob mob && mob.isAlive()) {
                mob.discard();
            }
        }

        trackedMobs.clear();
        mode = Mode.IDLE;
        nextActionGameTime = 0;
        rewardDropped = false;
        targetPlayer = null;
        setVisualState(level, pos, state, false, false);
        markUpdated();
    }

    private boolean spawnWave(ServerLevel level, BlockPos pos, boolean second) {
        int count = second ? 3 : 2;
        if (TEMPLE.equals(dungeon)) count = Math.min(count, OlympusConfig.INSTANCE.sirenTempleMaxCount.get());
        var wave = new ArrayList<Mob>(count);
        double offset = level.getRandom().nextDouble() * Mth.TWO_PI;
        for (int i = 0; i < count; i++) {
            boolean leader = second && i == count - 1;
            EntityType<? extends Mob> type = switch (dungeon) {
                case TEMPLE -> OlympusEntities.SIREN.get();
                case BARRACKS -> leader ? OlympusEntities.HOPLITE_CAPTAIN.get() : OlympusEntities.CURSED_HOPLITE.get();
                default -> leader ? OlympusEntities.ELITE_HARPY.get() : OlympusEntities.HARPY.get();
            };
            var mob = type.create(level, EntitySpawnReason.SPAWNER);
            if (mob == null || !position(level, pos, mob, offset + Mth.TWO_PI * i / count, wave)) return false;
            mob.setPersistenceRequired();
            if (!PARTHENON.equals(dungeon)) mob.setHomeTo(pos, 15);
            DungeonLoot.bindWaveMob(level, pos, dungeon, mob);
            wave.add(mob);
        }

        for (var mob : wave) {
            if (!level.addFreshEntity(mob)) {
                for (var added : wave) if (trackedMobs.containsKey(added.getUUID())) added.discard();
                trackedMobs.clear();
                return false;
            }
            trackedMobs.put(mob.getUUID(), mob.blockPosition());
        }
        for (var mob : wave) {
            var player = findTargetPlayer(level, mob.getX(), mob.getY(), mob.getZ());
            if (player != null && mob.canAttack(player)) mob.setTarget(player);
            level.sendParticles(TEMPLE.equals(dungeon) ? ParticleTypes.BUBBLE : ParticleTypes.POOF,
                    mob.getX(), mob.getY() + mob.getBbHeight() * 0.5D, mob.getZ(), 24, 0.35D, 0.45D, 0.35D, 0.08D);
            level.playSound(null, mob.blockPosition(), SoundEvents.TRIAL_SPAWNER_SPAWN_MOB, SoundSource.BLOCKS, 1, 1);
        }
        return true;
    }

    private boolean position(ServerLevel level, BlockPos pos, Mob mob, double angle, List<Mob> wave) {
        for (int step = 0; step < 16; step++) {
            double theta = angle + step * Mth.TWO_PI / 16;
            double x = pos.getX() + 0.5 + Math.cos(theta) * 2.5;
            double z = pos.getZ() + 0.5 + Math.sin(theta) * 2.5;
            double y = pos.getY() + switch (dungeon) {
                case TEMPLE -> 1.0;
                case BARRACKS -> 0.0;
                default -> 1.5;
            };
            mob.snapTo(x, y, z, level.getRandom().nextFloat() * 360, 0);
            var feet = mob.blockPosition();
            var bounds = mob.getBoundingBox();
            if (!level.hasChunksAt(BlockPos.containing(bounds.minX, bounds.minY, bounds.minZ),
                    BlockPos.containing(bounds.maxX, bounds.maxY, bounds.maxZ))) continue;
            if (TEMPLE.equals(dungeon) && (!level.isWaterAt(feet) || !level.isWaterAt(feet.above()))) continue;
            if (BARRACKS.equals(dungeon) && (level.containsAnyLiquid(bounds)
                    || !level.getBlockState(feet.below()).entityCanStandOn(level, feet.below(), mob))) continue;
            if (level.noCollision(mob, bounds) && wave.stream().noneMatch(other -> other.getBoundingBox().intersects(bounds))
                    && level.getEntities((Entity) null, bounds, e -> e.isAlive() && (e instanceof Mob || e instanceof Player)).isEmpty()) return true;
        }
        return false;
    }

    private @Nullable Player findTargetPlayer(final ServerLevel level, final double x, final double y, final double z) {
        if (targetPlayer != null && level.getEntity(targetPlayer) instanceof Player player && player.isAlive() && !player.isCreative() && !player.isSpectator()) {
            return player;
        }

        return level.getNearestPlayer(x, y, z, 32, entity -> entity instanceof Player player && player.isAlive() && !player.isCreative() && !player.isSpectator());
    }

    private void removeDeadMobs(final ServerLevel level) {
        boolean changed = false;
        final Iterator<Map.Entry<UUID, BlockPos>> iterator = trackedMobs.entrySet().iterator();
        while (iterator.hasNext()) {
            final Map.Entry<UUID, BlockPos> entry = iterator.next();
            final Entity entity = level.getEntity(entry.getKey());
            if (entity instanceof Mob mob) {
                if (!mob.isAlive()) {
                    iterator.remove();
                    changed = true;
                }
                else if (!entry.getValue().equals(mob.blockPosition())) {
                    entry.setValue(mob.blockPosition());
                    setChanged();
                }
            }
            else if (entity != null || level.isPositionTickingWithEntitiesLoaded(ChunkPos.pack(entry.getValue()))) {
                iterator.remove();
                changed = true;
            }
        }

        if (changed) {
            markUpdated();
        }

    }

    private void beginReward(final ServerLevel level, final BlockPos pos, final BlockState state) {
        mode = Mode.REWARD;
        rewardDropped = false;
        nextActionGameTime = level.getGameTime() + 20;
        setVisualState(level, pos, state, false, true);
        level.playSound(null, pos, SoundEvents.TRIAL_SPAWNER_SPAWN_ITEM_BEGIN, SoundSource.BLOCKS, 1.0F, 1.0F);
        markUpdated();
    }

    private void tickReward(final ServerLevel level, final BlockPos pos, final BlockState state) {
        if (level.getGameTime() < nextActionGameTime) {
            return;
        }

        if (!rewardDropped) {
            dropRewards(level, pos);
            rewardDropped = true;
            nextActionGameTime = level.getGameTime() + 80;
            markUpdated();
            return;
        }

        mode = Mode.COOLDOWN;
        rewardDropped = false;
        nextActionGameTime = 0;
        BossReturns.wavesCleared(level, pos, dungeon, PARTHENON.equals(dungeon) ? BossReturns.PARTHENON_DELAY : BossReturns.DELAY);
        targetPlayer = null;
        setVisualState(level, pos, state, false, false);
        level.playSound(null, pos, SoundEvents.TRIAL_SPAWNER_CLOSE_SHUTTER, SoundSource.BLOCKS, 1, 1);

        markUpdated();
    }

    private void dropRewards(final ServerLevel level, final BlockPos pos) {
        if (!PARTHENON.equals(dungeon)) {
            DungeonLoot.wavesWon(level, pos, dungeon, List.of());
            return;
        }
        final RandomSource random = level.getRandom();
        var rewards = new ArrayList<ItemStack>();
        rewards.add(new ItemStack(Items.GOLD_INGOT, 3 + random.nextInt(5)));
        rewards.add(new ItemStack(Items.IRON_INGOT, 5 + random.nextInt(6)));
        rewards.add(new ItemStack(Items.EMERALD, 1 + random.nextInt(3)));
        rewards.add(new ItemStack(Items.EXPERIENCE_BOTTLE, 2 + random.nextInt(4)));
        final int diamonds = random.nextInt(2);
        if (diamonds > 0) {
            rewards.add(new ItemStack(Items.DIAMOND, diamonds));
        }
        if (random.nextFloat() < 0.35F) {
            rewards.add(new ItemStack(Items.GOLDEN_APPLE));
        }
        if (!DungeonLoot.wavesWon(level, pos, dungeon, rewards)) {
            dropReward(level, pos, new ItemStack(OlympusItems.PARTHENON_KEY.get()));
            for (var stack : rewards) dropReward(level, pos, stack);
        }
    }

    private static void dropReward(final ServerLevel level, final BlockPos pos, final ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }

        Block.popResource(level, pos.above(), stack);
        level.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5D, pos.getY() + 1.15D, pos.getZ() + 0.5D, 8, 0.2D, 0.15D, 0.2D, 0.04D);
        level.playSound(null, pos, SoundEvents.TRIAL_SPAWNER_EJECT_ITEM, SoundSource.BLOCKS, 0.9F, 1.0F);
    }

    private static void setVisualState(final ServerLevel level, final BlockPos pos, final BlockState currentState, final boolean active, final boolean reward) {
        final BlockState state = currentState.setValue(ParthenonSpawnerBlock.ACTIVE, active).setValue(ParthenonSpawnerBlock.REWARD, reward);
        if (state != currentState) {
            level.setBlock(pos, state, Block.UPDATE_ALL);
        }

    }

    private void markUpdated() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }

    }

    @Override
    protected void loadAdditional(final ValueInput input) {
        super.loadAdditional(input);
        dungeon = switch (input.getStringOr(TAG_DUNGEON, PARTHENON)) {
            case BARRACKS -> BARRACKS;
            case TEMPLE -> TEMPLE;
            default -> PARTHENON;
        };

        final int idx = Mth.clamp(input.getIntOr(TAG_MODE, 0), 0, Mode.values().length - 1);
        mode = Mode.values()[idx];
        nextActionGameTime = Math.max(0L, input.getLongOr(TAG_NEXT_ACTION, 0L));
        rewardDropped = input.getBooleanOr(TAG_REWARD_DROPPED, false);
        targetPlayer = parseUuid(input.getStringOr(TAG_TARGET_PLAYER, ""));

        trackedMobs.clear();

        final int mobCount = Math.max(0, input.getIntOr(TAG_MOB_COUNT, 0));
        for (int index = 0; index < mobCount; index++) {
            final UUID uuid = parseUuid(input.getStringOr(TAG_MOB_PREFIX + index, ""));
            if (uuid != null) {
                final BlockPos lastPos = input.getLong(TAG_MOB_POS_PREFIX + index).map(BlockPos::of).orElse(worldPosition);
                trackedMobs.put(uuid, lastPos);
            }

        }

    }

    @Override
    protected void saveAdditional(final ValueOutput output) {
        super.saveAdditional(output);
        output.putString(TAG_DUNGEON, dungeon);
        output.putInt(TAG_MODE, mode.ordinal());
        output.putLong(TAG_NEXT_ACTION, nextActionGameTime);
        output.putBoolean(TAG_REWARD_DROPPED, rewardDropped);
        if (targetPlayer != null) {
            output.putString(TAG_TARGET_PLAYER, targetPlayer.toString());
        }

        output.putInt(TAG_MOB_COUNT, trackedMobs.size());
        int index = 0;
        for (final Map.Entry<UUID, BlockPos> entry : trackedMobs.entrySet()) {
            output.putString(TAG_MOB_PREFIX + index, entry.getKey().toString());
            output.putLong(TAG_MOB_POS_PREFIX + index, entry.getValue().asLong());
            index++;
        }

    }

    private static @Nullable UUID parseUuid(final String value) {
        try {
            return value.isEmpty() ? null : UUID.fromString(value);
        }
        catch (Exception _) {
            return null;
        }

    }

    private enum Mode {
        IDLE,
        FIRST_WAVE,
        BETWEEN_WAVES,
        SECOND_WAVE,
        REWARD,
        COOLDOWN
    }

}