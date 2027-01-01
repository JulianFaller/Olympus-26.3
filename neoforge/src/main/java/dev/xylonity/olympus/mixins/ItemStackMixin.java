package dev.xylonity.olympus.mixins;

import dev.xylonity.olympus.common.event.OlympusServerEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Consumer;

@Mixin(ItemStack.class)
abstract class ItemStackMixin {
    @Inject(method = "applyDamage(ILnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Consumer;)V", at = @At("HEAD"))
    private void olympus$warn(int damage, LivingEntity owner, Consumer<ItemStack> onBreak, CallbackInfo ci) {
        if (!(owner instanceof ServerPlayer player)) return;
        OlympusServerEvents.warnDurability(player, (ItemStack) (Object) this, damage);
    }
}
