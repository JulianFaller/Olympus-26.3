package dev.xylonity.olympus.common.item.ability;

import dev.xylonity.olympus.common.event.AbilityTargets;

import dev.xylonity.olympus.registry.OlympusEntities;
import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.config.OlympusConfig;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;
import com.mojang.serialization.Codec;
import org.jspecify.annotations.Nullable;

/** Saved recent kill history and spawn logic for Bident-bound companions. */
public final class BidentMinionAbility {
    private static final String OWNER_TAG = Olympus.MOD_ID + ":bident_owner";
    private static final String MANUAL_ATTACK_TAG = Olympus.MOD_ID + ":bident_manual_attack";
    private static final String COUNTED_TAG = Olympus.MOD_ID + ":bident_slot_counted";
    private static final int OWNER_TARGET_MEMORY_TICKS = 200;
    private static final Codec<Map<String, List<String>>> CODEC = Codec.unboundedMap(
            Codec.STRING, Codec.STRING.listOf());
    private static final SavedDataType<History> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(Olympus.MOD_ID, "bident_mob_history"),
            History::new,
            CODEC.xmap(History::new, History::serialize));

    private BidentMinionAbility() { }

    public static void recordKill(ServerPlayer player, Mob mob) {
        if (mob.getType() == OlympusEntities.KRONOS.get() || mob.getType() == OlympusEntities.MINOTAUR.get() || mob.getType() == OlympusEntities.MEDUSA.get()
                || mob.getType() == OlympusEntities.HYDRA.get() || mob.getType() == OlympusEntities.HOPLITE_CAPTAIN.get()
                || mob.getType() == OlympusEntities.GORGON_SNAKE.get() || isMinion(mob)) return;
        String entityId = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString();
        if (entityId.equals("minecraft:ender_dragon") || entityId.equals("minecraft:warden") || entityId.equals("minecraft:wither")) return;
        History history = get(player.level().getServer());
        List<String> recent = new ArrayList<>(history.recent.getOrDefault(player.getStringUUID(), List.of()));
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString();
        recent.add(id);
        while (recent.size() > 3) recent.removeFirst();
        history.recent.put(player.getStringUUID(), recent);
        history.setCursor(player.getStringUUID(), recent.size() - 1);
        history.setDirty();
    }

    public static int activeCount(ServerPlayer player) {
        return get(player.level().getServer()).activeCount(player.getStringUUID());
    }

    public static Result summon(ServerPlayer player) {
        return summon(player, 0);
    }

    public static Result summon(ServerPlayer player, int formationSlot) {
        MinecraftServer server = player.level().getServer();
        History history = get(server);
        String owner = player.getStringUUID();
        List<String> storedRecent = history.recent.get(owner);
        if (storedRecent == null || storedRecent.isEmpty()) return Result.NO_RECENT_MOBS;
        List<String> recent = new ArrayList<>(storedRecent);

        // Reconcile counted minions against currently loaded entities so unloaded minions cannot softlock summoning
        // and any retired unloaded minions are discarded when their chunks reload.
        List<Mob> loadedCounted = collectLoadedCountedMinions(server, owner, history);
        List<String> loadedIds = new ArrayList<>(loadedCounted.size());
        for (Mob loaded : loadedCounted) {
            loadedIds.add(loaded.getStringUUID());
        }
        history.setActiveIds(owner, loadedIds);
        history.setActiveCount(owner, loadedIds.size());
        history.setDirty();

        int active = loadedIds.size();
        final int maximumMinions = OlympusConfig.INSTANCE.hadesBidentMaximumMinions.get();
        if (active >= maximumMinions) {
            if (formationSlot != 0) return Result.LIMIT_REACHED;
            return recallMinions(player, loadedCounted) ? Result.TELEPORTED : Result.LIMIT_REACHED;
        }

        // Cycle through the last three kills without changing their chronological order.
        int cursor = Math.min(history.cursor(owner, recent.size() - 1), recent.size() - 1);
        for (int offset = 0; offset < recent.size(); offset++) {
            int index = Math.floorMod(cursor - offset, recent.size());
            Identifier id = Identifier.tryParse(recent.get(index));
            if (id == null) continue;
            var type = BuiltInRegistries.ENTITY_TYPE.get(id).map(reference -> reference.value()).orElse(null);
            if (type == null) continue;
            Entity created = type.create(player.level(), EntitySpawnReason.MOB_SUMMONED);
            if (!(created instanceof Mob mob)) continue;
            Vec3 look = player.getLookAngle().multiply(1, 0, 1).normalize().yRot(formationSlot * 2.4F);
            Vec3 pos = player.position().add(look.x * 1.8, 0, look.z * 1.8);
            mob.setPos(pos.x, player.getY(), pos.z);
            mob.setPersistenceRequired();
            mob.getPersistentData().putString(OWNER_TAG, owner);
            mob.getPersistentData().putBoolean(COUNTED_TAG, true);
            boolean friendly = !(mob instanceof Enemy);
            if (friendly) {
                var attackDamage = mob.getAttribute(Attributes.ATTACK_DAMAGE);
                if (attackDamage == null || attackDamage.getValue() <= 0.0) {
                    // Passive creatures without their own attack damage use a fixed two-damage strike.
                    mob.getPersistentData().putBoolean(MANUAL_ATTACK_TAG, true);
                }
            }
            if (!player.level().noCollision(mob)) return Result.SPAWN_BLOCKED;
            history.addActiveId(owner, mob.getStringUUID());
            history.setActiveCount(owner, active + 1);
            if (!player.level().addFreshEntity(mob)) {
                history.removeActiveId(owner, mob.getStringUUID());
                history.setActiveCount(owner, active);
                return Result.SPAWN_BLOCKED;
            }
            history.setCursor(owner, Math.floorMod(index - 1, recent.size()));
            history.setDirty();
            return Result.SUMMONED;
        }
        return Result.SPAWN_BLOCKED;
    }

    public static void bindTemporary(Mob mob, ServerPlayer player, long until) {
        mob.getPersistentData().putString(OWNER_TAG, player.getStringUUID());
        mob.getPersistentData().putBoolean(COUNTED_TAG, false);
        mob.getPersistentData().putLong("olympus:expires", until);
        mob.setPersistenceRequired();
    }

    public static boolean shouldRejectOnJoin(Entity entity) {
        if (!(entity.level() instanceof ServerLevel level)) return false;
        var data = entity.getPersistentData();
        String owner = data.getString(OWNER_TAG).orElse("");
        if (owner.isEmpty()) return false;
        if (!isCountedMinion(entity)) {
            // Previously corrupted stale minions had COUNTED_TAG cleared during EntityJoinLevelEvent
            // without canceling the event. Temporary minions always carry "olympus:expires".
            return !data.contains("olympus:expires");
        }
        History history = get(level.getServer());
        if (isStaleCountedMinion(history, owner, entity.getStringUUID())) {
            data.putBoolean(COUNTED_TAG, false);
            return true;
        }
        return false;
    }

    public static void syncTarget(Mob mob) {
        if (!(mob.level() instanceof ServerLevel level)) return;
        String ownerId = mob.getPersistentData().getString(OWNER_TAG).orElse("");
        if (ownerId.isEmpty()) return;
        ServerPlayer owner = parsePlayer(level.getServer(), ownerId);
        if (owner == null || owner.level() != level) {
            mob.setTarget(null);
            syncBrainTarget(mob, null);
            return;
        }
        LivingEntity target = getOwnerTarget(mob);
        if (target != null) {
            if (mob.getTarget() != target) mob.setTarget(target);
        } else if (mob.getTarget() != null) {
            mob.setTarget(null);
        }
        syncBrainTarget(mob, target);
    }

    public static void tickMinion(Mob mob) {
        if (!(mob.level() instanceof ServerLevel level)) return;
        if (mob.getPersistentData().getLongOr("olympus:expires", Long.MAX_VALUE) <= level.getGameTime()) {
            mob.discard();
            return;
        }
        String ownerId = mob.getPersistentData().getString(OWNER_TAG).orElse("");
        if (ownerId.isEmpty()) return;
        if (isCountedMinion(mob)) {
            History history = get(level.getServer());
            if (isStaleCountedMinion(history, ownerId, mob.getStringUUID())) {
                mob.getPersistentData().putBoolean(COUNTED_TAG, false);
                mob.discard();
                return;
            }
        }
        if (mob.tickCount % 5 == 0) {
            level.sendParticles(
                    ParticleTypes.WITCH,
                    mob.getX(), mob.getY() + mob.getBbHeight() + 0.25, mob.getZ(),
                    2,
                    0.18, 0.04, 0.18,
                    0.01
            );
        }
        ServerPlayer owner = parsePlayer(level.getServer(), ownerId);
        if (owner == null || owner.level() != level) {
            mob.setTarget(null);
            syncBrainTarget(mob, null);
            return;
        }
        LivingEntity target = getOwnerTarget(mob);
        if (target != null) {
            if (mob.getTarget() != target) mob.setTarget(target);
        } else if (mob.getTarget() != null) {
            mob.setTarget(null);
        }
        syncBrainTarget(mob, target);
        if (mob.getPersistentData().getBoolean(MANUAL_ATTACK_TAG).orElse(false)
                && mob.getTarget() != null && mob.getTarget().isAlive()) {
            if (mob.distanceToSqr(mob.getTarget()) > 2.25) {
                if (mob.getNavigation().isDone()) mob.getNavigation().moveTo(mob.getTarget(), 1.15);
            } else {
                mob.getNavigation().stop();
            }
        }
        if (mob.distanceToSqr(owner) > 100.0 && mob.getTarget() == null) {
            mob.getNavigation().moveTo(owner, 1.15);
        } else if (mob.distanceToSqr(owner) < 9.0 && mob.getTarget() == null) {
            mob.getNavigation().stop();
        }
        if (mob.getPersistentData().getBoolean(MANUAL_ATTACK_TAG).orElse(false)
                && mob.getTarget() != null && mob.distanceToSqr(mob.getTarget()) <= 4.0
                && mob.tickCount % 20 == 0) {
            mob.getTarget().hurtServer(level, level.damageSources().mobAttack(mob), OlympusConfig.INSTANCE.hadesBidentManualAttackDamage.get().floatValue());
        }
    }

    private static void syncBrainTarget(Mob mob, @Nullable LivingEntity target) {
        var brain = mob.getBrain();
        brain.eraseMemory(MemoryModuleType.NEAREST_VISIBLE_ATTACKABLE_PLAYER);
        brain.eraseMemory(MemoryModuleType.NEAREST_VISIBLE_ATTACKABLE_PLAYERS);
        brain.eraseMemory(MemoryModuleType.HURT_BY_ENTITY);
        if (target != null) {
            brain.setMemory(MemoryModuleType.ATTACK_TARGET, target);
            brain.setMemory(MemoryModuleType.ANGRY_AT, target.getUUID());
        } else {
            brain.eraseMemory(MemoryModuleType.ATTACK_TARGET);
            brain.eraseMemory(MemoryModuleType.ANGRY_AT);
        }
    }

    private static boolean recallMinions(ServerPlayer player, List<Mob> countedMinions) {
        ServerLevel playerLevel = player.level();
        int index = 0;
        for (Mob mob : countedMinions) {
            if (!mob.isAlive() || !isCountedMinion(mob)) continue;
            double angle = index * (Math.PI * 2.0 / Math.max(1, OlympusConfig.INSTANCE.hadesBidentMaximumMinions.get()));
            double x = player.getX() + Math.cos(angle) * 1.5;
            double z = player.getZ() + Math.sin(angle) * 1.5;
            if (mob.level() == playerLevel) {
                mob.teleportTo(x, player.getY(), z);
                mob.setTarget(null);
                syncBrainTarget(mob, null);
                mob.getNavigation().stop();
            } else {
                mob.setTarget(null);
                syncBrainTarget(mob, null);
                mob.getNavigation().stop();
                mob.teleportTo(playerLevel, x, player.getY(), z, Set.of(), mob.getYRot(), mob.getXRot(), false);
            }
            index++;
        }
        return index > 0;
    }

    public static boolean isMinion(Mob mob) {
        return isMinion((Entity) mob);
    }

    public static boolean isMinion(Entity entity) {
        return entity.getPersistentData().getString(OWNER_TAG).filter(value -> !value.isEmpty()).isPresent();
    }

    private static boolean isCountedMinion(Entity entity) {
        return isMinion(entity) && entity.getPersistentData().getBoolean(COUNTED_TAG).orElse(true);
    }

    public static boolean isAlliedMinion(Entity entity, Entity candidate) {
        String candidateOwnerId = candidate.getPersistentData().getString(OWNER_TAG).orElse("");
        if (candidateOwnerId.isEmpty()) return false;

        UUID entityOwnerUuid = null;
        Player entityOwnerPlayer = null;
        if (entity instanceof Player player) {
            entityOwnerUuid = player.getUUID();
            entityOwnerPlayer = player;
        } else if (entity instanceof OwnableEntity ownable) {
            LivingEntity rootOwner = ownable.getRootOwner();
            if (rootOwner != null) {
                entityOwnerUuid = rootOwner.getUUID();
                if (rootOwner instanceof Player player) {
                    entityOwnerPlayer = player;
                }
            } else if (ownable.getOwnerReference() != null) {
                entityOwnerUuid = ownable.getOwnerReference().getUUID();
            }
        }

        if (entityOwnerUuid != null && entityOwnerUuid.toString().equals(candidateOwnerId)) {
            return true;
        }
        if (entityOwnerPlayer != null && entity.level() instanceof ServerLevel level) {
            ServerPlayer candidateOwner = parsePlayer(level.getServer(), candidateOwnerId);
            if (candidateOwner != null && (entityOwnerPlayer.isAlliedTo(candidateOwner) || !entityOwnerPlayer.canHarmPlayer(candidateOwner))) {
                return true;
            }
        }
        return false;
    }

    public static boolean isAlliedEntity(ServerPlayer player, LivingEntity candidate) {
        if (candidate == player || player.isAlliedTo(candidate) || isAlliedMinion(player, candidate)) {
            return true;
        }
        if (candidate instanceof Player targetPlayer && !player.canHarmPlayer(targetPlayer)) {
            return true;
        }
        if (candidate instanceof OwnableEntity ownable) {
            LivingEntity petOwner = ownable.getRootOwner();
            if (petOwner != null) {
                if (petOwner == player || player.isAlliedTo(petOwner)) {
                    return true;
                }
                if (petOwner instanceof Player petOwnerPlayer && !player.canHarmPlayer(petOwnerPlayer)) {
                    return true;
                }
            } else if (ownable.getOwnerReference() != null && player.getUUID().equals(ownable.getOwnerReference().getUUID())) {
                return true;
            }
        }
        return false;
    }

    public static void onMinionRemoved(Entity entity) {
        Entity.RemovalReason reason = entity.getRemovalReason();
        if (reason != Entity.RemovalReason.KILLED && reason != Entity.RemovalReason.DISCARDED) return;
        String owner = entity.getPersistentData().getString(OWNER_TAG).orElse("");
        if (owner.isEmpty() || !(entity.level() instanceof ServerLevel level)) return;
        if (!entity.getPersistentData().getBoolean(COUNTED_TAG).orElse(true)) return;
        entity.getPersistentData().putBoolean(COUNTED_TAG, false);
        History history = get(level.getServer());
        history.removeActiveId(owner, entity.getStringUUID());
        history.setActiveCount(owner, Math.max(0, history.activeCount(owner) - 1));
        history.setDirty();
    }

    public static void resetWhenDropped(ServerPlayer player) {
        String owner = player.getStringUUID();
        History history = get(player.level().getServer());
        history.recent.remove(owner);
        history.setCursor(owner, 0);
        history.setActiveCount(owner, 0);
        history.setActiveIds(owner, List.of());
        history.setDirty();

        List<Mob> ownedMinions = new ArrayList<>();
        for (ServerLevel level : player.level().getServer().getAllLevels()) {
            for (Entity entity : level.getEntities().getAll()) {
                if (entity instanceof Mob mob
                        && isCountedMinion(mob)
                        && owner.equals(mob.getPersistentData().getString(OWNER_TAG).orElse(""))) {
                    ownedMinions.add(mob);
                }
            }
        }
        for (Mob mob : ownedMinions) {
            if (mob.level() instanceof ServerLevel level && mob.isAlive()) mob.kill(level);
        }
    }

    public static @Nullable LivingEntity getOwnerTarget(Mob mob) {
        if (!(mob.level() instanceof ServerLevel level)) return null;
        String ownerId = mob.getPersistentData().getString(OWNER_TAG).orElse("");
        if (ownerId.isEmpty()) return null;
        ServerPlayer owner = parsePlayer(level.getServer(), ownerId);
        if (owner == null || owner.level() != level) return null;
        var attacked = owner.getLastHurtMob();
        int attackedAge = owner.tickCount - owner.getLastHurtMobTimestamp();
        if (attacked != null && attackedAge >= 0 && attackedAge <= OWNER_TARGET_MEMORY_TICKS
                && isValidMinionTarget(mob, owner, attacked)) {
            return attacked;
        }
        var attacker = owner.getLastHurtByMob();
        int attackerAge = owner.tickCount - owner.getLastHurtByMobTimestamp();
        if (attacker != null && attackerAge >= 0 && attackerAge <= OWNER_TARGET_MEMORY_TICKS
                && isValidMinionTarget(mob, owner, attacker)) {
            return attacker;
        }
        return null;
    }

    private static boolean isValidMinionTarget(Mob mob, ServerPlayer owner, @Nullable LivingEntity candidate) {
        if (candidate == null || !candidate.isAlive() || candidate == owner || candidate.level() != owner.level()) {
            return false;
        }
        if (candidate.isSpectator() || (candidate instanceof Player player && player.isCreative())) {
            return false;
        }
        var config = OlympusConfig.INSTANCE;
        return AbilityTargets.allowed(owner, candidate, isCountedMinion(mob) ? config.bidentFriendlyFire : config.armyFriendlyFire);
    }

    private static List<Mob> collectLoadedCountedMinions(MinecraftServer server, String owner, History history) {
        List<Mob> loaded = new ArrayList<>();
        List<Mob> stale = new ArrayList<>();
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getEntities().getAll()) {
                if (!(entity instanceof Mob mob) || !mob.isAlive() || !isCountedMinion(mob)) continue;
                if (!owner.equals(mob.getPersistentData().getString(OWNER_TAG).orElse(""))) continue;
                if (isStaleCountedMinion(history, owner, mob.getStringUUID())) {
                    stale.add(mob);
                } else {
                    loaded.add(mob);
                }
            }
        }
        for (Mob mob : stale) {
            mob.getPersistentData().putBoolean(COUNTED_TAG, false);
            mob.discard();
        }
        return loaded;
    }

    private static boolean isStaleCountedMinion(History history, String owner, String minionUuid) {
        if (history.hasActiveIdsKey(owner)) {
            return !history.isActiveId(owner, minionUuid);
        }
        return history.activeCount(owner) <= 0;
    }

    private static @Nullable ServerPlayer parsePlayer(MinecraftServer server, String uuidString) {
        try {
            return server.getPlayerList().getPlayer(UUID.fromString(uuidString));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static History get(MinecraftServer server) {
        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        return overworld.getDataStorage().computeIfAbsent(TYPE);
    }

    public enum Result { SUMMONED, TELEPORTED, NO_RECENT_MOBS, LIMIT_REACHED, SPAWN_BLOCKED }

    private static final class History extends SavedData {
        private final Map<String, List<String>> recent = new HashMap<>();
        private History() { }
        private History(Map<String, List<String>> data) { recent.putAll(data); }
        private Map<String, List<String>> serialize() { return new HashMap<>(recent); }
        private int activeCount(String owner) {
            try {
                return Integer.parseInt(recent.getOrDefault("active:" + owner, List.of("0")).getFirst());
            } catch (NumberFormatException ignored) {
                return 0;
            }
        }
        private void setActiveCount(String owner, int count) {
            recent.put("active:" + owner, List.of(Integer.toString(count)));
        }
        private boolean hasActiveIdsKey(String owner) {
            return recent.containsKey("active_ids:" + owner);
        }
        private boolean isActiveId(String owner, String minionUuid) {
            List<String> ids = recent.get("active_ids:" + owner);
            return ids != null && ids.contains(minionUuid);
        }
        private void setActiveIds(String owner, List<String> ids) {
            recent.put("active_ids:" + owner, new ArrayList<>(ids));
        }
        private void addActiveId(String owner, String minionUuid) {
            List<String> ids = new ArrayList<>(recent.getOrDefault("active_ids:" + owner, List.of()));
            if (!ids.contains(minionUuid)) {
                ids.add(minionUuid);
            }
            recent.put("active_ids:" + owner, ids);
        }
        private void removeActiveId(String owner, String minionUuid) {
            List<String> existing = recent.get("active_ids:" + owner);
            if (existing == null || existing.isEmpty()) return;
            List<String> ids = new ArrayList<>(existing);
            ids.remove(minionUuid);
            recent.put("active_ids:" + owner, ids);
        }
        private int cursor(String owner, int fallback) {
            try {
                return Integer.parseInt(recent.getOrDefault("cursor:" + owner, List.of(Integer.toString(fallback))).getFirst());
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        private void setCursor(String owner, int index) {
            recent.put("cursor:" + owner, List.of(Integer.toString(index)));
        }
    }
}
