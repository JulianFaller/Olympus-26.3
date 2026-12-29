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
    final java.util.List<Tsunami> waves = new java.util.ArrayList<>();
    // Confirmations are deliberately short lived and never survive a world reload.
    record Warning(int count, long expires) {}
    final java.util.Map<UUID, Warning> warnings = new java.util.HashMap<>();

    public Pantheon(CompoundTag root) {
        this.root = root;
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
        seat.putString("owner", id.toString());
        seat.putString("name", name);
        root.put(god.id(), seat);
        setDirty();
        return true;
    }

    public void release(God god) {
        warnings.clear();
        if (god == God.POSEIDON) waves.clear();
        root.remove(god.id());
        setDirty();
    }

    public boolean full() {
        for (God god : God.values()) if (!root.contains(god.id())) return false;
        return true;
    }

    public static int step(CompoundTag seat) {
        return seat.getIntOr("step", 0);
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
