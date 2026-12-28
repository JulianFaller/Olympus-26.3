package dev.xylonity.olympus.client.item.model;

import dev.xylonity.olympus.client.util.IcarusFlight;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.object.equipment.ElytraModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;

public final class IcarusWingsModel extends ElytraModel {
    private final Wing left;
    private final Wing right;

    private IcarusWingsModel(ModelPart root) {
        super(root);
        left = new Wing(root.getChild("left_wing"), 1);
        right = new Wing(root.getChild("right_wing"), -1);
    }

    @Override
    public void setupAnim(HumanoidRenderState state) {
        resetPose();
        var pose = state.getRenderData(IcarusFlight.POSE);
        float spread = smooth(pose != null ? pose.spread() : state.isFallFlying ? 1 : 0);
        float thrust = spread * smooth(pose == null ? 0 : pose.thrust());
        float phase = state.ageInTicks * (Mth.TWO_PI / 14);
        left.animate(state, spread, thrust, phase);
        right.animate(state, spread, thrust, phase);
    }

    private static float smooth(float t) {
        return t * t * (3 - 2 * t);
    }

    private static final class Wing {
        private final ModelPart joint;
        private final int side;
        private final ModelPart[] primaries;
        private final ModelPart[] coverts;
        private final ModelPart[] crest;

        Wing(ModelPart joint, int side) {
            this.joint = joint;
            this.side = side;
            primaries = feathers("primary_", 7);
            coverts = feathers("covert_", 6);
            crest = feathers("crest_", 4);
        }

        private ModelPart[] feathers(String prefix, int count) {
            ModelPart[] parts = new ModelPart[count];
            for (int i = 0; i < count; i++) parts[i] = joint.getChild(prefix + i);
            return parts;
        }

        void animate(HumanoidRenderState state, float spread, float thrust, float phase) {
            // In the player's local frame +Y follows the spine toward the feet.
            // Keep the pivot over the torso even in a steep dive.
            float restY = state.isCrouching ? 3.5F : 0.8F;
            joint.y += Mth.lerp(spread, restY, 8.5F);
            joint.x -= side * spread;
            joint.z -= 0.65F * spread;
            float beat = thrust * Mth.sin(phase);
            joint.zRot = -side * Mth.lerp(spread, state.isCrouching ? 0.38F : 0.16F, 0.84F);
            joint.xRot = Mth.lerp(spread, state.isCrouching ? 0.68F : 0.25F, 0.1F) + 0.48F * beat;
            joint.yRot = side * (0.08F * spread - 0.16F * beat);

            // Sweep the outer feathers back as the wing opens, keeping the leading edge behind the neck.
            for (int i = 0; i < crest.length; i++) crest[i].y += spread * i * 0.9F;
            for (int i = 0; i < coverts.length; i++) coverts[i].y += spread * i * 0.57F;
            for (int i = 0; i < primaries.length; i++) {
                ModelPart feather = primaries[i];
                // Let the tips follow the stroke slightly later than the shoulder.
                float ripple = thrust * Mth.sin(phase - 0.35F - i * 0.09F);
                feather.xRot += 0.12F * ripple;
                feather.zRot *= 0.65F + 0.35F * spread + 0.14F * thrust + 0.05F * ripple;
                feather.y += spread * i * 0.74F;
            }
        }
    }

    public static ElytraModel create(boolean baby) {
        MeshDefinition mesh = new MeshDefinition();
        addWing(mesh.getRoot(), "left_wing", 1);
        addWing(mesh.getRoot(), "right_wing", -1);
        LayerDefinition layer = LayerDefinition.create(mesh, 64, 32);
        if (baby) layer = layer.apply(ElytraModel.BABY_TRANSFORMER);
        return new IcarusWingsModel(layer.bakeRoot());
    }

    private static void addWing(PartDefinition root, String name, int side) {
        // Bury the hinge in the back so the feathers remain attached at the top of the stroke.
        PartDefinition wing = root.addOrReplaceChild(name, CubeListBuilder.create().texOffs(48, 5)
                        .addBox(-1.5F, -2, -1.75F, 3, 4, 4),
                PartPose.offset(side * 3.5F, 0, 1.2F));
        // Long primaries fan outward. Offset the faces in depth so adjacent vanes overlap cleanly.
        int[] lengths = {12, 16, 20, 23, 24, 21, 17};
        for (int i = 0; i < lengths.length; i++) {
            feather(wing, "primary_" + i, side, -1.35F + i * 1.22F, 1 - i * 0.63F,
                    i * 0.16F, 15 - i * 6.8F, lengths[i], 0);
        }
        // Two shorter tiers follow the arch of the leading edge.
        for (int i = 0; i < 6; i++) {
            feather(wing, "covert_" + i, side, -1 + i * 1.5F, -i * 0.67F,
                    1.15F + i * 0.14F, 17 - i * 7, 8 + 2 * Math.min(i, 5 - i), 16);
        }
        for (int i = 0; i < 4; i++) {
            feather(wing, "crest_" + i, side, -1 + i * 2.2F, -0.5F - i * 1.25F,
                    2.1F + i * 0.12F, 22 - i * 12, 5, 32);
        }
        wing.addOrReplaceChild("clasp", CubeListBuilder.create().texOffs(48, 0)
                .addBox(-1.5F, -1.5F, 0, 3, 3, 1), PartPose.offsetAndRotation(-side, 2, 3.5F, 0, 0, 0.7854F));
    }

    private static void feather(PartDefinition wing, String name, int side, float x, float y, float z,
                                float angle, int length, int u) {
        int taper = length > 12 ? 6 : 3;
        CubeListBuilder vane = CubeListBuilder.create().mirror(side < 0)
                .texOffs(u, 0).addBox(-2, 0, 0, 4, length - taper, 1)
                .texOffs(u, 20).addBox(-1.5F, length - taper, 0, 3, taper - 2, 1)
                .texOffs(u, 24).addBox(-1, length - 2, 0, 2, 1, 1)
                .texOffs(u, 26).addBox(-0.5F, length - 1, 0, 1, 1, 1);
        wing.addOrReplaceChild(name, vane, PartPose.offsetAndRotation(side * x, y, z, 0, 0,
                (float) Math.toRadians(angle * side)));
    }
}
