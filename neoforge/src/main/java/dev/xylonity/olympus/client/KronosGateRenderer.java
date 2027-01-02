package dev.xylonity.olympus.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.common.block.TimeGateBlock;
import dev.xylonity.olympus.common.tartaros.KronosGate;
import dev.xylonity.olympus.registry.OlympusRenderTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.entity.DisplayRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4fc;

record KronosGateRenderer(Vec3 origin, double age, BlockModelRenderState chain, BlockModelRenderState fire,
                          BlockModelRenderState[] stones, java.util.BitSet foundation, boolean compact) {
    private static final Identifier VORTEX = Olympus.of("textures/effect/kronos_vortex.png");

    static KronosGateRenderer extract(Vec3 origin, double age, ClientLevel level, BlockPos gate) {
        var resolver = Minecraft.getInstance().getBlockModelResolver();
        var chain = new BlockModelRenderState();
        var fire = new BlockModelRenderState();
        resolver.update(chain, Blocks.IRON_CHAIN.defaultBlockState(), DisplayRenderer.BLOCK_DISPLAY_CONTEXT);
        resolver.update(fire, Blocks.FIRE.defaultBlockState(), DisplayRenderer.BLOCK_DISPLAY_CONTEXT);
        boolean compact = level.getBlockState(gate).getValue(TimeGateBlock.PART) == TimeGateBlock.Part.COMPACT;
        var blocks = java.util.List.of(Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.BLACKSTONE,
                Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS, Blocks.MAGMA_BLOCK, Blocks.OBSIDIAN,
                Blocks.CHISELED_POLISHED_BLACKSTONE);
        var stones = new BlockModelRenderState[blocks.size()];
        for (int i = 0; i < stones.length; i++) {
            stones[i] = new BlockModelRenderState();
            resolver.update(stones[i], blocks.get(i).defaultBlockState(), DisplayRenderer.BLOCK_DISPLAY_CONTEXT);
        }
        // Project the paving only onto exposed solid ground. No world edits or invisible obstacles.
        var foundation = new java.util.BitSet();
        for (int x = -6; !compact && x <= 6; x++) {
            for (int z = -3; z <= 3; z++) {
                if (Math.abs(x) + Math.abs(z) > 8 || Math.abs(z) == 3 && Math.abs(x) < 3) continue;
                var cell = gate.offset(x, 0, z);
                var floor = cell.below();
                if (level.getBlockState(cell).isAir() && level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)) {
                    foundation.set((x + 6) * 7 + z + 3);
                }
            }
        }
        return new KronosGateRenderer(origin, age, chain, fire, stones, foundation, compact);
    }

    void submit(SubmitNodeCollector collector) {
        var stack = new PoseStack();
        stack.translate(origin.x, origin.y, origin.z);
        if (compact) {
            // The one-block opening is still usable in narrow rooms. Its frame is visual only.
            stack.scale(.2f, 1f / 3, .2f);
            for (var cell : KronosGate.LARGE) {
                int stone = switch (cell.part()) {
                    case BRICKS -> 0;
                    case CRACKED -> 2;
                    case EMBER -> 3;
                    case OBSIDIAN -> 4;
                    case SEAL -> 5;
                    default -> -1;
                };
                if (stone < 0) continue;
                stack.pushPose();
                stack.translate(cell.x() - .5, cell.y(), cell.z() - .5);
                stones[stone].submit(stack, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
                stack.popPose();
            }
        }
        for (int i = foundation.nextSetBit(0); i >= 0; i = foundation.nextSetBit(i + 1)) {
            int x = i / 7 - 6;
            int z = i % 7 - 3;
            int stone = Math.abs(x) == 3 && Math.abs(z) == 2 || Math.abs(x) == 6 && Math.abs(z) == 1
                    ? 3 : Math.floorMod(x * 13 + z * 7, 3);
            float rise = Math.abs(z) == 1 ? .16f : .035f;
            stack.pushPose();
            stack.translate(x - .5, 0, z - .5);
            stack.scale(1, rise, 1);
            stones[stone].submit(stack, collector, stone == 3 ? LightCoordsUtil.FULL_BRIGHT : LightCoordsUtil.pack(11, 12),
                    OverlayTexture.NO_OVERLAY, 0);
            stack.popPose();
        }
        double turn = age * 0.016;
        float c = (float) Math.cos(turn) / 10.4f;
        float s = (float) Math.sin(turn) / 10.4f;
        for (int face = 0; face < 2; face++) {
            stack.pushPose();
            if (face == 1) stack.rotate(Axis.YP, (float) Math.PI);
            collector.submitCustomGeometry(stack, RenderTypes.entityCutout(VORTEX), (pose, buffer) -> {
                vertex(pose.pose(), buffer, -2.5f, 0, c, s);
                vertex(pose.pose(), buffer, 2.5f, 0, c, s);
                vertex(pose.pose(), buffer, 2.5f, 9, c, s);
                vertex(pose.pose(), buffer, -2.5f, 9, c, s);
            });
            collector.submitCustomGeometry(stack, OlympusRenderTypes.underwaterSplash(), (pose, buffer) -> {
                var matrix = pose.pose();
                for (int side : new int[]{-1, 1}) {
                    for (int i = 0; i < 10; i++) {
                        float w = 0.024f * (i + 1);
                        rect(matrix, buffer, side * (2.5f - w), 0, w * side, 9, 0.05f, 0x20ff2709);
                        rect(matrix, buffer, -2.5f, side == 1 ? 9 - w : 0, 5, w, 0.05f, 0x20ff2709);
                    }
                    for (int x : new int[]{1, 2, 4}) {
                        float left = side * x - 0.24f;
                        int color = 0xfffc381a;
                        rect(matrix, buffer, left, 10.68f, .48f, .08f, .51f, color);
                        rect(matrix, buffer, left + .4f, 10.28f, .08f, .4f, .51f, color);
                        rect(matrix, buffer, left + .08f, 10.28f, .32f, .08f, .51f, color);
                        rect(matrix, buffer, left + .08f, 10.36f, .08f, .16f, .51f, color);
                        rect(matrix, buffer, left + .16f, 10.44f, .12f, .08f, .51f, color);
                    }
                }
                for (int i = 0; i < 82; i++) {
                    double t = (age * .012 + i * .618) % 1;
                    double angle = i * 19 + t * 2;
                    float x = (float) (2.42 * Math.cos(angle) * (1 - t));
                    float y = (float) (4.5 + 4.35 * Math.sin(angle) * (1 - t));
                    float size = (float) (.052 * Math.sin(t * Math.PI));
                    rect(matrix, buffer, x, y, size, size, .09f, i % 3 == 0 ? 0xffffce66 : 0xffff531b);
                }
            });
            for (int sign : new int[]{-1, 1}) {
                links(stack, collector, sign * 2.65, 10.95, .85, sign * 1.45, 8.12, .95);
                links(stack, collector, sign * 5, 9.5, .65, sign * 5, 6, .65);
                links(stack, collector, sign * 5, 6, .65, sign * 2.42, 5.65, .65);
                links(stack, collector, sign * 4.35, 3.5, .48, sign * 6.6, .05, 2.7);
                links(stack, collector, sign * 3, 1.5, 1.4, sign * 3.8, .05, 3);
                links(stack, collector, sign * 3, 11, 0, sign * 3, 12.35, 0);
                stack.pushPose();
                stack.translate(sign * 5.15 - .5, .15, 1.1);
                fire.submit(stack, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
                stack.popPose();
            }
            stack.popPose();
        }
    }

    private void links(PoseStack stack, SubmitNodeCollector collector, double x, double y, double z,
                       double endX, double endY, double endZ) {
        var delta = new Vec3(endX - x, endY - y, endZ - z);
        int count = (int) Math.ceil(delta.length());
        stack.pushPose();
        stack.translate(x, y, z);
        stack.rotate(Axis.YP, (float) Math.atan2(delta.x, delta.z));
        stack.rotate(Axis.XP, (float) Math.acos(delta.y / delta.length()));
        stack.scale(1.65f, (float) delta.length() / count, 1.65f);
        stack.translate(-.5, 0, -.5);
        for (int i = 0; i < count; i++) {
            chain.submit(stack, collector, LightCoordsUtil.pack(10, 10), OverlayTexture.NO_OVERLAY, 0);
            stack.translate(0, 1, 0);
        }
        stack.popPose();
    }

    private static void vertex(Matrix4fc pose, VertexConsumer buffer, float x, float y, float c, float s) {
        float dy = 4.5f - y;
        buffer.addVertex(pose, x, y, .045f).setColor(-1)
                .setUv(.5f + c * x - s * dy, .5f + s * x + c * dy)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(0, 1, 0);
    }

    private static void rect(Matrix4fc pose, VertexConsumer buffer, float x, float y, float w, float h, float z, int color) {
        buffer.addVertex(pose, x, y, z).setColor(color);
        buffer.addVertex(pose, x + w, y, z).setColor(color);
        buffer.addVertex(pose, x + w, y + h, z).setColor(color);
        buffer.addVertex(pose, x, y + h, z).setColor(color);
    }
}
