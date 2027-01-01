package dev.xylonity.olympus.common.item;

import dev.xylonity.olympus.common.event.AbilityTargets;

import dev.xylonity.olympus.common.effect.PetrifiedEffect;
import dev.xylonity.olympus.common.entity.MedusaEntity;
import dev.xylonity.olympus.common.item.ability.BidentMinionAbility;
import dev.xylonity.olympus.config.OlympusConfig;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import dev.xylonity.olympus.registry.OlympusSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class MedusaHeadItem extends Item {
    private static final DustParticleOptions GAZE = new DustParticleOptions(0x87F450, 1.15F);

    public MedusaHeadItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        return use(player.level(), player, hand);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        var player = context.getPlayer();
        return player == null ? InteractionResult.PASS : use(context.getLevel(), player, context.getHand());
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;
        if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer caster)) return InteractionResult.SUCCESS;

        var config = OlympusConfig.INSTANCE;
        int range = config.headRange.get();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(range));
        int hits = 0;
        for (var mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(range))) {
            if (!canPetrify(player, mob)) continue;

            // At melee range the crosshair can hit the body while the eyes lie outside the cone.
            var bounds = mob.getBoundingBox();
            Vec3 point = bounds.clip(eye, end).orElse(bounds.getCenter());
            if (!visible(server, player, eye, look, point, range)) {
                point = mob.getEyePosition();
                if (!visible(server, player, eye, look, point, range)) continue;
            }
            if (!PetrifiedEffect.apply(server, player, mob, config.headPetrifyTicks.get())) continue;
            hits++;
            Vec3 start = eye.add(0, -0.3, 0);
            for (int i = 1; i < 16; i++) {
                var spark = start.lerp(point, i / 16.0);
                server.sendParticles(GAZE, spark.x, spark.y, spark.z, 1, 0.02, 0.02, 0.02, 0);
            }
        }
        if (hits == 0) {
            caster.sendOverlayMessage(Component.translatable("olympus.medusa.miss", range));
        } else {
            caster.sendOverlayMessage(Component.translatable("olympus.medusa.hit", hits));
            server.playSound(null, player.blockPosition(), OlympusSounds.MEDUSA.get(), SoundSource.PLAYERS, 1, 0.6F);
            player.getCooldowns().addCooldown(stack, config.headCooldownSeconds.get() * 20);
        }
        return InteractionResult.SUCCESS;
    }

    public static boolean canPetrify(Player player, Mob mob) {
        return canPetrify(player, mob, false);
    }

    public static boolean canPetrify(Player player, Mob mob, boolean aegis) {
        var config = OlympusConfig.INSTANCE;
        return mob instanceof Enemy && !(mob instanceof MedusaEntity) && mob.isAlive()
                && AbilityTargets.allowed(player, mob, aegis ? config.aegisFriendlyFire : config.medusaHeadFriendlyFire) && !BidentMinionAbility.isMinion(mob);
    }

    private static boolean visible(ServerLevel level, Player player, Vec3 eye, Vec3 look, Vec3 point, int range) {
        Vec3 delta = point.subtract(eye);
        return delta.lengthSqr() <= range * range && look.dot(delta.normalize()) >= 0.82
                && level.clip(new ClipContext(eye, point, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
    }
}
