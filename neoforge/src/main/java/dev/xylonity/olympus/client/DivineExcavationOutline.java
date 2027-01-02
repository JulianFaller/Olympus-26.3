package dev.xylonity.olympus.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.common.event.DivineExcavation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = Olympus.MOD_ID, value = Dist.CLIENT)
public final class DivineExcavationOutline {
    private static final ContextKey<Preview> PREVIEW = new ContextKey<>(Olympus.of("divine_excavation_outline"));
    private static final int OUTLINE_COLOR = ARGB.color(216, 255, 255, 255);

    private record Entry(BlockPos pos, VoxelShape shape, boolean translucent) {}
    private record Preview(Vec3 camera, List<Entry> entries, float lineWidth, boolean improvedTransparency) {}

    private DivineExcavationOutline() {}

    @SubscribeEvent
    public static void extract(ExtractLevelRenderStateEvent event) {
        var minecraft = Minecraft.getInstance();
        var player = minecraft.player;
        if (player == null || minecraft.gui.hud.isHidden() || minecraft.getCameraEntity() != player) return;
        var renderState = event.getRenderState();
        if (renderState.blockOutlineRenderState == null) return;
        if (!(minecraft.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        var level = event.getLevel();
        var center = hit.getBlockPos();
        var targets = DivineExcavation.previewTargets(level, player, center, hit.getDirection());
        if (targets.isEmpty()) return;

        var context = CollisionContext.of(event.getCamera().entity());
        var modelSet = minecraft.getModelManager().getBlockStateModelSet();
        List<Entry> entries = new ArrayList<>(targets.size() + 1);
        addEntry(entries, level, center, context, modelSet);
        for (var pos : targets) {
            addEntry(entries, level, pos, context, modelSet);
        }
        if (entries.isEmpty()) return;

        float lineWidth = Math.max(1.5F, minecraft.getWindow().getAppropriateLineWidth() * 0.8F);
        renderState.blockOutlineRenderState = null;
        renderState.setRenderData(PREVIEW, new Preview(
                event.getCamera().position(),
                entries,
                lineWidth,
                minecraft.gameRenderer.useImprovedTransparency()
        ));
    }

    private static void addEntry(
            List<Entry> entries,
            ClientLevel level,
            BlockPos pos,
            CollisionContext context,
            BlockStateModelSet modelSet
    ) {
        var state = level.getBlockState(pos);
        var shape = state.getShape(level, pos, context);
        if (shape.isEmpty()) return;
        boolean translucent = modelSet.get(state).hasMaterialFlag(level, pos, state, 1);
        entries.add(new Entry(pos, shape, translucent));
    }

    @SubscribeEvent
    public static void draw(SubmitCustomGeometryEvent event) {
        var preview = event.getLevelRenderState().getRenderData(PREVIEW);
        if (preview == null) return;

        var collector = event.getSubmitNodeCollector();
        var renderType = preview.improvedTransparency()
                ? RenderTypes.linesTranslucentNoDepthWrite()
                : RenderTypes.linesTranslucent();
        var camera = preview.camera();
        var poseStack = new PoseStack();

        for (var entry : preview.entries()) {
            var pos = entry.pos();
            poseStack.pushPose();
            poseStack.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);
            collector.submitShapeOutline(poseStack, entry.shape(), renderType, OUTLINE_COLOR, preview.lineWidth(), entry.translucent());
            poseStack.popPose();
        }
    }
}
