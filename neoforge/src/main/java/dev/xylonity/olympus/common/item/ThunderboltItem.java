package dev.xylonity.olympus.common.item;

import dev.xylonity.olympus.common.ascent.Relics;
import dev.xylonity.olympus.common.entity.projectile.ThunderboltEntity;
import dev.xylonity.olympus.common.util.OlympusTooltip;
import dev.xylonity.olympus.config.OlympusConfig;
import dev.xylonity.olympus.registry.OlympusEntities;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import dev.xylonity.olympus.registry.OlympusSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

public final class ThunderboltItem extends TridentItem {
    public ThunderboltItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.FAIL;
        }
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public Projectile asProjectile(Level level, Position position, ItemStack stack, Direction direction) {
        var bolt = new ThunderboltEntity(OlympusEntities.THUNDERBOLT.get(), level);
        bolt.setPos(position.x(), position.y(), position.z());
        bolt.setItem(stack.copyWithCount(1));
        return bolt;
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity user, int remaining) {
        if (!(level instanceof ServerLevel server) || !(user instanceof ServerPlayer player)
                || getUseDuration(stack, user) - remaining < THROW_THRESHOLD_TIME
                || player.getCooldowns().isOnCooldown(stack) || !Relics.allowed(player, stack)) return false;

        // Only the discharge flies. The sealed relic stays with Zeus even if the chunk unloads.
        var shot = Projectile.spawnProjectileFromRotation(ThunderboltEntity::new, server, stack.copyWithCount(1),
                player, 0, PROJECTILE_SHOOT_POWER, 0);
        server.playSound(null, shot, OlympusSounds.THROW.get(), SoundSource.PLAYERS, 1, 1.15F);
        player.awardStat(Stats.ITEM_USED.get(this));
        player.getCooldowns().addCooldown(stack, OlympusConfig.INSTANCE.thunderboltCooldown.get() * 20);
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        var config = OlympusConfig.INSTANCE;
        OlympusTooltip.append(tooltip, "thunderbolt", 0xFFD05C,
                OlympusTooltip.ability(1),
                OlympusTooltip.ability(2,
                        OlympusTooltip.property("charge", OlympusTooltip.seconds(THROW_THRESHOLD_TIME / 20.0)),
                        OlympusTooltip.property("damage", OlympusTooltip.number(config.thunderboltDamage.get())),
                        OlympusTooltip.property("pvp_damage", OlympusTooltip.number(config.thunderboltPlayerDamage.get())),
                        OlympusTooltip.property("range", OlympusTooltip.number(config.relicRange.get())),
                        OlympusTooltip.property("cooldown", OlympusTooltip.seconds(config.thunderboltCooldown.get()))));
    }
}
