package dev.xylonity.olympus.common.item;

import dev.xylonity.olympus.common.event.AbilityTargets;

import dev.xylonity.olympus.config.OlympusConfig;
import dev.xylonity.olympus.common.util.OlympusTooltip;
import dev.xylonity.olympus.network.payload.CameraShakePayload;
import dev.xylonity.olympus.network.payload.LightningBoltPayload;
import dev.xylonity.olympus.registry.OlympusDamageTypes;
import dev.xylonity.olympus.registry.OlympusItems;
import dev.xylonity.olympus.registry.OlympusMobEffects;
import dev.xylonity.olympus.registry.OlympusParticles;
import dev.xylonity.olympus.registry.OlympusSounds;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.CuriosSlotTypes;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

public class BracersOfZeusItem extends Item implements ICurioItem {

    public BracersOfZeusItem(final Properties properties) {
        super(properties);
    }

    @Override
    public boolean canEquip(final SlotContext slotContext, final ItemStack stack) {
        return CuriosSlotTypes.Preset.BRACELET.id().equals(slotContext.identifier());
    }

    @Override
    public boolean canEquipFromUse(final SlotContext slotContext, final ItemStack stack) {
        return dev.xylonity.olympus.common.ascent.Relics.allowed(slotContext.entity(), stack)
                && canEquip(slotContext, stack);
    }

    @Override
    public void appendHoverText(final ItemStack stack, final TooltipContext context, final TooltipDisplay display, final Consumer<Component> tooltip, final TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        var config = OlympusConfig.INSTANCE;
        double low = config.bracersPlayerMinStun.get();
        double high = config.bracersPlayerMaxStun.get();
        final double minimumStun = OlympusConfig.INSTANCE.zeusBracersMinimumStunSeconds.get();
        final double maximumStun = OlympusConfig.INSTANCE.zeusBracersMaximumStunSeconds.get();
        final String stunDuration = OlympusTooltip.number(Math.min(minimumStun, maximumStun)) + "–" + OlympusTooltip.seconds(Math.max(minimumStun, maximumStun));
        OlympusTooltip.append(tooltip, "bracers_of_zeus", 0xF2D35E,
                OlympusTooltip.ability(1,
                        OlympusTooltip.property("damage", OlympusTooltip.number(OlympusConfig.INSTANCE.zeusBracersDamage.get())),
                        OlympusTooltip.property("pvp_damage", OlympusTooltip.number(config.bracersPlayerDamage.get())),
                        OlympusTooltip.property("pvp_stun", OlympusTooltip.number(Math.min(low, high)) + "–" + OlympusTooltip.seconds(Math.max(low, high))),
                        OlympusTooltip.property("chain_targets", Integer.toString(OlympusConfig.INSTANCE.zeusBracersChainJumps.get())),
                        OlympusTooltip.property("chain_range", OlympusTooltip.number(OlympusConfig.INSTANCE.zeusBracersChainRange.get())),
                        OlympusTooltip.property("stun_duration", stunDuration),
                        OlympusTooltip.property("cooldown", OlympusTooltip.seconds(OlympusConfig.INSTANCE.zeusBracersCooldownSeconds.get()))
                ));

    }

    /// Applies the special effect of the bracers (thunder damage)
    public static void tryActivateAbility(LivingEntity firstTarget, ServerPlayer player, DamageSource triggeringSource, float healthDamage) {
        // Lightning damage also fires the damage event. Never trigger another chain from it.
        if (!(firstTarget.level() instanceof ServerLevel level) || triggeringSource.is(OlympusDamageTypes.LIGHTNING) || healthDamage <= 0
                || !canStrike(player, firstTarget)) {
            return;
        }

        // Checks if the bracers of zeus are equipped
        final Optional<ItemStack> equippedBracers = CuriosApi.getCuriosInventory(player)
                .flatMap(handler -> handler.findFirstCurio(OlympusItems.BRACERS_OF_ZEUS.get()))
                .map(SlotResult::stack)
                .filter(stack -> dev.xylonity.olympus.common.ascent.Relics.allowed(player, stack));
        if (equippedBracers.isEmpty() || player.getCooldowns().isOnCooldown(equippedBracers.get())) {
            return;
        }

        // Cooldown
        final int cooldownTicks = Math.max(0, (int) Math.round(OlympusConfig.INSTANCE.zeusBracersCooldownSeconds.get() * 20.0D));
        if (cooldownTicks > 0) {
            player.getCooldowns().addCooldown(equippedBracers.get(), cooldownTicks);
        }

        // Damage accumulators
        final DamageSource damageSource = level.damageSources().source(OlympusDamageTypes.LIGHTNING, player);
        final Set<Integer> struckEntities = new HashSet<>();
        struckEntities.add(firstTarget.getId());

        // First lightning bolt from the sky to the hit entity
        final Vec3 ground = firstTarget.position();
        final Vec3 sky = new Vec3(firstTarget.getX(), level.getMaxY() + 8, firstTarget.getZ());
        strike(level, player, firstTarget, sky, ground, 1.0F, damageSource, true);

        // For each entity nearby, in chain (normal iterator)
        LivingEntity current = firstTarget;
        final int chainJumps = OlympusConfig.INSTANCE.zeusBracersChainJumps.get();
        for (int jump = 0; jump < chainJumps; jump++) {
            final LivingEntity next = findNextTarget(level, player, current, struckEntities);
            if (next == null) {
                break;
            }

            // Won't affect the same entity again
            struckEntities.add(next.getId());
            // Lightning bolt
            final float chainDamageMultiplier = OlympusConfig.INSTANCE.zeusBracersChainDamageMultiplier.get().floatValue();
            strike(level, player, next, midpoint(current), midpoint(next), chainDamageMultiplier, damageSource, false);
            current = next;
        }

    }

    private static boolean canStrike(ServerPlayer player, LivingEntity target) {
        if (target instanceof ServerPlayer opponent) {
            if (opponent.isCreative() || opponent.isSpectator() || !opponent.canHarmPlayer(player)) return false;
        } else if (!(target instanceof Mob)) {
            return false;
        }
        return AbilityTargets.allowed(player, target, OlympusConfig.INSTANCE.bracersFriendlyFire);
    }

    private static LivingEntity findNextTarget(ServerLevel level, ServerPlayer player, LivingEntity origin, Set<Integer> struckEntities) {
        return level.getEntitiesOfClass(LivingEntity.class, origin.getBoundingBox().inflate(OlympusConfig.INSTANCE.zeusBracersChainRange.get()),
                        target -> (target instanceof Enemy || target instanceof ServerPlayer)
                                && target.isAlive()
                                && !struckEntities.contains(target.getId())
                                && canStrike(player, target)
                )
                .stream()
                .min(Comparator.comparingDouble(origin::distanceToSqr))
                .orElse(null);
    }

    private static void strike(ServerLevel level, ServerPlayer player, LivingEntity target, Vec3 start, Vec3 end, float multiplier, DamageSource damageSource, boolean skyStrike) {
        // Lightning bolt particle and sound
        PacketDistributor.sendToPlayersNear(level, null, end.x, end.y, end.z, 128, new LightningBoltPayload(start, end, skyStrike));
        level.playSound(null, end.x, end.y, end.z, OlympusSounds.ZEUS_BRACERS_LIGHTNING_STRIKE.get(), SoundSource.PLAYERS, skyStrike ? 2.5F : 0.8F, 0.9F + level.getRandom().nextFloat() * 0.2F);

        // Camera shake
        if (skyStrike) {
            PacketDistributor.sendToPlayersNear(level, null, end.x, end.y, end.z, 36, new CameraShakePayload(end, 36, 1.7f, 35));
        }

        // Additional particles around
        spawnLightningSparks(level, target);

        // Applying the actual damage and status effect
        if (target.isAlive()) {
            var config = OlympusConfig.INSTANCE;
            boolean pvp = target instanceof ServerPlayer;
            float damage = (pvp ? config.bracersPlayerDamage : config.zeusBracersDamage).get().floatValue() * multiplier;
            if (damage > 0 && !target.hurtServer(level, damageSource, damage) && pvp) return;
            final int configuredMin = OlympusConfig.secondsToTicks((pvp ? config.bracersPlayerMinStun : config.zeusBracersMinimumStunSeconds).get());
            final int configuredMax = OlympusConfig.secondsToTicks((pvp ? config.bracersPlayerMaxStun : config.zeusBracersMaximumStunSeconds).get());
            final int minStunTicks = Math.min(configuredMin, configuredMax);
            final int maxStunTicks = Math.max(configuredMin, configuredMax);
            final int stunTicks = minStunTicks == maxStunTicks ? minStunTicks : player.getRandom().nextInt(minStunTicks, maxStunTicks);
            if (stunTicks > 0) {
                target.addEffect(new MobEffectInstance(OlympusMobEffects.LIGHTNING_STUN, stunTicks), player);
            }
        }

    }

    private static void spawnLightningSparks(final ServerLevel level, final LivingEntity target) {
        final RandomSource random = level.getRandom();
        final int count = 5 + random.nextInt(6);
        final double horizontalRadius = target.getBbWidth() * 0.5D + 0.25D;
        final double height = Math.max(0.5D, target.getBbHeight());

        // Conical distribution (looking upwards)
        for (int index = 0; index < count; index++) {
            final double angle = random.nextDouble() * Math.PI * 2.0D;
            final double radius = horizontalRadius * (0.65D + random.nextDouble() * 0.5D);
            level.sendParticles(OlympusParticles.LIGHTNING_SPARKS.get(), target.getX() + Math.cos(angle) * radius, target.getY() + random.nextDouble() * height, target.getZ() + Math.sin(angle) * radius, 1, 0, 0, 0, 0);
        }

    }

    private static Vec3 midpoint(final LivingEntity entity) {
        return entity.position().add(0, entity.getBbHeight() * 0.5, 0);
    }

}
