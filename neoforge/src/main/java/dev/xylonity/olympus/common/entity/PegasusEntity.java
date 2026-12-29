package dev.xylonity.olympus.common.entity;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import dev.xylonity.olympus.config.OlympusConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class PegasusEntity extends Horse implements GeoEntity {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation SADDLED = RawAnimation.begin().thenLoop("saddled");
    private static final RawAnimation BARE = RawAnimation.begin().thenLoop("bare");
    private static final RawAnimation SPECIAL = RawAnimation.begin().thenLoop("flight");

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("saddle", 0, state ->
                state.setAndContinue(isSaddled() ? SADDLED : BARE)));
        controllers.add(new AnimationController<>("movement", 3, state ->
                state.setAndContinue(isAirborne() ? SPECIAL : state.isMoving() ? WALK : IDLE)));
    }

    private boolean isAirborne() {
        // A stationary remote mount can arrive before its first on-ground movement packet.
        return !onGround() && !isInWater() && level().noCollision(this, getBoundingBox().move(0, -0.05, 0));
    }

    public PegasusEntity(EntityType<? extends Horse> type, Level level) {
        super(type, level);
    }

    @Override
    public boolean isFlyingVehicle() {
        return isTamed() && isSaddled();
    }

    @Override
    protected void tickRidden(Player rider, Vec3 input) {
        super.tickRidden(rider, input);
        if (!isLocalInstanceAuthoritative() || onGround() || isInWater() || isInLava()) return;
        // A regular horse jump launches the mount. Release forward to glide down.
        Vec3 motion = input.z > 0 ? rider.getLookAngle().scale(OlympusConfig.INSTANCE.pegasusSpeed.get())
                : new Vec3(0, -0.15, 0);
        setDeltaMovement(motion);
        resetFallDistance();
    }

    @Override
    public boolean causeFallDamage(double distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean canFallInLove() {
        return false;
    }

    @Override
    protected boolean canParent() {
        return false;
    }

    @Override
    public boolean canMate(Animal partner) {
        return false;
    }

    @Override
    public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return null;
    }
}
