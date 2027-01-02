package dev.xylonity.olympus.common.ascent;

import dev.xylonity.olympus.common.tartaros.TideCourse;
import dev.xylonity.olympus.config.OlympusConfig;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

final class TideVolley {
    private static final int WINDUP = 10;
    private final List<Harpoon> shots = new ArrayList<>();
    private int cooldown;
    private int side = 1;
    private Vec3 muzzle;
    private Vec3 aim;
    private Vec3 previous;

    void clear() {
        shots.forEach(Entity::discard);
        shots.clear();
        cooldown = 0;
        side = 1;
        previous = null;
        muzzle = null;
    }

    void tick(ServerPlayer player) {
        shots.removeIf(Entity::isRemoved);
        int x = player.getBlockX();
        if (x <= TideCourse.WEST || x >= TideCourse.EAST || Math.abs(player.getBlockZ()) >= TideCourse.WIDTH
                || player.getY() < 100 || player.getY() > 107) {
            muzzle = null;
            previous = null;
            cooldown = 0;
            return;
        }
        var level = player.level();
        Vec3 movement = previous == null ? Vec3.ZERO : player.position().subtract(previous);
        previous = player.position();
        if (cooldown == 0) {
            int gun = TideCourse.battery(x);
            side = -side;
            muzzle = new Vec3(gun + 0.5, 103.5, 0.5 + side * 5.4);
            // Lock in a lead once. Changing depth, stopping or turning after the cue evades the shot.
            aim = player.getBoundingBox().getCenter().add(movement.scale(Math.min(14, 4.5 / Math.max(0.01, movement.length()))));
            level.playSound(null, gun + 0.5, 103.5, muzzle.z, SoundEvents.GUARDIAN_ATTACK, SoundSource.HOSTILE, 0.7F, 1.7F);
            cooldown = WINDUP;
        }
        if (muzzle != null && cooldown % 2 == 0) {
            for (int i = 0; i <= 12; i++) {
                Vec3 dot = muzzle.lerp(aim, i / 12.0);
                level.sendParticles(player, ParticleTypes.ELECTRIC_SPARK, true, true, dot.x, dot.y, dot.z, 1, 0, 0, 0, 0);
            }
        }
        if (--cooldown == 0 && muzzle != null) {
            var shot = new Harpoon(player, muzzle);
            Vec3 delta = aim.subtract(muzzle);
            shot.shoot(delta.x, delta.y, delta.z, 1.65F, 0);
            if (level.addFreshEntity(shot)) shots.add(shot);
            level.playSound(null, muzzle.x, muzzle.y, muzzle.z, SoundEvents.TRIDENT_THROW.value(), SoundSource.HOSTILE, 1, 1.1F);
            muzzle = null;
            int interval = OlympusConfig.INSTANCE.tideShotTicks.get();
            cooldown = (x >= 248 ? interval : interval + 10) - WINDUP;
        }
    }

    private static final class Harpoon extends ThrownTrident {
        private final ServerPlayer target;

        Harpoon(ServerPlayer player, Vec3 from) {
            super(player.level(), from.x, from.y, from.z, new ItemStack(Items.TRIDENT));
            target = player;
            pickup = Pickup.DISALLOWED;
            setNoGravity(true);
        }

        @Override public boolean shouldBeSaved() { return false; }

        @Override
        protected boolean canHitEntity(Entity entity) {
            return entity == target && super.canHitEntity(entity);
        }

        @Override
        protected void onHitEntity(EntityHitResult hit) {
            target.hurtServer(target.level(), damageSources().trident(this, this), OlympusConfig.INSTANCE.tideShotDamage.get());
            playSound(SoundEvents.TRIDENT_HIT, 1, 1);
            discard();
        }

        @Override
        protected void onHitBlock(BlockHitResult hit) {
            playSound(SoundEvents.TRIDENT_HIT_GROUND, 0.8F, 1);
            discard();
        }

        @Override
        public void tick() {
            if (tickCount >= 16 || target.level() != level() || !target.isAlive()) discard();
            else super.tick();
        }
    }
}
