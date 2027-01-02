package dev.xylonity.olympus.client.item.model;

import dev.xylonity.olympus.common.ascent.DivineArmor;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorType;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/** Armor parts share the humanoid pivots. Each material occupies a 128 by 64 region at double resolution. */
public final class DivineArmorModel extends HumanoidModel<HumanoidRenderState> implements IClientItemExtensions {
    private static final int PLATE = 0, RIM = 1, SHADOW = 2, STONE = 3, LIGHT = 4, CLOTH = 5, STEEL = 6,
            LINING = 7, BREAST = 8, SCALE = 9, CAPE = 10, LEATHER = 11, VISOR = 12, KNEE = 13, CUFF = 14, EDGE = 15;
    private static final PartPose HALF = PartPose.ZERO.withScale(.5f);
    private final boolean hasCape;

    public DivineArmorModel(DivineArmor item) {
        super(layer(item).bakeRoot());
        hasCape = item.type == ArmorType.CHESTPLATE;
    }

    @Override
    public Model getHumanoidArmorModel(ItemStack stack, EquipmentClientInfo.LayerType layer, Model original) {
        return this;
    }

    @Override
    public void setupAnim(HumanoidRenderState state) {
        super.setupAnim(state);
        if (!hasCape) return;
        var cape = body.getChild("mantle");
        float lean = state instanceof AvatarRenderState avatar ? avatar.capeLean + avatar.capeFlap * .5f : 0;
        float swing = state.walkAnimationSpeed * (.34f + .065f * (float) Math.cos(state.walkAnimationPos * .67));
        cape.xRot = .19f + Math.clamp(lean * .012f, 0, .9f) + swing + (state.isCrouching ? .22f : 0);
        cape.yRot = state instanceof AvatarRenderState avatar ? Math.clamp(avatar.capeLean2 * .005f, -.3f, .3f) : 0;
    }

    private static LayerDefinition layer(DivineArmor item) {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var head = root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        head.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        var body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
        var torso = new Plates();
        String god = item.god;
        if (item.type == ArmorType.HELMET) head.addOrReplaceChild("crown", helmet(god).boxes, HALF);
        if (item.type == ArmorType.CHESTPLATE) {
            torso.box(SHADOW, 0, .2, -2.55, 9, 10.5, 5.2);
            torso.box(PLATE, 0, .1, -2.8, 9.5, 6, 5.6);
            torso.box(BREAST, 0, .7, -3.4, 9, 5.5, .8);
            torso.box(RIM, 0, 6.1, -3.1, 8, .45, .6);
            for (int i = 0; i < 3; i++) {
                for (int side : new int[]{-1, 1}) {
                    torso.box(SCALE, side * 1.37, 6.6 + i * 1.25, -2.96, 2.6, 1.15, .55);
                }
            }
            if (god.equals("hades")) {
                torso.box(STEEL, 0, 2.1, -3.8, 3, 2.5, .6);
                torso.box(STEEL, 0, 4.5, -3.8, 2, .75, .6);
                for (int side : new int[]{-1, 1}) torso.box(VISOR, side * .7, 3.2, -3.92, .65, .75, .2);
            }
            if (god.equals("poseidon")) jewel(torso, 0, 2.6, -3.8, 2.4);
            var fabric = new Plates();
            fabric.box(CAPE, 0, 0, 0, 10, 17, .5);
            for (int i = -4; i <= 4; i++) {
                double h = switch (god) {
                    case "zeus" -> 1.4 - Math.abs(i) * .2;
                    case "poseidon" -> 2.6 - Math.abs(i) * .45;
                    default -> .6 + Math.floorMod(i * 5, 7) * .42;
                };
                fabric.box(god.equals("zeus") ? RIM : CLOTH, i * 1.1, 17, 0, 1.1, h, .5);
            }
            body.addOrReplaceChild("mantle", fabric.boxes, PartPose.offset(0, .25f, 2.95f).withScale(.5f));
        }
        if (item.type == ArmorType.LEGGINGS) {
            torso.box(LEATHER, 0, 10, -2.98, 9.45, 2, 5.96);
            for (double y : new double[]{10, 11.6}) torso.box(RIM, 0, y, -3.04, 9.6, .35, 6.08);
            if (god.equals("poseidon")) {
                for (int i = -1; i <= 1; i++) torso.box(RIM, i, 9.45, -3.5, .5, 2, .5);
                torso.box(RIM, 0, 11.35, -3.5, 2.5, .5, .5);
                torso.box(RIM, 0, 11.8, -3.5, .5, 1, .5);
            } else jewel(torso, 0, 9.95, -3.4, 2.35);
        }
        body.addOrReplaceChild("plates", torso.boxes, HALF);
        for (int s : new int[]{-1, 1}) {
            String side = s == 1 ? "left" : "right";
            var arm = root.addOrReplaceChild(side + "_arm", CubeListBuilder.create(), PartPose.offset(s * 5, 2, 0));
            var leg = root.addOrReplaceChild(side + "_leg", CubeListBuilder.create(), PartPose.offset(s * 1.9f, 12, 0));
            if (item.type == ArmorType.CHESTPLATE) arm.addOrReplaceChild("pauldron", arm(god, s).boxes, HALF);
            var lower = new Plates();
            if (item.type == ArmorType.LEGGINGS) {
                lower.box(SHADOW, s * .18, 0, -2.28, 4.17, 6.9, 4.56);
                lower.box(SCALE, s * 1.3, .15, -2.57, 2.45, 3.65, 5.14);
                lower.box(RIM, s * 1.3, 3.78, -2.6, 2.5, .4, 5.2);
                lower.box(CLOTH, -s * 1, 0, -2.83, 1.78, 4.95, .65);
                lower.box(EDGE, -s * 1, 4.9, -2.86, 1.8, .45, .65);
                lower.box(RIM, s * .18, 5.6, -2.45, 4.2, .9, 4.9);
                lower.box(RIM, 0, 4.9, -3.1, 3.15, 2.8, .75);
                lower.box(KNEE, 0, 5.24, -3.25, 2.4, 2.1, .55);
            } else if (item.type == ArmorType.BOOTS) {
                lower.box(PLATE, s * .25, 6.6, -2.55, 4.3, 5, 5.1);
                lower.box(CUFF, s * .25, 7, -2.71, 3.6, 3, .5);
                lower.box(RIM, s * .25, 9.8, -2.81, 4.38, .6, 5.62);
                lower.box(LEATHER, s * .25, 10.4, -3.35, 4.32, 1.65, 6);
                lower.box(PLATE, s * .25, 10.56, -3.55, 4.22, 1.12, 1.8);
                lower.box(SHADOW, s * .25, 11.7, -3.58, 4.35, .45, 6.2);
            }
            leg.addOrReplaceChild("greave", lower.boxes, HALF);
        }
        return LayerDefinition.create(mesh, 512, 256);
    }

    private static Plates arm(String god, int s) {
        var p = new Plates();
        p.box(SHADOW, s, -2, -2.4, 4.7, 5, 4.8);
        p.box(STEEL, s * 1.4, -2.94, -3.1, 5.4, 3.7, 6.2);
        p.box(RIM, s * 1.4, .65, -3.22, 5.6, .55, 6.44);
        p.box(SCALE, s * 1.45, 1.2, -2.76, 4.95, 1.5, 5.52);
        p.box(RIM, s * 1.45, 2.7, -2.8, 5, .4, 5.6);
        p.box(RIM, -s * .56, -3.3, -3.3, .65, 4.3, 6.6);
        if (!god.equals("hades")) jewel(p, -s * .5, -.8, -3.57, 1.9);
        if (god.equals("poseidon") || god.equals("ares") || god.equals("hades")) {
            for (int i = 0; i < 2; i++) {
                double x = s * (1.45 + 2 * i);
                p.box(RIM, x, -4.25 + i * .55, -.85, 1.35, 2.25, 1.7);
                p.box(god.equals("hades") ? LIGHT : EDGE, x + s * .55, -5.35 + i * .55, -.54, .85, 1.66, 1.08);
            }
        }
        p.box(CUFF, s, 5.65, -2.49, 4.83, 3.55, 4.98);
        p.box(CUFF, s * 3.38, 5.7, -1.9, .45, 3.4, 3.8);
        for (double y : new double[]{5.45, 9.05}) p.box(RIM, s, y, -2.6, 5, .55, 5.2);
        return p;
    }

    private static Plates helmet(String god) {
        var p = new Plates();
        boolean mask = god.equals("ares") || god.equals("hades");
        p.box(PLATE, 0, -8.67, -4.48, 9, 2.55, 9);
        p.box(SHADOW, 0, -6.2, 3.95, 8.95, 6.2, .65);
        p.box(RIM, 0, -6.77, -4.74, 9.38, 1.24, 9.48);
        p.box(RIM, 0, -6, -4.87, 1, 2.6, .74);
        if (mask) {
            p.box(VISOR, 0, -5.8, -4.32, 8.6, 5.7, .45);
            for (int s : new int[]{-1, 1}) {
                p.box(STONE, s * 1.93, -4.62, -4.52, 2.11, 1.07, .3);
                p.box(LIGHT, s * 1.77, -4.5, -4.58, 1.18, .79, .25);
                p.box(PLATE, s * 3.2, -3.4, -4.6, 2.65, 3.3, .85);
                p.box(RIM, s * 1.91, -3.4, -4.69, .48, 3.4, .85);
                p.box(RIM, s * 2.9, -3.52, -4.72, 2.4, .5, .85);
            }
        } else jewel(p, 0, -7.76, -5.05, 2.4);
        for (int s : new int[]{-1, 1}) {
            p.box(PLATE, s * 4.22, -6.1, -4.35, .71, 5.8, 8.7);
            p.box(mask ? RIM : PLATE, s * 3.8, -5.57, -4.53, 1, 5.13, .8);
            if (god.equals("zeus")) {
                for (int f = 0; f < 4; f++) {
                    p.box(LINING, s * (4.76 + .49 * f), -8.3 - f * .87, -1 + f * .94, .68, 3.15, 1.23);
                    p.box(RIM, s * (4.8 + .49 * f), -6.4 - f * .87, -1 + f * .94, .72, 1.38, 1.3);
                }
                jewel(p, s * 4.74, -6.65, -1.5, 1.65);
            } else if (god.equals("poseidon")) {
                p.box(PLATE, s * 3.4, -10.6, -4, .94, 2.8, 1);
                p.box(LINING, s * 3.4, -11.2, -3.84, .55, 1.27, .7);
                p.box(RIM, s * 4.86, -7.8, -.46, .71, 2, 3.8);
                p.box(RIM, s * 5.24, -8.9, 2.25, .65, 2.46, 1.15);
            } else if (god.equals("hades")) {
                for (double z : new double[]{-4.1, 2.6}) {
                    p.box(SHADOW, s * 3.9, -9.5, z, 1.9, 2.55, 1.8);
                    p.box(PLATE, s * 4.22, -10.85, z + .24, 1.23, 1.8, 1.42);
                    p.box(STEEL, s * 3.82, -11.71, z + .38, .85, 1.2, 1);
                }
            }
        }
        switch (god) {
            case "ares" -> {
                p.box(LEATHER, 0, -9.8, -4.25, 1.85, 1.5, 9.5);
                for (int i = 0; i < 12; i++) {
                    double y = -13.46 + .057 * i * i;
                    p.box(CLOTH, 0, y, -5 + i, 2.86, 3.8, 1.03);
                    p.box(RIM, 0, y + 3.55, -5 + i, 3, .5, 1.06);
                }
            }
            case "hades" -> p.box(RIM, 0, -9.48, -4.68, 1.35, 3.6, .8);
            case "poseidon" -> {
                p.box(RIM, 0, -11.1, -4.73, 1, 3.6, 1);
                p.box(LINING, 0, -12.47, -4.55, .63, 1.9, .71);
            }
            case "zeus" -> {
                p.box(RIM, 0, -10.14, -4.68, 1.92, .74, .82);
                for (int i = 0; i < 3; i++) {
                    p.box(RIM, -.32 + .39 * i, -8.65 - i * .61, -4.69, .86, 1.12, .85);
                    p.box(RIM, -.48 + .39 * i, -10.52 - i * .61, -4.69, .86, 1.12, .85);
                }
            }
        }
        return p;
    }

    private static void jewel(Plates p, double x, double y, double z, double size) {
        p.box(RIM, x, y, z, size, size, .65);
        p.box(STONE, x, y + size * .2, z - .16, size * .6, size * .6, .45);
        p.box(LIGHT, x - size * .13, y + size * .25, z - .21, size * .23, size * .23, .25);
    }

    private static final class Plates {
        final CubeListBuilder boxes = CubeListBuilder.create();

        void box(int material, double center, double top, double front, double width, double height, double depth) {
            boxes.texOffs(material % 4 * 128, material / 4 * 64).addBox((float) (center * 2 - width),
                    (float) (top * 2), (float) (front * 2), (float) (width * 2), (float) (height * 2), (float) (depth * 2));
        }
    }
}
