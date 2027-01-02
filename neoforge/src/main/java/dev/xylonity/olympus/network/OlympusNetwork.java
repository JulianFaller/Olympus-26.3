package dev.xylonity.olympus.network;

import dev.xylonity.olympus.common.ascent.AscentView;
import dev.xylonity.olympus.common.item.HermesSandalsItem;
import dev.xylonity.olympus.common.item.AresHelmetItem;
import dev.xylonity.olympus.common.item.PoseidonCrownItem;
import dev.xylonity.olympus.network.payload.CameraShakePayload;
import dev.xylonity.olympus.network.payload.DamageNumberPayload;
import dev.xylonity.olympus.network.payload.ChestLocksPayload;
import dev.xylonity.olympus.network.payload.TsunamiPayload;
import dev.xylonity.olympus.network.payload.TimeEffectPayload;
import dev.xylonity.olympus.network.payload.HermesJumpPayload;
import dev.xylonity.olympus.network.payload.LightningBoltPayload;
import dev.xylonity.olympus.network.payload.LyreMusicPayload;
import dev.xylonity.olympus.network.payload.SoulSalvationPayload;
import dev.xylonity.olympus.network.payload.PoseidonBoostPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class OlympusNetwork {

    public static void registerPayloads(final RegisterPayloadHandlersEvent event) {
        event.registrar("7")
                .playToClient(TimeEffectPayload.TYPE, TimeEffectPayload.CODEC)
                .playToClient(ChestLocksPayload.TYPE, ChestLocksPayload.CODEC)
                .playToClient(DamageNumberPayload.TYPE, DamageNumberPayload.CODEC)
                .playToClient(TsunamiPayload.TYPE, TsunamiPayload.CODEC)
                .playToClient(AscentView.TYPE, AscentView.CODEC)
                .playToClient(CameraShakePayload.TYPE, CameraShakePayload.STREAM_CODEC)
                .playToClient(LightningBoltPayload.TYPE, LightningBoltPayload.STREAM_CODEC)
                .playToClient(LyreMusicPayload.TYPE, LyreMusicPayload.STREAM_CODEC)
                .playToClient(SoulSalvationPayload.TYPE, SoulSalvationPayload.STREAM_CODEC)
                .playToServer(PoseidonBoostPayload.TYPE, PoseidonBoostPayload.STREAM_CODEC, (_, context) ->
                    context.enqueueWork(() -> {
                        if (context.player() instanceof ServerPlayer player) {
                            if (AresHelmetItem.isEquipped(player)) {
                                AresHelmetItem.activateLaunch(player);
                            }
                            else {
                                PoseidonCrownItem.activateWaterBoost(player);
                            }
                        }
                    })
                )
                .playToServer(HermesJumpPayload.TYPE, HermesJumpPayload.STREAM_CODEC, (_, context) ->
                    context.enqueueWork(() -> {
                        if (context.player() instanceof ServerPlayer player) {
                            HermesSandalsItem.tryActiveAbility(player);
                        }

                    })

                );

    }

}
