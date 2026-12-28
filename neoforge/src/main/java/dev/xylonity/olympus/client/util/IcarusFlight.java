package dev.xylonity.olympus.client.util;

import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.registry.OlympusAttachments;
import dev.xylonity.olympus.registry.OlympusItems;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Keep the animation on the wearer, since one renderer can draw multiple players per frame. */
@EventBusSubscriber(modid = Olympus.MOD_ID, value = Dist.CLIENT)
public final class IcarusFlight {
    public record Pose(float spread, float thrust) {}
    public static final ContextKey<Pose> POSE = new ContextKey<>(Olympus.of("icarus_pose"));
    private static final Map<Player, IcarusFlight> FLIGHTS = new WeakHashMap<>();

    private float oldSpread;
    private float spread;
    private float oldThrust;
    private float thrust;

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide()) return;
        if (!player.getItemBySlot(EquipmentSlot.CHEST).is(OlympusItems.ICARUS_WINGS.get())) {
            FLIGHTS.remove(player);
            return;
        }
        var flight = FLIGHTS.computeIfAbsent(player, ignored -> new IcarusFlight());
        boolean flying = player.isFallFlying();
        boolean boosting = flying && Boolean.TRUE.equals(player.getExistingDataOrNull(OlympusAttachments.ICARUS_THRUST));
        flight.oldSpread = flight.spread;
        flight.oldThrust = flight.thrust;
        flight.spread = Mth.approach(flight.spread, flying ? 1 : 0, 0.125F);
        flight.thrust = Mth.approach(flight.thrust, boosting ? 1 : 0, 0.2F);
    }

    public static void extract(Player player, AvatarRenderState state) {
        var flight = FLIGHTS.get(player);
        if (flight == null) return;
        float partial = Mth.clamp(state.ageInTicks - player.tickCount, 0, 1);
        state.setRenderData(POSE, new Pose(Mth.lerp(partial, flight.oldSpread, flight.spread),
                Mth.lerp(partial, flight.oldThrust, flight.thrust)));
    }
}
