package dev.xylonity.olympus.common.event;

import dev.xylonity.olympus.common.item.ability.BidentMinionAbility;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class AbilityTargets {
    private AbilityTargets() {}

    public static boolean allowed(Entity source, Entity target, ModConfigSpec.BooleanValue friendlyFire) {
        return allowed(source, target, friendlyFire.get());
    }

    public static boolean allowed(Entity source, Entity target, boolean friendlyFire) {
        if (source == target || target.isSpectator()) return false;
        if (!(source instanceof ServerPlayer player) || !(target instanceof LivingEntity living)) return true;
        if (!player.doTeamsAllowDamage(living)) return false;
        if (living instanceof Player other && (other.isCreative() || !player.canHarmPlayer(other)
                || !other.canHarmPlayer(player))) return false;
        if (BidentMinionAbility.isAlliedMinion(player, living)) return false;
        if (living instanceof OwnableEntity pet && pet.getRootOwner() instanceof Player owner
                && (owner == player || !player.canHarmPlayer(owner))) return false;
        return friendlyFire || !BidentMinionAbility.isAlliedEntity(player, living);
    }
}
