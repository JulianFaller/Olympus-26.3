package dev.xylonity.olympus.common.ascent;

import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.config.OlympusConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/** Server-thread only. An invitation is deliberately transient and cannot be replayed. */
@EventBusSubscriber(modid = Olympus.MOD_ID)
public final class KronosInvitation {
    final UUID id = UUID.randomUUID();
    private final ServerLevel level;
    private final UUID caller;
    private final Vec3 site;
    private final long expires;
    private final Supplier<List<ServerPlayer>> online;
    private final Set<UUID> notified = new HashSet<>();
    private final Set<UUID> ready = new HashSet<>();

    private KronosInvitation(ServerPlayer player, Supplier<List<ServerPlayer>> online) {
        this.online = online;
        level = player.level();
        caller = player.getUUID();
        site = player.position().add(Vec3.directionFromRotation(0, player.getYRot()).scale(6));
        expires = level.getGameTime() + 20L * OlympusConfig.INSTANCE.kronosInvitationSeconds.get();
        ready.add(caller);
    }

    private boolean nearby(ServerPlayer player) {
        int radius = OlympusConfig.INSTANCE.kronosInvitationRadius.get();
        return player.level() == level && player.isAlive() && !player.isRemoved() && player.distanceToSqr(site) <= radius * radius;
    }

    private String location() {
        return level.dimension().identifier() + " " + BlockPos.containing(site).toShortString();
    }

    private void send(ServerPlayer recipient, ServerPlayer owner) {
        var message = Component.translatable("ascent.invite", owner.getName(), location(),
                OlympusConfig.INSTANCE.kronosInvitationRadius.get(), seconds());
        message.append(Component.translatable("ascent.invite.yes").withStyle(style -> style.withColor(ChatFormatting.GREEN)
                .withClickEvent(new ClickEvent.RunCommand("/olympus kronos confirm " + id))));
        message.append(Component.translatable("ascent.invite.no").withStyle(style -> style.withColor(ChatFormatting.RED)
                .withClickEvent(new ClickEvent.RunCommand("/olympus kronos cancel " + id))));
        recipient.sendSystemMessage(message);
    }

    private long seconds() {
        return Math.ceilDiv(expires - level.getGameTime(), 20);
    }

    public static UUID pending(Pantheon data) {
        return data.invitation == null ? null : data.invitation.id;
    }

    public static int open(ServerPlayer player, Supplier<List<ServerPlayer>> online) {
        var data = Pantheon.of(player);
        if (data.invitation != null || !Kronos.canCall(player)) return 0;
        var invite = new KronosInvitation(player, online);
        if (Kronos.prepare(player, invite.site, player::sendSystemMessage) == null) return 0;
        data.invitation = invite;
        return invite.update(data);
    }

    public static int reply(ServerPlayer player, UUID id, boolean confirm) {
        var data = Pantheon.of(player);
        var invite = data.invitation;
        if (invite == null || !invite.id.equals(id) || player.isSpectator() || !invite.notified.contains(player.getUUID())) return 0;
        if (!confirm || invite.seconds() <= 0) {
            invite.close(data);
            return 0;
        }
        if (!invite.nearby(player)) {
            player.sendSystemMessage(Component.translatable("ascent.invite.far", invite.location()));
            return 0;
        }
        if (!invite.ready.add(player.getUUID())) return 0;
        return invite.update(data);
    }

    private void close(Pantheon data) {
        data.invitation = null;
        level.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("ascent.invite.closed"), false);
    }

    int update(Pantheon data) {
        if (data.invitation != this) return 0;
        var players = online.get().stream().filter(p -> !p.isSpectator() && !p.isRemoved()).toList();
        var owner = players.stream().filter(p -> caller.equals(p.getUUID())).findFirst().orElse(null);
        if (owner == null || owner.level() != level || seconds() <= 0 || !Kronos.canCall(owner)) {
            close(data);
            return 0;
        }
        // Re-evaluate the live roster, including arrivals and departures, immediately before committing.
        Set<UUID> present = new HashSet<>();
        for (var player : players) if (nearby(player)) present.add(player.getUUID());
        ready.retainAll(present);
        if (ready.size() == players.size()) {
            data.invitation = null;
            return Kronos.spawn(owner, site, players, false, owner::sendSystemMessage);
        }
        notified.removeIf(id -> players.stream().noneMatch(player -> id.equals(player.getUUID())));
        var counts = Component.translatable("ascent.invite.wait", ready.size(), players.size() - ready.size(), seconds());
        for (var player : players) {
            if (notified.add(player.getUUID())) {
                // A mandatory choice screen may already be open when the call arrives.
                if (data.god(player.getUUID()) == null && !data.full()) AscentCommands.open(player);
                send(player, owner);
            }
            if (nearby(player)) player.sendOverlayMessage(counts);
        }
        return 0;
    }

    public static void refresh(Pantheon data) {
        if (data.invitation != null) data.invitation.update(data);
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 20 == 0) refresh(Pantheon.get(event.getServer()));
    }
}
