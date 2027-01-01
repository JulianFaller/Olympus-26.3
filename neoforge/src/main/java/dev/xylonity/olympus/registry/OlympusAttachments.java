package dev.xylonity.olympus.registry;

import com.mojang.serialization.Codec;
import dev.xylonity.olympus.Olympus;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class OlympusAttachments {

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Olympus.MOD_ID);

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<CompoundTag>> DISCOVERIES =
            ATTACHMENTS.register("discoveries", () -> AttachmentType.builder(() -> new CompoundTag())
                    .serialize(CompoundTag.CODEC.fieldOf("sites"), sites -> !sites.isEmpty()).copyOnDeath().build());

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<CompoundTag>> LANDMARK_REWARDS =
            ATTACHMENTS.register("landmark_rewards", () -> AttachmentType.builder(() -> new CompoundTag())
                    .serialize(CompoundTag.CODEC.fieldOf("rewards"), rewards -> !rewards.isEmpty()).copyOnDeath().build());

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> HUD_COMBAT_UNTIL =
            ATTACHMENTS.register("hud_combat_until", () -> AttachmentType.builder(() -> 0L).build());

    // Last private HUD snapshot. The server sends it only to the owning player.
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<CompoundTag>> ASCENT_STATUS =
            ATTACHMENTS.register("ascent_status", () -> AttachmentType.builder(() -> new CompoundTag()).build());

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> EAGLE_EYE_UNTIL =
            ATTACHMENTS.register("eagle_eye_until", () -> AttachmentType.builder(() -> 0L)
                    .sync(ByteBufCodecs.VAR_LONG).build());

    // The passive ability recharges per player without preventing normal shield use.
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> AEGIS_READY_AT =
            ATTACHMENTS.register("aegis_ready_at", () -> AttachmentType.builder(() -> 0L).build());

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> PETRIFIED =
            ATTACHMENTS.register("petrified", () -> AttachmentType.builder(() -> false)
                    .sync(ByteBufCodecs.BOOL).build());

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> HADES_INVISIBLE =
            ATTACHMENTS.register("hades_invisible", () -> AttachmentType.builder(() -> false)
                    .sync(ByteBufCodecs.BOOL).build());

    // Transient. Only transitions between gliding and powered flight need a network update.
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> ICARUS_THRUST =
            ATTACHMENTS.register("icarus_thrust", () -> AttachmentType.builder(() -> false)
                    .sync(ByteBufCodecs.BOOL).build());

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> ARTEMIS_ARROW = ATTACHMENTS.register(
            "artemis_arrow",
            () -> AttachmentType.builder(() -> false)
                    .serialize(Codec.BOOL.fieldOf("value"), Boolean::booleanValue)
                    .sync(ByteBufCodecs.BOOL)
                    .build()
    );

}
