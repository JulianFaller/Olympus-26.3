package dev.xylonity.olympus.common.event;

import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.common.entity.HopliteCaptainEntity;
import dev.xylonity.olympus.common.entity.HydraEntity;
import dev.xylonity.olympus.common.entity.MedusaEntity;
import dev.xylonity.olympus.common.entity.MinotaurEntity;
import dev.xylonity.olympus.registry.OlympusMobEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

@EventBusSubscriber(modid = Olympus.MOD_ID)
public final class BossArenas {
    private static final String MIN = "olympus:arena_min";
    private static final String MAX = "olympus:arena_max";
    private static final String LAST = "olympus:arena_last";
    private static final String WARNING = "olympus:arena_warning";
    private static final String STUCK = "olympus:arena_stuck";

    private static boolean arenaMob(Mob mob) {
        return mob.getSpawnType() == EntitySpawnReason.STRUCTURE
                || (mob instanceof HopliteCaptainEntity && mob.getPersistentData().contains(DungeonLoot.SPAWNER));
    }

    static String structure(Mob mob) {
        return switch (mob) {
            case MedusaEntity ignored -> "gorgon_temple";
            case HydraEntity ignored -> "hydra_lair";
            case MinotaurEntity ignored -> "minotaur_labyrinth";
            case HopliteCaptainEntity ignored -> "spartan_barracks";
            default -> null;
        };
    }

    private static BoundingBox arena(Mob mob, ServerLevel level, String structure) {
        var data = mob.getPersistentData();
        if (!data.contains(MIN)) {
            // Resolve structure references on the server thread, never during template placement.
            var type = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getValue(Olympus.of(structure));
            var pos = mob.blockPosition();
            var start = type == null ? null : level.structureManager().getStructureAt(pos, type);
            var box = start != null && start.isValid() ? start.getPieces().getFirst().getBoundingBox()
                    : new BoundingBox(pos).inflatedBy(12, 6, 12);
            data.putLong(MIN, BlockPos.asLong(box.minX(), box.minY(), box.minZ()));
            data.putLong(MAX, BlockPos.asLong(box.maxX(), box.maxY(), box.maxZ()));
            mob.setHomeTo(pos, Math.max(box.getXSpan(), box.getZSpan()) / 2);
            return box;
        }
        return BoundingBox.fromCorners(BlockPos.of(data.getLongOr(MIN, 0)), BlockPos.of(data.getLongOr(MAX, 0)));
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void warn(LivingChangeTargetEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof Mob mob) || !arenaMob(mob)
                || !(event.getNewAboutToBeSetTarget() instanceof ServerPlayer player)) return;
        String structure = structure(mob);
        if (structure == null) return;
        if (!arena(mob, player.level(), structure).isInside(player.blockPosition())) {
            event.setCanceled(true);
            return;
        }
        long now = player.level().getGameTime();
        var data = mob.getPersistentData();
        long ready = data.getLongOr(WARNING, Long.MIN_VALUE);
        if (ready < now - 200) {
            ready = now + 60;
            data.putLong(WARNING, ready);
            for (var nearby : player.level().players()) {
                if (!nearby.isSpectator() && (nearby == player || nearby.distanceToSqr(mob) <= 1600)) {
                    nearby.sendSystemMessage(Component.translatable("olympus.arena.warning", mob.getDisplayName()), true);
                }
            }
        }
        if (now < ready) event.setCanceled(true);
        else data.putLong(WARNING, now);
    }

    @SubscribeEvent
    public static void tick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel level)
                || !mob.isAlive() || !arenaMob(mob)) return;
        String structure = structure(mob);
        if (structure == null) return;
        var data = mob.getPersistentData();
        var box = arena(mob, level, structure);
        if (mob.getTarget() != null && data.contains(WARNING)) data.putLong(WARNING, level.getGameTime());
        if (mob.tickCount % 10 != 0 || mob.isNoAi()) return;
        var target = mob.getTarget();
        if (target != null && !box.isInside(target.blockPosition())) mob.setTarget(null);
        var pos = mob.blockPosition();
        boolean blocked = mob.horizontalCollision && mob.getTarget() != null && !mob.hasLineOfSight(mob.getTarget())
                && !mob.hasEffect(OlympusMobEffects.PETRIFIED) && !mob.hasEffect(OlympusMobEffects.LIGHTNING_STUN);
        int stuck = blocked && data.getLongOr(LAST, 0) == pos.asLong() ? data.getIntOr(STUCK, 0) + 1 : 0;
        data.putLong(LAST, pos.asLong());
        data.putInt(STUCK, stuck);
        // isInWall only tests eye level. Large bosses can also be wedged at the shoulders or feet.
        if (box.isInside(pos) && stuck < 8
                && !level.getBlockCollisions(mob, mob.getBoundingBox().deflate(0.05)).iterator().hasNext()) return;

        // Never teleport into a blocked spawn, a pit, or an unloaded chunk.
        for (var candidate : BlockPos.withinManhattan(mob.getHomePosition(), 5)) {
            if (Math.abs(candidate.getY() - mob.getHomePosition().getY()) > 2) continue;
            if (!box.isInside(candidate) || !level.hasChunkAt(candidate)
                    || !level.getBlockState(candidate.below()).entityCanStandOn(level, candidate.below(), mob)) continue;
            var dest = Vec3.atBottomCenterOf(candidate);
            var bounds = mob.getBoundingBox().move(dest.subtract(mob.position()));
            if (!level.noCollision(mob, bounds) || level.containsAnyLiquid(bounds)) continue;
            mob.stopRiding();
            mob.getNavigation().stop();
            mob.setTarget(null);
            mob.teleportTo(dest.x, dest.y, dest.z);
            mob.setDeltaMovement(Vec3.ZERO);
            mob.resetFallDistance();
            data.remove(STUCK);
            return;
        }
    }
}
