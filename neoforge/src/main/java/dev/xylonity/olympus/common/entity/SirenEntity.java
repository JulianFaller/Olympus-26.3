package dev.xylonity.olympus.common.entity;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.common.item.PoseidonCrownItem;
import dev.xylonity.olympus.config.OlympusConfig;
import dev.xylonity.olympus.registry.OlympusMobEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class SirenEntity extends Monster implements GeoEntity {
    private static final OlympusConfig CONFIG = OlympusConfig.INSTANCE;
    private static final ResourceKey<Structure> SUNKEN_TEMPLE = ResourceKey.create(Registries.STRUCTURE, Olympus.of("sunken_temple"));
    private static final EntityDataAccessor<Boolean> SINGING = SynchedEntityData.defineId(SirenEntity.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation SWIM = RawAnimation.begin().thenLoop("swim");
    private static final RawAnimation SONG = RawAnimation.begin().thenLoop("song");
    private static final RawAnimation STRIKE = RawAnimation.begin().thenLoop("strike");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int songTicks;
    private int cooldown;

    public SirenEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(CONFIG.sirenHealth.get());
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(CONFIG.sirenDamage.get());
        getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(CONFIG.sirenSongRange.get());
        setHealth(getMaxHealth());
        setPathfindingMalus(PathType.WATER, 0);
        moveControl = new SmoothSwimmingMoveControl<>(this, 65, 12, 0.1F, 0.02F, false);
        xpReward = 10;
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MOVEMENT_SPEED, 0.9).add(Attributes.ARMOR, 3);
    }

    private static @Nullable StructureStart findSunkenTemple(ServerLevel level, BlockPos pos) {
        Structure structure = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getValue(SUNKEN_TEMPLE);
        if (structure == null) return null;
        StructureStart start = level.structureManager().getStructureAt(pos, structure);
        return start.isValid() ? start : null;
    }

    public static boolean canSpawnInTemple(ServerLevel level, BoundingBox box) {
        AABB area = AABB.of(box).inflate(16.0);
        return level.getEntitiesOfClass(SirenEntity.class, area, LivingEntity::isAlive).size()
                < CONFIG.sirenTempleMaxCount.get();
    }

    public static boolean checkSirenSpawnRules(EntityType<? extends SirenEntity> type, LevelAccessor level,
            EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        if (level.getDifficulty() == Difficulty.PEACEFUL
                || !level.getFluidState(pos).is(FluidTags.WATER)
                || !level.getFluidState(pos.above()).is(FluidTags.WATER)) {
            return false;
        }
        if (level instanceof ServerLevel serverLevel) {
            StructureStart temple = findSunkenTemple(serverLevel, pos);
            if (temple != null) {
                return canSpawnInTemple(serverLevel, temple.getBoundingBox());
            }
        }
        return pos.getY() >= level.getSeaLevel() - 28
                && (reason != EntitySpawnReason.NATURAL || random.nextInt(8) == 0);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
            EntitySpawnReason reason, SpawnGroupData group) {
        if (reason == EntitySpawnReason.STRUCTURE) {
            setPersistenceRequired();
            setHomeTo(blockPosition(), 15);
        } else if (reason == EntitySpawnReason.NATURAL && level instanceof ServerLevel serverLevel) {
            StructureStart temple = findSunkenTemple(serverLevel, blockPosition());
            if (temple != null) {
                setHomeTo(temple.getBoundingBox().getCenter(), 18);
            }
        }
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    @Override
    public boolean checkSpawnObstruction(LevelReader level) {
        return level.isUnobstructed(this);
    }

    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        // PathfinderMob also uses this score to veto natural spawns in bright water.
        return level.getFluidState(pos).is(FluidTags.WATER) ? 1.0F : -1.0F;
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WaterBoundPathNavigation(this, level);
    }

    @Override
    protected void travelInWater(Vec3 input, double baseGravity, boolean isFalling, double oldY) {
        moveRelative(0.06F, input);
        move(MoverType.SELF, getDeltaMovement());
        setDeltaMovement(getDeltaMovement().scale(0.84));
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1, true));
        goalSelector.addGoal(2, new RandomSwimmingGoal(this, 0.65, 40));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true,
                (target, level) -> !PoseidonCrownItem.isEquipped(target)));
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !PoseidonCrownItem.isEquipped(target) && super.canAttack(target);
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        super.setTarget(target != null && PoseidonCrownItem.isEquipped(target) ? null : target);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SINGING, false);
    }

    public boolean isSinging() {
        return entityData.get(SINGING);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (getTarget() instanceof LivingEntity target && PoseidonCrownItem.isEquipped(target)) {
            setTarget(null);
            if (isSinging()) stopSong();
        }
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if (!isAlive() || isNoAi() || !isInWater() || hasEffect(OlympusMobEffects.PETRIFIED)
                || hasEffect(OlympusMobEffects.LIGHTNING_STUN) || !(getTarget() instanceof ServerPlayer player)
                || !player.isAlive() || player.isCreative() || player.isSpectator()
                || PoseidonCrownItem.isEquipped(player) || player.isPassenger()
                || !canAttack(player) || distanceTo(player) > CONFIG.sirenSongRange.get()
                || distanceToSqr(player) < 6.25 || !hasLineOfSight(player)) {
            if (isSinging()) stopSong();
            return;
        }

        if (!isSinging()) {
            entityData.set(SINGING, true);
            player.sendOverlayMessage(Component.translatable("olympus.siren.song"));
        }
        getNavigation().stop();
        getLookControl().setLookAt(player, 40, 40);
        if (songTicks % 20 == 0) playSound(SoundEvents.ALLAY_AMBIENT_WITH_ITEM, 1.6F, 0.65F);
        if (songTicks % 4 == 0) {
            level.sendParticles(ParticleTypes.NOTE, getX(), getEyeY() + 0.5, getZ(), 1, 0.3, 0.12, 0.3, 0);
            level.sendParticles(ParticleTypes.NAUTILUS, player.getX(), player.getY(0.5), player.getZ(), 6, 0.5, 0.5, 0.5, 0.1);
        }

        // Pull shorebound players horizontally. Once submerged they can be drawn down as well.
        Vec3 pull = position().subtract(player.position());
        if (!player.isInWater()) pull = pull.multiply(1, 0, 1);
        Vec3 direction = pull.normalize();
        double impulse = Math.min(CONFIG.sirenPull.get(), 0.32 - player.getDeltaMovement().dot(direction));
        if (impulse > 0) {
            player.push(direction.scale(impulse));
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
        }
        if (++songTicks >= CONFIG.sirenSongTicks.get()) stopSong();
    }

    private void stopSong() {
        entityData.set(SINGING, false);
        cooldown = CONFIG.sirenSongCooldown.get();
        songTicks = 0;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ALLAY_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ALLAY_DEATH;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("body", 2, state ->
                state.setAndContinue(isSinging() ? SONG : isSwinging() ? STRIKE : state.isMoving() ? SWIM : IDLE)));
    }
}
