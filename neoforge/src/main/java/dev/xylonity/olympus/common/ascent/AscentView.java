package dev.xylonity.olympus.common.ascent;

import dev.xylonity.olympus.Olympus;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record AscentView(CompoundTag state) implements CustomPacketPayload {
    public static final Type<AscentView> TYPE = new Type<>(Olympus.of("ascent"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AscentView> CODEC =
            StreamCodec.composite(ByteBufCodecs.COMPOUND_TAG, AscentView::state, AscentView::new);

    @Override
    public Type<AscentView> type() {
        return TYPE;
    }
}
