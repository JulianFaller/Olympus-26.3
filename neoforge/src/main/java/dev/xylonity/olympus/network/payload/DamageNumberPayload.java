package dev.xylonity.olympus.network.payload;

import dev.xylonity.olympus.Olympus;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.util.ByIdMap;

public record DamageNumberPayload(float amount, boolean incoming, Kind kind) implements CustomPacketPayload {
    public enum Kind { NORMAL, CRITICAL, LIGHTNING, HEAL }

    public DamageNumberPayload(float amount, boolean incoming) {
        this(amount, incoming, Kind.NORMAL);
    }

    public static final Type<DamageNumberPayload> TYPE = new Type<>(Olympus.of("damage_number"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DamageNumberPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, DamageNumberPayload::amount,
            ByteBufCodecs.BOOL, DamageNumberPayload::incoming,
            ByteBufCodecs.idMapper(ByIdMap.continuous(Kind::ordinal, Kind.values(), ByIdMap.OutOfBoundsStrategy.ZERO), Kind::ordinal), DamageNumberPayload::kind, DamageNumberPayload::new);

    @Override
    public Type<DamageNumberPayload> type() {
        return TYPE;
    }
}
