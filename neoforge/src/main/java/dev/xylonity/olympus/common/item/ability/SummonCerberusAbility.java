package dev.xylonity.olympus.common.item.ability;

import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.registry.OlympusEntities;
import dev.xylonity.olympus.common.entity.CerberusEntity;
import dev.xylonity.olympus.common.entity.CerberusRegistrySavedData;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

public final class SummonCerberusAbility {
    private static final String SUMMONED_TAG = Olympus.MOD_ID + ":summoned_cerberus";

    private SummonCerberusAbility() {
    }

    public static boolean hasActiveCerberus(MinecraftServer server, UUID ownerId) {
        return CerberusRegistrySavedData.get(server).hasActiveCerberus(ownerId);
    }

    public static Result summon(ServerPlayer player) {
        ServerLevel level = player.level();
        CerberusRegistrySavedData registry = CerberusRegistrySavedData.get(level.getServer());
        UUID ownerId = player.getUUID();

        CerberusEntity cerberus = OlympusEntities.CERBERUS.get()
                .create(level, EntitySpawnReason.MOB_SUMMONED);
        if (cerberus == null) {
            return Result.SPAWN_BLOCKED;
        }

        cerberus.tame(player);
        cerberus.setPersistenceRequired();
        cerberus.getPersistentData().putBoolean(SUMMONED_TAG, true);

        Vec3 look = player.getLookAngle();
        Vec3 forward = new Vec3(look.x, 0.0, look.z);
        if (forward.lengthSqr() < 1.0E-6) {
            forward = new Vec3(0.0, 0.0, 1.0);
        } else {
            forward = forward.normalize();
        }
        Vec3 origin = player.position();
        Vec3 position = origin.add(forward.scale(1.8));

        cerberus.setPos(position.x, player.getY(), position.z);
        cerberus.setYRot(player.getYRot());
        cerberus.setXRot(0.0F);
        if (!level.isInWorldBounds(cerberus.blockPosition()) || !level.noCollision(cerberus)) {
            return Result.SPAWN_BLOCKED;
        }

        UUID previousCerberusId = registry.getActiveCerberusId(ownerId);
        if (previousCerberusId != null) {
            registry.clearActiveRegistryEntry(ownerId, previousCerberusId);
        }
        if (!registry.register(ownerId, cerberus.getUUID())) {
            if (previousCerberusId != null) {
                registry.register(ownerId, previousCerberusId);
            }
            return Result.ALREADY_ACTIVE;
        }
        if (!level.addFreshEntity(cerberus)) {
            registry.clearActiveRegistryEntry(ownerId, cerberus.getUUID());
            if (previousCerberusId != null) {
                registry.register(ownerId, previousCerberusId);
            }
            return Result.SPAWN_BLOCKED;
        }
        if (previousCerberusId != null) {
            for (ServerLevel serverLevel : level.getServer().getAllLevels()) {
                Entity activeEntity = serverLevel.getEntity(previousCerberusId);
                if (activeEntity instanceof CerberusEntity activeCerberus && activeCerberus.isAlive()) {
                    activeCerberus.kill(serverLevel);
                    break;
                }
            }
        }
        return Result.SUMMONED;

    }

    @EventBusSubscriber(modid = Olympus.MOD_ID)
    public static final class Events {
        private Events() {
        }

        @SubscribeEvent
        public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
            if (!(event.getLevel() instanceof ServerLevel level)) {
                return;
            }
            if (!(event.getEntity() instanceof CerberusEntity cerberus)) {
                return;
            }
            var ownerRef = cerberus.getOwnerReference();
            if (ownerRef == null) {
                return;
            }
            UUID ownerId = ownerRef.getUUID();
            CerberusRegistrySavedData registry = CerberusRegistrySavedData.get(level.getServer());
            UUID activeId = registry.getActiveCerberusId(ownerId);
            boolean isSummoned = cerberus.getPersistentData().getBoolean(SUMMONED_TAG).orElse(false);
            if ((activeId != null && !activeId.equals(cerberus.getUUID()))
                    || (isSummoned && activeId == null)) {
                cerberus.discard();
            }
        }
    }

    public enum Result {
        SUMMONED,
        ALREADY_ACTIVE,
        SPAWN_BLOCKED
    }
}
