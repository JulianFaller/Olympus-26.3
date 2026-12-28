package dev.xylonity.olympus.network.payload;

import dev.xylonity.olympus.Olympus;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

/** One cast, with the same wave front on the server and every observing client. */
public record TsunamiPayload(Vec3 origin, Vec3 forward, double range) implements CustomPacketPayload {
    public static final Type<TsunamiPayload> TYPE = new Type<>(Olympus.of("tsunami"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TsunamiPayload> CODEC = StreamCodec.composite(
            Vec3.STREAM_CODEC, TsunamiPayload::origin, Vec3.STREAM_CODEC, TsunamiPayload::forward,
            ByteBufCodecs.DOUBLE, TsunamiPayload::range, TsunamiPayload::new);

    @Override
    public Type<TsunamiPayload> type() {
        return TYPE;
    }

    public Vec3 side() {
        return new Vec3(forward.z, 0, -forward.x);
    }

    public double distance(double ticks) {
        return Math.min(range, ticks * 0.5);
    }

    public double halfWidth(double distance) {
        return Math.min(5, 1.25 + 0.38 * distance);
    }

    public double height(double distance) {
        return Math.min(3.6, 0.8 + distance * 0.65);
    }
}
