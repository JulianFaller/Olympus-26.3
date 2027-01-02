package dev.xylonity.olympus.common.ascent;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.xylonity.olympus.registry.OlympusAttachments;
import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.common.event.DungeonReset;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.UuidArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

@EventBusSubscriber(modid = Olympus.MOD_ID)
public final class AscentCommands {
    static int open(ServerPlayer player) {
        return open(player, 0);
    }

    private static int open(ServerPlayer player, int preview) {
        var data = Pantheon.of(player);
        var state = new CompoundTag();
        if (preview > 0) state.putInt("preview", preview);
        state.put("returns", dev.xylonity.olympus.common.event.BossReturns.journal(player));
        state.put("roster", AscentView.roster(data, player.level().getServer().getPlayerList()));
        var god = data.god(player.getUUID());
        AscentView.describe(state, data, god);
        state.putBoolean("full", data.full());
        state.putBoolean("optional", data.choiceOptional(player));
        if (god != null) {
            var seat = data.seat(god);
            state.putString("god", god.name());
            int step = Pantheon.step(seat);
            state.putInt("step", step);
            if (step < God.STEPS && god.trials.get(step).total() > 1) state.putInt("progress", seat.getIntOr("progress", 0));
            state.putBoolean("tracker", seat.getBooleanOr("tracker", true));
            state.putBoolean("hidden", seat.getBooleanOr("hidden", false));
            state.putLong("kronosDays", Kronos.remainingDays(player.level()));
        }
        PacketDistributor.sendToPlayer(player, new AscentView(state));
        return 1;
    }

    private static int claim(net.minecraft.commands.CommandSourceStack source, ServerPlayer player, God god) {
        boolean success = Pantheon.of(player).claim(god, player.getUUID(), player.getPlainTextName());
        if (!success) {
            source.sendFailure(Component.translatable("ascent.taken"));
            if (source.getEntity() == player) open(player);
            return 0;
        }
        player.refreshDisplayName();
        player.refreshTabListName();
        open(player);
        for (var online : player.level().getServer().getPlayerList().getPlayers()) {
            if (!Pantheon.of(online).choiceOptional(online) && Pantheon.of(online).god(online.getUUID()) == null) open(online);
        }
        return 1;
    }

    private static int completeAll(net.minecraft.commands.CommandSourceStack source, java.util.Collection<ServerPlayer> players) {
        int completed = 0;
        for (var player : players) {
            if (!Trials.completeAll(player)) continue;
            completed++;
            source.sendSuccess(() -> Component.translatable("ascent.quest.completed", player.getName()), true);
            open(player);
        }
        if (completed == 0) source.sendFailure(Component.translatable("ascent.quest.none"));
        return completed;
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        var root = literal("olympus").executes(c -> open(c.getSource().getPlayerOrException()));
        var choose = literal("choose");
        var admin = literal("god").requires(Commands.hasPermission(Commands.LEVEL_ADMINS));
        var release = literal("release");
        var assign = argument("player", EntityArgument.player());
        for (God god : God.values()) {
            choose.then(literal(god.id()).executes(c -> claim(c.getSource(), c.getSource().getPlayerOrException(), god)));
            assign.then(literal(god.id()).executes(c -> claim(c.getSource(), EntityArgument.getPlayer(c, "player"), god)));
            release.then(literal(god.id()).executes(c -> {
                var server = c.getSource().getServer();
                var data = Pantheon.get(server);
                for (var player : server.getPlayerList().getPlayers()) {
                    if (data.god(player.getUUID()) != god) continue;
                    data.release(god);
                    player.refreshDisplayName();
                    player.refreshTabListName();
                    return open(player);
                }
                data.release(god);
                return 1;
            }));
        }
        admin.then(release).then(literal("assign").then(assign));
        admin.then(literal("list").executes(c -> {
            var data = Pantheon.get(c.getSource().getServer());
            for (God god : God.values()) c.getSource().sendSuccess(() -> god.label().copy().append(" · " + data.seat(god).getStringOr("name", "—")), false);
            return 1;
        }));
        admin.then(literal("reset").then(argument("player", EntityArgument.player()).executes(c -> {
            var player = EntityArgument.getPlayer(c, "player");
            var data = Pantheon.of(player);
            var god = data.god(player.getUUID());
            if (god == null) return 0;
            data.release(god);
            player.refreshDisplayName();
            player.refreshTabListName();
            return open(player);
        })));
        var quest = literal("quest").requires(Commands.hasPermission(Commands.LEVEL_ADMINS));
        // Explicit preview only. Never mint rewards or promote a player past a missing trial.
        quest.then(literal("preview").then(argument("chapter", IntegerArgumentType.integer(6, 10)).executes(c -> {
            var player = c.getSource().getPlayerOrException();
            var data = Pantheon.of(player);
            var god = data.god(player.getUUID());
            if (god == null || !data.unlocked(god)) return 0;
            return open(player, IntegerArgumentType.getInteger(c, "chapter"));
        })));
        for (String action : new String[]{"reset", "complete"}) {
            quest.then(literal(action).then(argument("player", EntityArgument.player()).executes(c -> {
                var player = EntityArgument.getPlayer(c, "player");
                var data = Pantheon.of(player);
                var god = data.god(player.getUUID());
                if (god == null) return 0;
                if (action.equals("reset")) {
                    data.reset(god);
                    player.refreshDisplayName();
                    player.refreshTabListName();
                }
                else Trials.advance(player, true);
                return open(player);
            })));
        }
        quest.then(literal("completeall")
                .executes(c -> completeAll(c.getSource(), java.util.List.of(c.getSource().getPlayerOrException())))
                .then(argument("players", EntityArgument.players())
                        .executes(c -> completeAll(c.getSource(), EntityArgument.getPlayers(c, "players")))));
        root.then(admin).then(quest).then(choose);
        root.then(literal("dungeon").requires(Commands.hasPermission(Commands.LEVEL_ADMINS))
                .then(literal("reset").executes(c -> DungeonReset.preview(c.getSource()))
                        .then(literal("confirm").executes(c -> DungeonReset.confirm(c.getSource())))
                        .then(literal("cancel").executes(c -> DungeonReset.cancel(c.getSource())))));
        root.then(literal("offer").then(argument("step", IntegerArgumentType.integer(0, God.STEPS - 1)).executes(c -> {
            var player = c.getSource().getPlayerOrException();
            Trials.offer(player, IntegerArgumentType.getInteger(c, "step"));
            return open(player);
        })));
        root.then(literal("forget").then(argument("site", StringArgumentType.greedyString()).executes(c -> {
            var player = c.getSource().getPlayerOrException();
            String site = StringArgumentType.getString(c, "site");
            var seen = player.getData(OlympusAttachments.DISCOVERIES);
            if (!seen.contains(site)) return 0;
            seen.remove(site);
            return 1;
        })));
        root.then(literal("recall").then(argument("slot", IntegerArgumentType.integer(1, 8)).executes(c -> {
            var player = c.getSource().getPlayerOrException();
            var god = Pantheon.of(player).god(player.getUUID());
            if (god == null || !player.isAlive() || player.isSpectator() || !player.getMainHandItem().is(net.minecraft.world.item.Items.LODESTONE)) {
                player.sendSystemMessage(Component.translatable("ascent.altar"));
                return 0;
            }
            int index = IntegerArgumentType.getInteger(c, "slot") - 1;
            if (index >= 4) return DivineArmor.recall(player, god, index + 2);
            if (index >= god.relics.size()) {
                player.sendSystemMessage(Component.translatable("ascent.recall_limit", god.relics.size()));
                return 0;
            }
            int result = Relics.recall(player, god, index);
            if (result == 1) player.sendSystemMessage(Component.translatable("ascent.recalled", god.reward(index + 1)));
            return result;
        })));
        root.then(literal("kronos")
                .then(literal("summon").requires(Commands.hasPermission(Commands.LEVEL_ADMINS))
                        .executes(c -> Kronos.summonDirect(c.getSource(), c.getSource().getPlayerOrException()))
                        .then(argument("player", EntityArgument.player())
                                .executes(c -> Kronos.summonDirect(c.getSource(), EntityArgument.getPlayer(c, "player")))))
                .executes(c -> Kronos.summon(c.getSource().getPlayerOrException(), false))
                .then(literal("confirm").then(argument("invitation", UuidArgument.uuid()).executes(c ->
                        KronosInvitation.reply(c.getSource().getPlayerOrException(), UuidArgument.getUuid(c, "invitation"), true))))
                .then(literal("cancel").then(argument("invitation", UuidArgument.uuid()).executes(c ->
                        KronosInvitation.reply(c.getSource().getPlayerOrException(), UuidArgument.getUuid(c, "invitation"), false)))));
        for (String action : new String[]{"gift", "ultimate", "aura", "tracker"}) {
            root.then(literal(action).executes(c -> {
                var player = c.getSource().getPlayerOrException();
                var data = Pantheon.of(player);
                var god = data.god(player.getUUID());
                if (god == null || !player.isAlive() || player.isSpectator()) return 0;
                var seat = data.seat(god);
                if (action.equals("tracker")) {
                    seat.putBoolean("tracker", !seat.getBooleanOr("tracker", true));
                    data.setDirty();
                    return open(player);
                }
                if (action.equals("aura")) {
                    seat.putBoolean("hidden", !seat.getBooleanOr("hidden", false));
                    data.setDirty();
                    player.refreshDisplayName();
                    player.refreshTabListName();
                    return open(player);
                }
                return Powers.cast(player, god, action.equals("ultimate"));
            }));
        }
        event.getDispatcher().register(root);
    }
}
