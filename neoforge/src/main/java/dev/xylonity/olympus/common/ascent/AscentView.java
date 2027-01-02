package dev.xylonity.olympus.common.ascent;

import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.common.item.ability.BidentMinionAbility;
import dev.xylonity.olympus.registry.OlympusAttachments;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.neoforged.neoforge.network.PacketDistributor;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

public record AscentView(CompoundTag state) implements CustomPacketPayload {
    public static final Type<AscentView> TYPE = new Type<>(Olympus.of("ascent"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AscentView> CODEC =
            StreamCodec.composite(ByteBufCodecs.COMPOUND_TAG, AscentView::state, AscentView::new);

    // Send a display fingerprint, never the active seal needed to authorize an item.
    public static String fingerprint(String seal) {
        return UUID.nameUUIDFromBytes(seal.getBytes(StandardCharsets.UTF_8)).toString();
    }

    public static CompoundTag roster(Pantheon data, PlayerList players) {
        var roster = new CompoundTag();
        for (God god : God.values()) {
            var seat = data.seat(god);
            if (!seat.contains("owner")) continue;
            var owner = players.getPlayer(UUID.fromString(seat.getStringOr("owner", "")));
            var entry = new CompoundTag();
            entry.putString("name", owner == null ? seat.getStringOr("name", "") : owner.getPlainTextName());
            entry.putBoolean("online", owner != null);
            entry.putInt("step", Pantheon.step(seat));
            entry.putBoolean("unlocked", data.unlocked(god));
            roster.put(god.id(), entry);
        }
        return roster;
    }

    public static int armyCount(ServerPlayer player, CompoundTag seat) {
        if (!seat.contains("army")) return 0;
        var army = seat.getCompoundOrEmpty("army");
        int count = 0;
        boolean changed = false;
        var levels = player.level().getServer().getAllLevels();
        for (String id : java.util.List.copyOf(army.keySet())) {
            UUID uuid = UUID.fromString(id);
            net.minecraft.world.entity.Entity mob = null;
            for (var level : levels) {
                mob = level.getEntity(uuid);
                if (mob != null) break;
            }
            if (mob != null && mob.isAlive() && BidentMinionAbility.isMinion(mob)) {
                count++;
            } else {
                army.remove(id);
                changed = true;
            }
        }
        if (army.isEmpty()) {
            seat.remove("army");
            changed = true;
        }
        if (changed) Pantheon.of(player).setDirty();
        return count;
    }

    static void describe(CompoundTag state, Pantheon data, God god) {
        state.putBoolean("defeated", data.defeated());
        var world = data.afterHours();
        if (world.contains("portal")) state.put("portal", world.getCompoundOrEmpty("portal").copy());
        else if (world.contains("pendingPortal")) state.put("pendingPortal", world.getCompoundOrEmpty("pendingPortal").copy());
        if (god == null) return;
        var seat = data.seat(god);
        int step = Pantheon.step(seat);
        for (int chapter = 6; chapter <= 9; chapter++) {
            state.putBoolean("pending" + chapter, seat.contains("pending" + chapter));
            state.putBoolean("issued" + chapter, seat.getBooleanOr("issued" + chapter, false));
        }
        state.putBoolean("unlocked", data.unlocked(god));
        state.putInt("chapter", Math.min(10, step / 3 + 1));
        state.putInt("completedChapters", step / 3);
        if (step < God.STEPS) state.putString("target", god.trialId(step));
        state.putLong("secondUltimate", seat.getLongOr("secondUltimate", 0));
    }

    static void sync(ServerPlayer player, Pantheon data, God selected) {
        var state = new CompoundTag();
        describe(state, data, selected);
        state.putBoolean("hud", true);
        if (player.getData(OlympusAttachments.HUD_COMBAT_UNTIL) > player.level().getGameTime()) {
            state.putBoolean("combat", true);
        }
        for (God god : God.values()) {
            var seat = data.seat(god);
            if (!seat.contains("owner")) continue;
            state.putString(god.id(), seat.getStringOr("name", ""));
            if (!seat.getBooleanOr("hidden", false)) state.putString("id_" + god.id(), seat.getStringOr("owner", ""));
            for (int i = 0; i < god.relics.size(); i++) {
                String seal = seat.getStringOr("seal" + i, "");
                if (!seal.isEmpty() && Pantheon.step(seat) >= 6 + 3 * i) {
                    state.putString(god.id() + i, fingerprint(seal));
                }
            }
            if (god != selected) continue;
            if (god == God.HADES) {
                state.putInt("army", armyCount(player, seat));
                state.putInt("minions", BidentMinionAbility.activeCount(player));
            }
            state.putString("god", god.name());
            state.putInt("step", Pantheon.step(seat));
            state.putInt("progress", seat.getIntOr("progress", 0));
            state.putBoolean("tracker", seat.getBooleanOr("tracker", true));
            state.putLong("gift", seat.getLongOr("gift", 0));
            state.putLong("ultimate", seat.getLongOr("ultimate", 0));
        }
        if (!state.equals(player.getExistingDataOrNull(OlympusAttachments.ASCENT_STATUS))) {
            player.setData(OlympusAttachments.ASCENT_STATUS, state);
            PacketDistributor.sendToPlayer(player, new AscentView(state));
        }
    }

    @Override
    public Type<AscentView> type() {
        return TYPE;
    }
}
