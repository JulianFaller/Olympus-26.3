package dev.xylonity.olympus.network.payload;

import dev.xylonity.olympus.Olympus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

/** Positions to display without locks for this player. An empty list relocks the site. */
public record ChestLocksPayload(String site, List<BlockPos> positions) implements CustomPacketPayload {
    public static final Type<ChestLocksPayload> TYPE = new Type<>(Olympus.of("chest_locks"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ChestLocksPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, ChestLocksPayload::site,
            BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list()), ChestLocksPayload::positions, ChestLocksPayload::new);

    @Override
    public Type<ChestLocksPayload> type() {
        return TYPE;
    }
}
