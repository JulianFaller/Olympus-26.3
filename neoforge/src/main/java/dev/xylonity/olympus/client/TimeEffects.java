package dev.xylonity.olympus.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.client.particle.ForgingSparkParticle;
import dev.xylonity.olympus.common.block.TimeGateBlock;
import dev.xylonity.olympus.common.tartaros.TartarosCycle;
import dev.xylonity.olympus.common.tartaros.TartarosWorld;
import dev.xylonity.olympus.common.tartaros.PortalTravel;
import dev.xylonity.olympus.registry.OlympusAttachments;
import net.minecraft.core.BlockPos;
import dev.xylonity.olympus.common.tartaros.TartarosCycle.Phase;
import dev.xylonity.olympus.network.payload.TimeEffectPayload;
import dev.xylonity.olympus.registry.OlympusBlocks;
import dev.xylonity.olympus.registry.OlympusParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.entity.DisplayRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

import java.util.BitSet;

@EventBusSubscriber(modid = Olympus.MOD_ID, value = Dist.CLIENT)
public final class TimeEffects {
    private static final Identifier VICTORY = Olympus.of("victory");
    private static final ContextKey<Scene> SCENE = new ContextKey<>(Olympus.of("time_scene"));
    private static final ContextKey<KronosGateRenderer> RIFT = new ContextKey<>(Olympus.of("kronos_gate"));
    private static final AABB TOWER = new AABB(-9, 73, -68, 10, 121, -34);
    private static TimeEffectPayload bridge;
    private static TimeEffectPayload victory;

    private record Scene(Vec3 camera, TimeEffectPayload effect, double age, BitSet gaps,
                         BlockModelRenderState rubble, BlockModelRenderState hand, VictoryClock clock) {}

    @SubscribeEvent
    public static void particles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(OlympusParticles.TIME_DUST.get(), ForgingSparkParticle.Provider::new);
    }

    public static boolean accepts(TimeEffectPayload effect, Identifier dimension, long now) {
        return effect.dimension().equals(dimension) && now < effect.end() && effect.end() > effect.start()
                && (effect.effect().equals(TartarosCycle.ARCH) || effect.effect().equals(VICTORY));
    }

    @SubscribeEvent
    public static void register(RegisterClientPayloadHandlersEvent event) {
        event.register(TimeEffectPayload.TYPE, (effect, context) -> context.enqueueWork(() -> {
            var level = Minecraft.getInstance().level;
            if (level == null || !accepts(effect, level.dimension().identifier(), level.getGameTime())) return;
            if (effect.effect().equals(VICTORY)) {
                if (victory == null || effect.start() >= victory.start()) victory = effect;
            } else if (bridge == null || effect.start() >= bridge.start()) {
                bridge = effect;
            }
        }));
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            bridge = null;
            victory = null;
        }
    }

    private static BlockPos gate(net.minecraft.client.multiplayer.ClientLevel level) {
        if (level.dimension() == TartarosWorld.KEY) return PortalTravel.EXIT;
        var player = Minecraft.getInstance().player;
        if (player == null) return null;
        var portal = player.getData(OlympusAttachments.ASCENT_STATUS).getCompoundOrEmpty("portal");
        return level.dimension().identifier().toString().equals(portal.getStringOr("dimension", ""))
                ? BlockPos.of(portal.getLongOr("pos", 0)) : null;
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        long now = level.getGameTime();
        if (victory != null && !accepts(victory, level.dimension().identifier(), now)) victory = null;
        var player = Minecraft.getInstance().player;
        if (player != null && !Minecraft.getInstance().isPaused() && now % 3 == 0) {
            var base = gate(level);
            if (base != null && base.closerToCenterThan(player.position(), 40)) {
                var block = level.getBlockState(base);
                if (block.is(OlympusBlocks.TIME_GATE.get()) && block.getValue(TimeGateBlock.PART) == TimeGateBlock.Part.VORTEX) {
                    var random = level.getRandom();
                    double side = random.nextBoolean() ? 1 : -1;
                    double z = random.nextBoolean() ? 1 : -1;
                    boolean brazier = random.nextBoolean();
                    level.addParticle(net.minecraft.core.particles.ParticleTypes.SMOKE,
                            base.getX() + .5 + side * (brazier ? 5.15 : 2.15),
                            base.getY() + (brazier ? .8 : random.nextBoolean() ? .2 : 8.6),
                            base.getZ() + .5 + z * (brazier ? 1.6 : .32), 0, .045, 0);
                }
            }
        }
        if (bridge == null) return;
        if (!accepts(bridge, level.dimension().identifier(), now)) {
            bridge = null;
            return;
        }
        if (Minecraft.getInstance().isPaused()) return;
        if (bridge.phase() != Phase.WARNING && bridge.phase() != Phase.RISING) return;
        int i = level.getRandom().nextInt(TartarosCycle.STONES.size());
        var pos = stone(i, bridge.phase().solid() ? 0 : drop(bridge, now - bridge.start(), i));
        level.addParticle(OlympusParticles.TIME_DUST.get(), pos.x, pos.y + 0.6, pos.z, 0, 0.18, 0);
    }

    @SubscribeEvent
    public static void extract(ExtractLevelRenderStateEvent event) {
        var state = event.getRenderState();
        Vec3 camera = event.getCamera().position();
        var level = event.getLevel();
        var dimension = level.dimension().identifier();
        long now = level.getGameTime();
        var gate = gate(level);
        if (gate != null && gate.closerToCenterThan(camera, 192) && level.hasChunkAt(gate)
                && level.getBlockState(gate).is(OlympusBlocks.TIME_GATE.get())
                && event.getFrustum().isVisible(new AABB(gate).inflate(7, 13, 4))) {
            var origin = Vec3.atBottomCenterOf(gate).subtract(camera);
            state.setRenderData(RIFT, KronosGateRenderer.extract(origin, now + (double) state.worldPartialTicks, level, gate));
        }
        VictoryClock clock = victory != null && accepts(victory, dimension, now)
                ? new VictoryClock(victory.origin().subtract(camera), now - victory.start() + state.worldPartialTicks) : null;
        if (bridge == null || !accepts(bridge, dimension, now) || !event.getFrustum().isVisible(TOWER)
                || bridge.origin().distanceToSqr(camera) > TartarosCycle.RANGE * TartarosCycle.RANGE) {
            if (clock != null) state.setRenderData(SCENE, new Scene(camera, null, 0, null, null, null, clock));
            return;
        }
        var resolver = Minecraft.getInstance().getBlockModelResolver();
        var hand = new BlockModelRenderState();
        var rubble = new BlockModelRenderState();
        var gaps = new BitSet();
        resolver.update(hand, Blocks.GOLD_BLOCK.defaultBlockState(), DisplayRenderer.BLOCK_DISPLAY_CONTEXT);
        if (!bridge.phase().solid()) {
            resolver.update(rubble, OlympusBlocks.TIME_BRIDGE_CRACKED.get().defaultBlockState(), DisplayRenderer.BLOCK_DISPLAY_CONTEXT);
            for (int i = 0; i < TartarosCycle.STONES.size(); i++) {
                var pos = TartarosCycle.STONES.get(i);
                if (level.hasChunkAt(pos) && level.getBlockState(pos).isAir()) gaps.set(i);
            }
        }
        state.setRenderData(SCENE, new Scene(camera, bridge, now - bridge.start() + state.worldPartialTicks,
                gaps, rubble, hand, clock));
    }

    /** Fraction of vertical displacement. The fall accelerates, the return eases into the deck. */
    public static double drop(TimeEffectPayload effect, double age, int index) {
        double stagger = (index * 17 % 23) / 23.0;
        if (effect.phase() == Phase.COLLAPSE) {
            double t = Math.clamp((age - stagger * 15) / (TartarosCycle.FALL_TICKS - 15), 0, 1);
            return t * t;
        }
        double t = Math.clamp((age / (effect.end() - effect.start()) - stagger * 0.25) / 0.75, 0, 1);
        return 1 - t * t * (3 - 2 * t);
    }

    private static Vec3 stone(int i, double d) {
        var pos = TartarosCycle.STONES.get(i);
        double spread = d * (0.25 + 0.4 * Math.abs(pos.getX()));
        double floor = 76.5 + (i * 13 % 5);
        return Vec3.atCenterOf(pos).add(Math.sin(i * 19) * spread,
                (floor - pos.getY() - 0.5) * d, Math.cos(i * 17) * spread);
    }

    @SubscribeEvent
    public static void draw(SubmitCustomGeometryEvent event) {
        var rift = event.getLevelRenderState().getRenderData(RIFT);
        if (rift != null) rift.submit(event.getSubmitNodeCollector());
        Scene scene = event.getLevelRenderState().getRenderData(SCENE);
        if (scene == null) return;
        if (scene.clock != null) scene.clock.submit(event.getSubmitNodeCollector());
        if (scene.effect == null) return;
        var stack = new PoseStack();
        stack.translate(-scene.camera.x, -scene.camera.y, -scene.camera.z);
        double progress = Math.clamp(scene.age / (scene.effect.end() - scene.effect.start()), 0, 1);
        double turns = switch (scene.effect.phase()) {
            case COLLAPSE -> progress;
            case RISING -> 1 + progress / 24;
            case OPEN, WARNING -> 1 + 1.0 / 24;
        };
        stack.pushPose();
        stack.translate(0.5, 113.5, -34.8);
        stack.rotate(Axis.ZP, (float) (-Math.TAU * turns));
        stack.translate(-0.2, -0.75, -0.1);
        stack.scale(0.4f, 5.85f, 0.2f);
        scene.hand.submit(stack, event.getSubmitNodeCollector(), LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
        stack.popPose();
        for (int i = scene.gaps.nextSetBit(0); i >= 0; i = scene.gaps.nextSetBit(i + 1)) {
            double d = drop(scene.effect, scene.age, i);
            Vec3 center = stone(i, d);
            stack.pushPose();
            stack.translate(center.x, center.y, center.z);
            stack.rotate(Axis.XP, (float) (Math.sin(i) * d * 1.3));
            stack.rotate(Axis.ZP, (float) (Math.cos(i * 13) * d));
            stack.translate(-0.5, -0.5, -0.5);
            scene.rubble.submit(stack, event.getSubmitNodeCollector(), LightCoordsUtil.pack(11, 0), OverlayTexture.NO_OVERLAY, 0);
            stack.popPose();
        }
    }
}
