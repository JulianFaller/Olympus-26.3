package dev.xylonity.olympus.mixins;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.xylonity.olympus.client.item.model.IcarusWingsModel;
import dev.xylonity.olympus.registry.OlympusItems;
import net.minecraft.client.model.object.equipment.ElytraModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.WingsLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(WingsLayer.class)
public abstract class WingsLayerMixin {
    @Unique private ElytraModel olympus$wings;
    @Unique private ElytraModel olympus$babyWings;

    // Replace just the selected mesh. Vanilla still handles equipment textures, glint and outlines.
    @ModifyVariable(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;FF)V",
            at = @At("STORE"), ordinal = 0)
    private ElytraModel olympus$icarusModel(ElytraModel original, PoseStack poses, SubmitNodeCollector collector,
                                           int light, HumanoidRenderState state, float yaw, float pitch) {
        if (!state.chestEquipment.is(OlympusItems.ICARUS_WINGS.get())) return original;
        if (state.isBaby) {
            if (olympus$babyWings == null) olympus$babyWings = IcarusWingsModel.create(true);
            return olympus$babyWings;
        }
        if (olympus$wings == null) olympus$wings = IcarusWingsModel.create(false);
        return olympus$wings;
    }
}
