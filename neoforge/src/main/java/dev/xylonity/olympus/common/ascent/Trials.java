package dev.xylonity.olympus.common.ascent;

import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.common.entity.projectile.SummoningSpearsEntity;
import dev.xylonity.olympus.common.item.ability.BidentMinionAbility;
import dev.xylonity.olympus.registry.OlympusItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.common.util.FakePlayer;

@EventBusSubscriber(modid = Olympus.MOD_ID)
public final class Trials {
    private static boolean available(Pantheon data, God god, int step) {
        return step < god.trials.size() && (step < God.ASCENT || data.unlocked(god))
                && god.trials.get(step).implemented();
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer || !player.isAlive()) return;
        var data = Pantheon.of(player);
        DivineArmor.update(player);
        God god = data.god(player.getUUID());
        if (player.tickCount % 10 == 0) AscentView.sync(player, data, god);
        if (god != God.ARES) Powers.clearRage(player);
        if (god == null) {
            if ((player.tickCount == 10 || player.tickCount % 60 == 0) && !data.choiceOptional(player)) AscentCommands.open(player);
            return;
        }
        var seat = data.seat(god);
        int step = Pantheon.step(seat);
        if (god == God.ZEUS) ZeusTrial.tick(player, seat);
        else if (step >= 15 && step < 18) RegionTrials.tick(player, god, seat);
        if (player.isSpectator()) return;
        if (player.tickCount % 20 == 0 && (seat.contains("pending2") || seat.contains("pending3") || seat.contains("pending4") || seat.contains("pending6")
                || seat.contains("pending7") || seat.contains("pending8") || seat.contains("pending9"))) {
            ChapterRewards.deliver(player);
        }
        Powers.tick(player, god, seat);
        if (!available(data, god, step) || player.tickCount % 10 != 0) return;
        God.Trial trial = god.trials.get(step);
        boolean overworld = player.level().dimension() == Level.OVERWORLD;
        boolean reached = switch (trial.kind()) {
            case "height" -> overworld && player.getY() >= Integer.parseInt(trial.target());
            case "depth" -> overworld && player.getY() <= Integer.parseInt(trial.target());
            case "water" -> overworld && player.isUnderWater() && player.getY() <= 40;
            case "explore" -> {
                var level = player.level();
                var structures = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
                var manager = level.structureManager();
                var pos = player.blockPosition();
                var shipwreck = structures.getValue(BuiltinStructures.SHIPWRECK);
                var beached = structures.getValue(BuiltinStructures.SHIPWRECK_BEACHED);
                yield overworld && ((shipwreck != null && manager.getStructureAt(pos, shipwreck).isValid())
                        || (beached != null && manager.getStructureAt(pos, beached).isValid()));
            }
            case "visit" -> player.level().dimension() == Level.NETHER;
            default -> false;
        };
        if (reached) advance(player, false);
    }

    @SubscribeEvent
    public static void dimensionChanged(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            player.removeData(dev.xylonity.olympus.registry.OlympusAttachments.ASCENT_STATUS);
        }
    }

    @SubscribeEvent
    public static void name(PlayerEvent.NameFormat event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var data = Pantheon.of(player);
        var god = data.god(player.getUUID());
        if (god != null && !data.seat(god).getBooleanOr("hidden", false)) {
            event.setDisplayname(event.getDisplayname().copy().withColor(god.color()));
        }
    }

    @SubscribeEvent
    public static void title(PlayerEvent.TabListNameFormat event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var data = Pantheon.of(player);
        var god = data.god(player.getUUID());
        if (god != null && !data.seat(god).getBooleanOr("hidden", false)) {
            var name = Component.literal(player.getPlainTextName());
            if (Pantheon.ascended(data.seat(god))) name = god.label().copy().append(" · ").append(name);
            event.setDisplayName(name.withColor(god.color()));
        }
    }

    @SubscribeEvent
    public static void craft(PlayerEvent.ItemCraftedEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) count(player, "craft", id(event.getCrafting()));
    }

    private static String id(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void kill(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer fallen) {
            var data = Pantheon.of(fallen);
            if (data.god(fallen.getUUID()) == God.ZEUS && data.seat(God.ZEUS).contains("stormUntil")) {
                ZeusTrial.reset(fallen, data.seat(God.ZEUS));
            } else {
                God god = data.god(fallen.getUUID());
                if (god != null && god != God.ZEUS) RegionTrials.reset(fallen, god, data.seat(god));
            }
        }
        if (!(event.getEntity() instanceof Mob mob) || BidentMinionAbility.isMinion(mob)
                || !(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        var data = Pantheon.of(player);
        var god = data.god(player.getUUID());
        if (god == null) return;
        var seat = data.seat(god);
        int step = Pantheon.step(seat);
        if (mob instanceof Enemy && god == God.ARES) Powers.extendRage(player, seat);
        if (!available(data, god, step)) return;
        var weapon = event.getSource().getWeaponItem();
        switch (god.trials.get(step).kind()) {
            case "kill" -> count(player, "kill", BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString());
            case "melee" -> {
                if (mob instanceof Enemy && event.getSource().getDirectEntity() == player) count(player, "melee", "monster");
            }
            case "spear" -> {
                if (!(mob instanceof Enemy)) return;
                boolean isSpear = (weapon != null && weapon.is(OlympusItems.SPEAR_OF_ARES.get()) && Relics.allowed(player, weapon))
                        || event.getSource().getDirectEntity() instanceof SummoningSpearsEntity;
                if (isSpear) count(player, "spear", "monster");
            }
            case "bident" -> {
                if (mob instanceof Enemy && weapon != null && weapon.is(OlympusItems.HADES_BIDENT.get()) && Relics.allowed(player, weapon)) {
                    count(player, "bident", "monster");
                }
            }
        }
    }

    public static void count(ServerPlayer player, String kind, String target) {
        var data = Pantheon.of(player);
        var god = data.god(player.getUUID());
        if (god == null || player.isSpectator()) return;
        int step = Pantheon.step(data.seat(god));
        if (!available(data, god, step)) return;
        var trial = god.trials.get(step);
        if (trial.kind().equals(kind) && trial.target().equals(target.replaceFirst("^minecraft:", ""))) advance(player, false);
    }

    static void offer(ServerPlayer player, int expectedStep) {
        var data = Pantheon.of(player);
        var god = data.god(player.getUUID());
        if (god == null || player.isSpectator() || !player.isAlive()) return;
        int step = Pantheon.step(data.seat(god));
        if (!available(data, god, step) || step != expectedStep) return;
        var trial = god.trials.get(step);
        var stack = player.getMainHandItem();
        if (!trial.kind().equals("offer")) return;
        if (stack.getCount() < trial.total() || !id(stack).replaceFirst("^minecraft:", "").equals(trial.target())) {
            player.sendSystemMessage(Component.translatable("ascent.hand"));
            return;
        }
        stack.shrink(trial.total());
        advance(player, true);
    }

    public static void advance(ServerPlayer player, boolean finish) {
        advance(player, finish, false);
    }

    static boolean completeAll(ServerPlayer player) {
        var data = Pantheon.of(player);
        var god = data.god(player.getUUID());
        if (god == null) return false;
        int step = Pantheon.step(data.seat(god));
        for (int i = step; i < God.ASCENT; i++) advance(player, true, true);
        return step < God.ASCENT;
    }

    private static void advance(ServerPlayer player, boolean finish, boolean bulk) {
        var data = Pantheon.of(player);
        var god = data.god(player.getUUID());
        if (god == null) return;
        var seat = data.seat(god);
        int step = Pantheon.step(seat);
        if (!available(data, god, step)) return;
        var trial = god.trials.get(step);
        int progress = seat.getIntOr("progress", 0) + 1;
        data.setDirty();
        if (!finish && progress < trial.total()) {
            seat.putInt("progress", progress);
            player.sendSystemMessage(Component.translatable("ascent.progress", progress, trial.total()), true);
            return;
        }
        seat.putInt("progress", 0);
        seat.putInt("step", ++step);
        var level = player.level();
        if (!bulk) level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1);
        if (step % 3 == 0) {
            ChapterRewards.earned(player, god, step / 3);
            player.sendSystemMessage(Component.translatable("ascent.reward", god.reward(step / 3 - 1)));
        }
        if (step == God.ASCENT) {
            level.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("ascent.ascend", player.getName(), god.label()), false);
            level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1, player.getZ(), 120, 1, 2, 1, 0.3);
            level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 2, 1);
            player.refreshDisplayName();
            player.refreshTabListName();
        } else if (!bulk && step < God.STEPS && god.trials.get(step).implemented()) {
            player.sendSystemMessage(Component.translatable("ascent.next", Component.translatable("ascent." + god.id() + "." + step)));
        }
    }
}
