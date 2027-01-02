package dev.xylonity.olympus.network.payload;

import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.common.tartaros.TartarosCycle.Phase;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/** Instance is the game time at the beginning of this cycle, shared by every phase. */
public record TimeEffectPayload(long instance, Identifier effect, Identifier dimension, Vec3 origin,
                                Vec3 direction, long start, long end, Phase phase) implements CustomPacketPayload {
    public static final Type<TimeEffectPayload> TYPE = new Type<>(Olympus.of("time_effect"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TimeEffectPayload> CODEC =
            StreamCodec.ofMember(TimeEffectPayload::write, TimeEffectPayload::new);

    private TimeEffectPayload(RegistryFriendlyByteBuf buffer) {
        this(buffer.readLong(), buffer.readIdentifier(), buffer.readIdentifier(), Vec3.STREAM_CODEC.decode(buffer),
                Vec3.STREAM_CODEC.decode(buffer), buffer.readLong(), buffer.readLong(), buffer.readEnum(Phase.class));
    }

    private void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeLong(instance);
        buffer.writeIdentifier(effect);
        buffer.writeIdentifier(dimension);
        Vec3.STREAM_CODEC.encode(buffer, origin);
        Vec3.STREAM_CODEC.encode(buffer, direction);
        buffer.writeLong(start);
        buffer.writeLong(end);
        buffer.writeEnum(phase);
    }

    @Override
    public Type<TimeEffectPayload> type() {
        return TYPE;
    }
}
