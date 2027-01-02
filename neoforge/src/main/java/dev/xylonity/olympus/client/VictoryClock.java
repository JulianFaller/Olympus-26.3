package dev.xylonity.olympus.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.xylonity.olympus.registry.OlympusRenderTypes;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4fc;

/** The thirteenth stroke remains visible even with particles disabled. */
record VictoryClock(Vec3 origin, double age) {
    private static final int GOLD = 0xffd05a;
    private static final int ICE = 0x8fe6ff;

    void submit(SubmitNodeCollector collector) {
        var stack = new PoseStack();
        stack.translate(origin.x, origin.y + 0.2, origin.z);
        collector.submitCustomGeometry(stack, OlympusRenderTypes.underwaterSplash(), (pose, buffer) -> {
            var matrix = pose.pose();
            float fade = (float) Math.clamp((80 - age) / 8, 0, 1);
            ring(matrix, buffer, 4, 0.22, GOLD, fade);
            ring(matrix, buffer, 20, 0.12, ICE, fade * 0.75f);
            for (int i = 0; i < 12; i++) {
                stroke(matrix, buffer, i * Math.PI / 6, 18, 20, 0.32, ICE, fade);
            }
            if (age >= 52) {
                stroke(matrix, buffer, Math.PI / 12, 20 - Math.min(3, age - 52), 20, 0.45, GOLD, fade);
            }
            double angle = Math.TAU * Math.clamp(age / 48, 0, 1) + Math.PI / 12 * Math.clamp((age - 56) / 4, 0, 1);
            stroke(matrix, buffer, angle, 0, 17.6, 0.36, age >= 60 ? GOLD : ICE, fade);
            if (age >= 60) ring(matrix, buffer, 1 + (age - 60), 0.9, GOLD, fade);
        });
    }

    private static void ring(Matrix4fc pose, VertexConsumer buffer, double r, double width, int color, float a) {
        for (int i = 0; i < 96; i++) {
            double from = i * Math.TAU / 96;
            double to = (i + 1) * Math.TAU / 96;
            point(pose, buffer, from, r, 0, color, a);
            point(pose, buffer, to, r, 0, color, a);
            point(pose, buffer, to, r + width, 0, color, a);
            point(pose, buffer, from, r + width, 0, color, a);
        }
    }

    private static void stroke(Matrix4fc pose, VertexConsumer buffer, double angle, double from, double to,
                               double width, int color, float a) {
        point(pose, buffer, angle, from, -width / 2, color, a);
        point(pose, buffer, angle, from, width / 2, color, a);
        point(pose, buffer, angle, to, width / 2, color, a);
        point(pose, buffer, angle, to, -width / 2, color, a);
    }

    private static void point(Matrix4fc pose, VertexConsumer buffer, double angle, double r, double w, int color, float a) {
        float x = (float) (r * Math.sin(angle) + w * Math.cos(angle));
        float z = (float) (w * Math.sin(angle) - r * Math.cos(angle));
        buffer.addVertex(pose, x, 0, z).setColor(color | Math.round(a * 255) << 24);
    }
}
