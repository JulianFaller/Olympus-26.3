package dev.xylonity.olympus.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

final class ThunderboltHandPose implements IClientItemExtensions {
    @Override
    public boolean applyForgeHandTransform(PoseStack pose, PlayerRenderState player, HumanoidArm arm,
                                           ItemStack stack, float partialTick, float equip, float swing) {
        var avatar = player.avatarRenderState;
        if (avatar == null || !avatar.isUsingItem || avatar.useItemHand.asArm(avatar.mainArm) != arm) return false;

        // Start at Minecraft's resting position and pivot the blade forward alongside the crosshair.
        float t = Math.clamp(avatar.ticksUsingItem(arm) / TridentItem.THROW_THRESHOLD_TIME, 0F, 1F);
        float charge = t * t * (3 - 2 * t);
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        pose.translate(side * (0.56F - 0.04F * charge), -0.52F - equip * 0.6F + 0.44F * charge, -0.72F - 0.14F * charge);
        pose.rotateDegrees(Axis.XP, -65 * charge);
        pose.rotateDegrees(Axis.ZP, side * 17 * charge);
        return true;
    }
}
