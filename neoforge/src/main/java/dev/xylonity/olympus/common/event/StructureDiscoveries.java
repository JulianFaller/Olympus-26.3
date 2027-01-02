package dev.xylonity.olympus.common.event;

import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.common.ascent.AscentView;
import dev.xylonity.olympus.registry.OlympusAttachments;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = Olympus.MOD_ID)
public final class StructureDiscoveries {
    private StructureDiscoveries() {}

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && !(player instanceof FakePlayer) && player.tickCount % 4 == 0) {
            discover(player);
        }
    }

    public static boolean discover(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) return false;
        var level = player.level();
        var pos = player.blockPosition();
        var manager = level.structureManager();
        var references = manager.getAllStructuresAt(pos);
        if (references.isEmpty()) return false;
        var registry = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        for (var type : references.keySet()) {
            var id = registry.getKey(type);
            if (id == null || !Olympus.MOD_ID.equals(id.getNamespace())) continue;
            var start = manager.getStructureWithPieceAt(pos.getX(), pos.getY(), pos.getZ(), type);
            if (!start.isValid()) continue;

            // All pieces of one structure share the same origin chunk, even across chunk borders.
            var seen = player.getData(OlympusAttachments.DISCOVERIES);
            String key = level.dimension().identifier() + "/" + id + "/" + start.getChunkPos().pack();
            var hidden = seen.getCompoundOrEmpty("hidden");
            if (hidden.contains(key)) {
                hidden.remove(key);
                if (hidden.isEmpty()) seen.remove("hidden");
                else seen.put("hidden", hidden);
            }
            boolean firstVisit = !seen.contains(key);
            LandmarkRewards.visit(player, id.getPath(), start, firstVisit);
            if (seen.get(key) instanceof LongTag) continue;
            seen.putLong(key, start.getBoundingBox().getCenter().asLong());
            if (!firstVisit) continue;
            var view = new CompoundTag();
            view.putString("discovery", id.getPath());
            PacketDistributor.sendToPlayer(player, new AscentView(view));
            return true;
        }
        return false;
    }
}
