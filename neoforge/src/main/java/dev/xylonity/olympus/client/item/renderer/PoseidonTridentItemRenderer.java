package dev.xylonity.olympus.client.item.renderer;

import com.geckolib.constant.DataTickets;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoItemRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.math.Axis;
import dev.xylonity.olympus.client.item.model.PoseidonTridentModel;
import dev.xylonity.olympus.common.item.PoseidonTridentItem;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import org.jspecify.annotations.Nullable;

public final class PoseidonTridentItemRenderer extends GeoItemRenderer<PoseidonTridentItem> {

    private static final DataTicket<Boolean> CHARGING = DataTicket.create("olympus_poseidon_trident_charging", Boolean.class);

    public PoseidonTridentItemRenderer() {
        super(new PoseidonTridentModel<>());
    }

    @Override
    public void addRenderData(final PoseidonTridentItem animatable, final @Nullable RenderData renderData, final GeoRenderState renderState, final float partialTick) {
        boolean charging = false;
        if (renderData != null && renderData.itemOwner() != null) {
            final LivingEntity living = renderData.itemOwner().asLivingEntity();
            if (living != null && living.isUsingItem() && living.getUseItem().is(animatable)) {
                final ItemDisplayContext context = renderData.renderPerspective();
                final boolean rightHandUsed = (living.getUsedItemHand() == InteractionHand.MAIN_HAND) == (living.getMainArm() == HumanoidArm.RIGHT);
                charging = rightHandUsed
                        ? (context == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)
                        : (context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND);
            }
        }

        renderState.addGeckolibData(CHARGING, charging);
    }

    @Override
    public void adjustRenderPose(final RenderPassInfo<GeoRenderState> renderPassInfo) {
        if (Boolean.TRUE.equals(renderPassInfo.getGeckolibData(CHARGING))) {
            final ItemDisplayContext context = renderPassInfo.getGeckolibData(DataTickets.ITEM_RENDER_PERSPECTIVE);
            if (context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND) {
                renderPassInfo.poseStack().rotate(Axis.XP.rotationDegrees(180));
                renderPassInfo.poseStack().translate(0, -1.25, -1);
            }
            else if (context == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND) {
                renderPassInfo.poseStack().translate(0.5, -1, 0.55);
                renderPassInfo.poseStack().rotate(Axis.XP.rotationDegrees(-35));
            }
            else if (context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND) {
                renderPassInfo.poseStack().translate(-0.5, -1, 0.55);
                renderPassInfo.poseStack().rotate(Axis.XP.rotationDegrees(-35));
            }

        }

        super.adjustRenderPose(renderPassInfo);
    }

}