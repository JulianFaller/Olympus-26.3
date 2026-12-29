package dev.xylonity.olympus.common.effect;

import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.registry.OlympusMobEffects;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;

public final class PetrifiedEffect extends MobEffect {
    public PetrifiedEffect() {
        super(MobEffectCategory.HARMFUL, 0x929E93);
        addAttributeModifier(Attributes.ATTACK_DAMAGE, Olympus.of("stone_attack"), -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.JUMP_STRENGTH, Olympus.of("stone_jump"), -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, Olympus.of("stone_speed"), -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    public static boolean apply(ServerLevel level, LivingEntity source, LivingEntity target, int ticks) {
        if (!target.addEffect(new MobEffectInstance(OlympusMobEffects.PETRIFIED, ticks), source)) return false;
        if (target instanceof net.minecraft.world.entity.Mob mob) mob.getNavigation().stop();
        target.stopUsingItem();
        if (target.isFallFlying()) target.stopFallFlying();
        level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.STONE_BREAK, target.getSoundSource(), 1.0F, 0.6F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()),
                target.getX(), target.getY(0.5), target.getZ(), 40, 0.35, 0.7, 0.35, 0.1);
        return true;
    }
}
