package dev.xylonity.olympus.common.ascent;

import dev.xylonity.olympus.Olympus;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import java.util.UUID;

/** Owned by the server thread. All dimensions share one roster. */
public final class Pantheon extends SavedData {
    public static final SavedDataType<Pantheon> TYPE = new SavedDataType<>(Olympus.of("pantheon"),
            () -> new Pantheon(new CompoundTag()), CompoundTag.CODEC.xmap(Pantheon::new, data -> data.root.copy()));
    private final CompoundTag root;
    final TideChase chase = new TideChase();
    final TideVolley volley = new TideVolley();
    final OutpostRaid raid = new OutpostRaid();
    final PrisonEscort prison = new PrisonEscort();
    final java.util.List<Tsunami> waves = new java.util.ArrayList<>();
    // Confirmations are deliberately short lived and never survive a world reload.
    KronosInvitation invitation;
    final java.util.Set<UUID> clockViewers = new java.util.HashSet<>();

    public Pantheon(CompoundTag root) {
        this.root = root;
        if (!root.contains("afterHours")) {
            var state = new CompoundTag();
            state.putInt("version", 1);
            var old = root.getCompoundOrEmpty("finale");
            boolean won = old.getLongOr("nextSummon", 0) > 0 || old.getLongOr("won", 0) > 0;
            state.putBoolean("kronosDefeated", won);
            state.putBoolean("legacyPortal", won);
            state.putBoolean("typhonDefeated", false);
            for (God god : God.values()) {
                var place = seat(god);
                if (!place.contains("owner")) continue;
                place.putString("assignment", UUID.randomUUID().toString());
                // Earlier versions awarded completed chapters at advancement time.
                for (int chapter = 1; chapter <= Math.min(5, step(place) / 3); chapter++) {
                    place.putBoolean("issued" + chapter, true);
                }
            }
            root.put("afterHours", state);
            setDirty();
        }
    }

    public CompoundTag afterHours() {
        return root.getCompoundOrEmpty("afterHours");
    }

    public boolean defeated() {
        return afterHours().getBooleanOr("kronosDefeated", false);
    }

    public boolean unlocked(God god) {
        return defeated() && ascended(seat(god));
    }

    public static boolean ascended(CompoundTag seat) {
        return step(seat) >= God.ASCENT;
    }

    public static boolean complete(CompoundTag seat) {
        return step(seat) == God.STEPS;
    }

    public static Pantheon get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public static Pantheon of(ServerPlayer player) {
        return get(player.level().getServer());
    }

    public CompoundTag seat(God god) {
        return root.getCompoundOrEmpty(god.id());
    }

    public God god(UUID id) {
        for (God god : God.values()) {
            if (id.toString().equals(seat(god).getStringOr("owner", ""))) return god;
        }
        return null;
    }

    public boolean claim(God god, UUID id, String name) {
        if (root.contains(god.id()) || god(id) != null) return false;
        CompoundTag seat = new CompoundTag();
        seat.putString("assignment", UUID.randomUUID().toString());
        seat.putString("owner", id.toString());
        seat.putString("name", name);
        root.put(god.id(), seat);
        setDirty();
        return true;
    }

    public void release(God god) {
        if (god == God.POSEIDON) waves.clear();
        if (god == God.POSEIDON) {
            volley.clear();
            chase.clear();
        }
        if (god == God.ARES) raid.clear();
        if (god == God.HADES) prison.clear(seat(god));
        root.remove(god.id());
        setDirty();
    }

    public boolean choiceOptional(ServerPlayer player) {
        return Relics.creativeAccess(player) || player.isSpectator() || full() || defeated()
                || invitation != null || finale().contains("active");
    }

    public boolean full() {
        for (God god : God.values()) if (!root.contains(god.id())) return false;
        return true;
    }

    public static int step(CompoundTag seat) {
        return Math.clamp(seat.getIntOr("step", 0), 0, God.STEPS);
    }

    public void reset(God god) {
        var seat = seat(god);
        String owner = seat.getStringOr("owner", "");
        if (owner.isEmpty()) return;
        var id = UUID.fromString(owner);
        release(god);
        claim(god, id, seat.getStringOr("name", ""));
    }

    public CompoundTag finale() {
        if (!root.contains("finale")) root.put("finale", new CompoundTag());
        return root.getCompoundOrEmpty("finale");
    }
}
