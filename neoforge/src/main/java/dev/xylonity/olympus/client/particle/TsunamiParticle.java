package dev.xylonity.olympus.client.particle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.xylonity.olympus.network.payload.TsunamiPayload;
import dev.xylonity.olympus.registry.OlympusRenderTypes;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.ParticleGroupRenderState;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4fc;

import java.util.List;

/** A single translucent surface per cast, with a curling crest and a trailing sheet of water. */
public final class TsunamiParticle extends Particle {
    public static final ParticleRenderType TYPE = new ParticleRenderType("OLYMPUS_TSUNAMI", "OLYMPUS_TSUNAMI");
    private final TsunamiPayload wave;

    public TsunamiParticle(ClientLevel level, TsunamiPayload wave) {
        super(level, wave.origin().x, wave.origin().y, wave.origin().z);
        this.wave = wave;
        lifetime = (int) Math.ceil(wave.range() * 2) + 7;
        hasPhysics = false;
        setBoundingBox(new AABB(wave.origin(), wave.origin().add(wave.forward().scale(wave.range()))).inflate(6));
    }

    @Override
    public ParticleRenderType getGroup() {
        return TYPE;
    }

    @Override
    public void tick() {
        if (++age >= lifetime) {
            remove();
            return;
        }
        var front = snapshot(Vec3.ZERO, 0);
        for (int i = 0; i < 10; i++) {
            Vec3 crest = front.column(random.nextDouble() * 2 - 1).point(6);
            Vec3 spray = wave.forward().scale(0.13 + random.nextDouble() * 0.26);
            level.addParticle(i % 3 == 0 ? ParticleTypes.CLOUD : ParticleTypes.SPLASH,
                    crest.x, crest.y, crest.z, spray.x, random.nextDouble() * 0.18, spray.z);
        }
    }

    private Front snapshot(Vec3 camera, float partialTick) {
        double t = age + partialTick;
        double distance = wave.distance(t);
        float fade = (float) Math.clamp((lifetime - t) / 7, 0, 1);
        return new Front(wave.origin().subtract(camera).add(wave.forward().scale(distance)),
                wave.forward(), wave.side(), wave.halfWidth(distance), wave.height(distance) * fade, t, fade);
    }

    public static final class Group extends ParticleGroup<TsunamiParticle> {
        public Group(ParticleEngine engine) {
            super(engine);
        }

        @Override
        public ParticleGroupRenderState extractRenderState(Frustum frustum, Camera camera, float partialTick) {
            return new State(particles.stream().filter(p -> frustum.isVisible(p.getBoundingBox()))
                    .map(p -> p.snapshot(camera.position(), partialTick)).toList());
        }
    }

    private record State(List<Front> waves) implements ParticleGroupRenderState {
        @Override
        public void submit(SubmitNodeCollector collector, CameraRenderState camera) {
            if (waves.isEmpty()) return;
            collector.submitCustomGeometry(new PoseStack(), OlympusRenderTypes.underwaterSplash(),
                    (pose, buffer) -> waves.forEach(w -> w.draw(pose.pose(), buffer)));
        }
    }

    private record Front(Vec3 center, Vec3 direction, Vec3 side, double width, double height, double time, float fade) {
        Column column(double u) {
            double ripple = Math.sin(15 * u + time * 0.42) + 0.4 * Math.sin(32 * u - time * 0.31);
            double edge = Math.sqrt(Math.max(0, 1 - u * u));
            Vec3 base = center.add(side.scale(u * width)).add(direction.scale(0.09 * ripple - 0.85 * u * u));
            return new Column(base, direction, height * edge * (1 + 0.075 * ripple), fade * (float) edge, ripple);
        }

        void draw(Matrix4fc pose, VertexConsumer buffer) {
            var left = column(-1);
            for (int i = 1; i <= 40; i++) {
                var right = column(i / 20.0 - 1);
                for (int row = 1; row < Column.PROFILE.length; row++) {
                    left.vertex(pose, buffer, row - 1);
                    right.vertex(pose, buffer, row - 1);
                    right.vertex(pose, buffer, row);
                    left.vertex(pose, buffer, row);
                }
                // Broken foam lines travel up the back before spilling over the lip.
                for (int band = 0; band < 4; band++) {
                    double phase = (time * 0.045 + band * 0.25) % 1;
                    left.foam(pose, buffer, phase, 0);
                    right.foam(pose, buffer, phase, 0);
                    right.foam(pose, buffer, phase, 0.028);
                    left.foam(pose, buffer, phase, 0.028);
                }
                left = right;
            }
        }
    }

    private record Column(Vec3 base, Vec3 forward, double height, float fade, double ripple) {
        // Forward offset, elevation, then RGBA. Trace the back, foaming lip and concave face.
        static final float[][] PROFILE = {
                {-1.18F, 0,     0.08F, 0.52F, 0.85F, 0},
                {-0.77F, 0.09F, 0.04F, 0.30F, 0.71F, 0.52F},
                {-0.48F, 0.38F, 0.02F, 0.44F, 0.84F, 0.75F},
                {-0.28F, 0.73F, 0.03F, 0.72F, 0.94F, 0.72F},
                {-0.14F, 0.91F, 0.30F, 0.92F, 1, 0.85F},
                {0.02F, 1,      0.92F, 1, 1, 0.96F},
                {0.20F, 0.98F,  1, 1, 1, 0.93F},
                {0.33F, 0.88F,  0.66F, 0.96F, 1, 0.87F},
                {0.36F, 0.70F,  0.85F, 1, 1, 0.16F},
                {0.17F, 0.81F,  0.26F, 0.92F, 1, 0.7F},
                {0.01F, 0.66F,  0.01F, 0.57F, 0.88F, 0.64F},
                {-0.05F, 0.38F, 0.02F, 0.34F, 0.68F, 0.83F},
                {0.04F, 0.13F,  0.03F, 0.64F, 0.91F, 0.77F},
                {0.33F, 0.02F,  0.68F, 0.98F, 1, 0.2F}
        };

        Vec3 point(int row) {
            var band = PROFILE[row];
            return base.add(forward.scale(height * band[0])).add(0, height * band[1], 0);
        }

        void foam(Matrix4fc pose, VertexConsumer buffer, double phase, double thickness) {
            double t = 1 + phase * 3 + ripple * 0.16 + thickness;
            int row = (int) t;
            Vec3 p = point(row).lerp(point(row + 1), t - row).subtract(forward.scale(0.018));
            float alpha = (float) (Math.sin(phase * Math.PI) * Math.max(0, 0.15 + 0.38 * Math.sin(phase * 9 + ripple * 3)));
            buffer.addVertex(pose, (float) p.x, (float) p.y, (float) p.z).setColor(0.62F, 0.97F, 1, alpha * fade);
        }

        void vertex(Matrix4fc pose, VertexConsumer buffer, int row) {
            var p = point(row);
            var band = PROFILE[row];
            float light = (float) (0.93 + 0.07 * Math.sin(ripple * 3 + row));
            buffer.addVertex(pose, (float) p.x, (float) p.y, (float) p.z)
                    .setColor(band[2] * light, band[3] * light, band[4], band[5] * fade);
        }
    }
}
