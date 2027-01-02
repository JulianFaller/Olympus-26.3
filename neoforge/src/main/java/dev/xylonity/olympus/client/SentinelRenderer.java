package dev.xylonity.olympus.client;

import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.common.tartaros.TartarosSentinel;
import dev.xylonity.olympus.registry.OlympusEntities;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = Olympus.MOD_ID, value = Dist.CLIENT)
public final class SentinelRenderer extends HumanoidMobRenderer<TartarosSentinel, HumanoidRenderState, HumanoidModel<HumanoidRenderState>> {
    private final Identifier texture;

    private SentinelRenderer(EntityRendererProvider.Context context, String name) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.ZOMBIE)), 0.4F);
        texture = Olympus.of("textures/entity/" + name + ".png");
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(OlympusEntities.CHAIN_KEEPER.get(), context -> new SentinelRenderer(context, "chain_keeper"));
        event.registerEntityRenderer(OlympusEntities.WRECK_DIVER.get(), context -> new SentinelRenderer(context, "wreck_diver"));
        event.registerEntityRenderer(OlympusEntities.PRISON_SHADE.get(), context -> new SentinelRenderer(context, "prison_shade"));
        event.registerEntityRenderer(OlympusEntities.ASH_HOPLITE.get(), context -> new SentinelRenderer(context, "ash_hoplite"));
    }

    @Override
    protected HumanoidModel.ArmPose getArmPose(TartarosSentinel mob, HumanoidArm arm) {
        if (arm == mob.getMainArm() && mob.isCurrentlyGlowing()) {
            return mob.getType() == OlympusEntities.ASH_HOPLITE.get()
                    ? HumanoidModel.ArmPose.SPEAR : HumanoidModel.ArmPose.THROW_TRIDENT;
        }
        return super.getArmPose(mob, arm);
    }

    @Override
    public HumanoidRenderState createRenderState() {
        return new HumanoidRenderState();
    }

    @Override
    public Identifier getTextureLocation(HumanoidRenderState state) {
        return texture;
    }
}
