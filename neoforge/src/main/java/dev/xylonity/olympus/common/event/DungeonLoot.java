package dev.xylonity.olympus.common.event;

import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.common.entity.CursedHopliteEntity;
import dev.xylonity.olympus.common.entity.HarpyEntity;
import dev.xylonity.olympus.common.entity.SirenEntity;
import dev.xylonity.olympus.registry.OlympusItems;
import dev.xylonity.olympus.registry.OlympusBlocks;
import dev.xylonity.olympus.registry.OlympusParticles;
import dev.xylonity.olympus.network.payload.ChestLocksPayload;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.neoforged.neoforge.event.level.ChunkWatchEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** A victory belongs to one structure start, including all of its treasure rooms. */
@EventBusSubscriber(modid = Olympus.MOD_ID)
public final class DungeonLoot extends SavedData {
    public static final String SPAWNER = "olympus:wave_spawner";
    static final String DROP_SITE = "olympus:drop_site";
    private static final String KEY = "olympus:dungeon_key";
    static final Set<String> DUNGEONS = Set.of("gorgon_temple", "minotaur_labyrinth", "hydra_lair",
            "spartan_barracks", "celestial_parthenon", "sunken_temple");
    private static final SavedDataType<DungeonLoot> TYPE = new SavedDataType<>(Olympus.of("dungeon_loot"),
            () -> new DungeonLoot(new CompoundTag()), CompoundTag.CODEC.xmap(DungeonLoot::new, data -> data.sites.copy()));
    private final CompoundTag sites;

    private DungeonLoot(CompoundTag sites) {
        this.sites = sites;
    }

    private static DungeonLoot of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    public record Site(String id, String structure, BoundingBox bounds) {
        ResourceKey<LootTable> table() {
            String name = structure.equals("celestial_parthenon") ? "parthenon_chest" : structure;
            return ResourceKey.create(Registries.LOOT_TABLE, Olympus.of("chests/" + name));
        }
    }

    public static @Nullable Site at(ServerLevel level, BlockPos pos) {
        var registry = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        for (var type : level.structureManager().getAllStructuresAt(pos).keySet()) {
            var id = registry.getKey(type);
            if (id == null || !Olympus.MOD_ID.equals(id.getNamespace()) || !DUNGEONS.contains(id.getPath())) continue;
            var start = level.structureManager().getStructureAt(pos, type);
            if (start.isValid()) return new Site(level.dimension().identifier() + "/" + id + "/" + start.getChunkPos().pack(), id.getPath(), start.getBoundingBox());
        }
        return null;
    }

    private CompoundTag site(String id) {
        if (!sites.contains(id)) sites.put(id, new CompoundTag());
        return sites.getCompoundOrEmpty(id);
    }

    @SubscribeEvent
    public static void damage(LivingDamageEvent.Post event) {
        if (event.getHealthDamage() <= 0 || !(event.getEntity() instanceof Mob mob)
                || !(mob.level() instanceof ServerLevel level)) return;
        recordHit(level, mob, event.getSource().getEntity());
    }

    static void recordHit(ServerLevel level, Mob mob, @Nullable Entity attacker) {
        if (attacker == null) return;
        if (attacker instanceof TamableAnimal pet) attacker = pet.getOwner();
        if (attacker == null) return;
        String owner = attacker instanceof ServerPlayer player && !player.isSpectator() ? player.getStringUUID()
                : attacker.getPersistentData().getStringOr("olympus:bident_owner", "");
        if (owner.isEmpty()) return;
        UUID uuid;
        try {
            uuid = UUID.fromString(owner);
        } catch (IllegalArgumentException ignored) {
            return;
        }
        String structure = BossArenas.structure(mob);
        BlockPos pos = mob.hasHome() ? mob.getHomePosition() : mob.blockPosition();
        if (mob.getPersistentData().contains(SPAWNER)) {
            pos = BlockPos.of(mob.getPersistentData().getLongOr(SPAWNER, 0));
            if (mob instanceof HarpyEntity) structure = "celestial_parthenon";
        } else {
            if (mob.getSpawnType() != EntitySpawnReason.STRUCTURE) return;
        }
        if (mob instanceof SirenEntity) structure = "sunken_temple";
        if (mob instanceof CursedHopliteEntity) structure = "spartan_barracks";
        if (structure == null || !level.hasChunkAt(pos)) return;
        var site = at(level, pos);
        if (site == null || !site.structure.equals(structure)) return;
        var data = of(level);
        var state = data.site(site.id);
        if (state.contains("round")) return;
        if (!state.contains("fighters")) state.put("fighters", new CompoundTag());
        var fighters = state.getCompoundOrEmpty("fighters");
        if (!fighters.contains(owner)) {
            var fighter = level.getPlayerByUUID(uuid);
            fighters.putString(owner, fighter == null ? owner : fighter.getPlainTextName());
            data.setDirty();
        }
    }

    static void reset(ServerLevel level, String id) {
        var data = of(level);
        var state = data.sites.getCompoundOrEmpty(id);
        for (String player : state.getCompoundOrEmpty("fighters").keySet()) {
            var claim = state.getCompoundOrEmpty(player);
            if (!claim.contains("open")) continue;
            claim.remove("open");
            if (level.getPlayerByUUID(UUID.fromString(player)) instanceof ServerPlayer viewer) {
                PacketDistributor.sendToPlayer(viewer, new ChestLocksPayload(id, List.of()));
            }
        }
        data.sites.remove(id);
        data.setDirty();
    }

    public static void startWaves(ServerLevel level, BlockPos pos, String dungeon) {
        var site = at(level, pos);
        if (site != null && site.structure.equals(dungeon)) reset(level, site.id);
    }

    public static void bindWaveMob(ServerLevel level, BlockPos pos, String dungeon, Mob mob) {
        mob.getPersistentData().putLong(SPAWNER, pos.asLong());
        if (mob instanceof HarpyEntity) return;
        var site = at(level, pos);
        if (site != null && site.structure.equals(dungeon)) mob.getPersistentData().putString(DROP_SITE, site.id);
    }

    public static boolean wavesWon(ServerLevel level, BlockPos pos, String dungeon, List<ItemStack> rewards) {
        var site = at(level, pos);
        if (site == null || !site.structure.equals(dungeon)) return false;
        var data = of(level);
        var state = data.site(site.id);
        if (state.contains("round")) return true;
        var ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        var loot = new ArrayList<>(state.read("firstDrops", ItemStack.CODEC.listOf(), ops).orElse(List.of()));
        state.remove("firstDrops");
        if (state.getCompoundOrEmpty("fighters").isEmpty()) {
            for (var stack : loot) {
                Block.popResource(level, pos.above(), stack);
            }
            data.setDirty();
            return false;
        }
        loot.addAll(rewards);
        won(level, site);
        if (!loot.isEmpty()) data.distribute(level, site.id, loot);
        return true;
    }

    static void won(ServerLevel level, Site site) {
        var data = of(level);
        var state = data.site(site.id);
        if (state.contains("round")) return;
        state.putString("round", UUID.randomUUID().toString());
        for (String id : state.getCompoundOrEmpty("fighters").keySet()) {
            state.put(id, new CompoundTag());
            var key = new ItemStack(site.structure.equals("celestial_parthenon")
                    ? OlympusItems.PARTHENON_KEY.get() : OlympusItems.DUNGEON_KEY.get());
            var binding = new CompoundTag();
            binding.putString(KEY, state.getStringOr("round", "") + "/" + id);
            binding.putString("site", site.id);
            key.set(DataComponents.CUSTOM_DATA, CustomData.of(binding));
            key.set(DataComponents.CUSTOM_NAME, Component.translatable("item.olympus.bound_key",
                    Component.translatable("structure.olympus." + site.structure), state.getCompoundOrEmpty("fighters").getStringOr(id, id)));
            data.enqueue(level, id, List.of(key));
        }
        data.setDirty();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void drops(LivingDropsEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel level)) return;
        String id = event.getEntity().getPersistentData().getStringOr(DROP_SITE, "");
        if (id.isEmpty()) return;
        var data = of(level);
        var state = data.site(id);
        if (state.getCompoundOrEmpty("fighters").isEmpty() && state.contains("round")) return;
        var ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        var rewards = new ArrayList<>(state.read("firstDrops", ItemStack.CODEC.listOf(), ops).orElse(List.of()));
        for (var drop : event.getDrops()) {
            if (!drop.getItem().isEmpty()) rewards.add(drop.getItem());
        }
        if (rewards.isEmpty()) return;
        if (state.contains("round")) {
            data.distribute(level, id, rewards);
            state.remove("firstDrops");
        } else {
            // Keep drops until all guards or waves are defeated.
            state.store("firstDrops", ItemStack.CODEC.listOf(), ops, rewards);
        }
        event.getDrops().clear();
        data.setDirty();
    }

    private void distribute(ServerLevel level, String site, List<ItemStack> rewards) {
        for (String id : sites.getCompoundOrEmpty(site).getCompoundOrEmpty("fighters").keySet()) {
            enqueue(level, id, rewards);
        }
    }

    private void enqueue(ServerLevel level, String id, List<ItemStack> rewards) {
        var ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        String mail = "mail/" + id;
        var items = new ArrayList<>(sites.read(mail, ItemStack.CODEC.listOf(), ops).orElse(List.of()));
        items.addAll(rewards);
        sites.store(mail, ItemStack.CODEC.listOf(), ops, items);
        setDirty();
        if (level.getPlayerByUUID(UUID.fromString(id)) instanceof ServerPlayer player) deliver(player);
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 20 == 0) collect(player);
    }

    public static void collect(ServerPlayer player) {
        var data = of(player.level());
        data.deliver(player);
        if (!player.isAlive() || player.isSpectator()) return;
        for (var stack : List.of(player.getMainHandItem(), player.getOffhandItem())) {
            if (stack.is(OlympusItems.DUNGEON_KEY.get()) && data.showHydraChests(player, stack)) break;
        }
    }

    private boolean showHydraChests(ServerPlayer player, ItemStack stack) {
        var level = player.level();
        var binding = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        var id = binding.getStringOr("site", "");
        var hydra = Olympus.of("hydra_lair");
        if (!id.startsWith(level.dimension().identifier() + "/" + hydra + "/")) return false;
        var state = sites.getCompoundOrEmpty(id);
        if (!state.contains("round") || !binding.getStringOr(KEY, "").equals(state.getStringOr("round", "") + "/" + player.getStringUUID())) return false;

        var type = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getValue(hydra);
        if (type == null) return false;
        var start = level.structureManager().getStructureAt(player.blockPosition(), type);
        if (!start.isValid() || !id.equals(level.dimension().identifier() + "/" + hydra + "/" + start.getChunkPos().pack())
                || start.getPieces().isEmpty() || !(start.getPieces().getFirst() instanceof PoolElementStructurePiece piece)) return false;
        var template = level.getStructureTemplateManager().get(hydra).orElse(null);
        var settings = new StructurePlaceSettings().setRotation(piece.getRotation());
        if (template == null || !piece.getBoundingBox().equals(template.getBoundingBox(settings, piece.getPosition()))) return false;

        var positions = new ArrayList<String>();
        for (var marker : template.filterBlocks(piece.getPosition(), settings, OlympusBlocks.LOCKED_CHEST.get())) {
            var pos = marker.pos();
            if (!level.hasChunkAt(pos)) continue;
            // Restore missing chests in existing lairs without overwriting builds or stored loot.
            if (level.isEmptyBlock(pos) && level.isEmptyBlock(pos.above())
                    && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP)) {
                level.setBlockAndUpdate(pos, marker.state());
            }
            if (level.getBlockState(pos).is(OlympusBlocks.LOCKED_CHEST)) positions.add(pos.toShortString());
        }
        if (!positions.isEmpty()) {
            player.sendOverlayMessage(Component.translatable("olympus.hydra.chests", String.join("  /  ", positions)));
            return true;
        }
        return false;
    }

    private void deliver(ServerPlayer player) {
        String mail = "mail/" + player.getStringUUID();
        if (!sites.contains(mail) || !player.isAlive() || player.isSpectator() || player.getInventory().getFreeSlot() < 0) return;
        var ops = player.level().registryAccess().createSerializationContext(NbtOps.INSTANCE);
        var remaining = new ArrayList<ItemStack>();
        for (var stack : sites.read(mail, ItemStack.CODEC.listOf(), ops).orElse(List.of())) {
            if (isBound(stack)) {
                var tag = stack.get(DataComponents.CUSTOM_DATA).copyTag();
                var state = sites.getCompoundOrEmpty(tag.getStringOr("site", ""));
                if (!tag.getStringOr(KEY, "").equals(state.getStringOr("round", "") + "/" + player.getStringUUID())) continue;
            }
            if (player.getInventory().getFreeSlot() >= 0) player.getInventory().add(stack);
            if (!stack.isEmpty()) remaining.add(stack);
        }
        if (remaining.isEmpty()) sites.remove(mail);
        else sites.store(mail, ItemStack.CODEC.listOf(), ops, remaining);
        setDirty();
    }

    public static boolean isBound(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().contains(KEY);
    }

    @SubscribeEvent
    public static void sent(ChunkWatchEvent.Sent event) {
        var chunk = event.getChunk();
        if (chunk.getAllReferences().isEmpty()) return;
        var level = event.getLevel();
        var player = event.getPlayer();
        chunk.findBlocks(state -> state.is(OlympusBlocks.LOCKED_CHEST), (pos, state) -> {
            var site = at(level, pos);
            if (site == null) return;
            var claim = of(level).sites.getCompoundOrEmpty(site.id).getCompoundOrEmpty(player.getStringUUID());
            if (claim.contains("open")) {
                PacketDistributor.sendToPlayer(player, new ChestLocksPayload(site.id, List.of(pos.immutable())));
            }
        });
    }

    private static void showUnlocked(ServerPlayer player, Site site) {
        var positions = new ArrayList<BlockPos>();
        var source = player.level().getChunkSource();
        site.bounds.intersectingChunks().forEach(chunkPos -> {
            if (!source.chunkMap.isChunkTracked(player, chunkPos.x(), chunkPos.z())) return;
            var chunk = source.getChunkNow(chunkPos.x(), chunkPos.z());
            if (chunk == null) return;
            chunk.findBlocks(state -> state.is(OlympusBlocks.LOCKED_CHEST), (pos, state) -> {
                if (site.bounds.isInside(pos) && site.equals(at(player.level(), pos))) positions.add(pos.immutable());
            });
        });
        if (!positions.isEmpty()) PacketDistributor.sendToPlayer(player, new ChestLocksPayload(site.id, positions));
    }

    static @Nullable CompoundTag claim(ServerPlayer player, Site site) {
        return claim(player, site, player.blockPosition());
    }

    static @Nullable CompoundTag claim(ServerPlayer player, Site site, BlockPos pos) {
        var data = of(player.level());
        var state = data.sites.getCompoundOrEmpty(site.id);
        String id = player.getStringUUID();
        var claim = state.getCompoundOrEmpty(id);
        if (claim.contains("open")) return claim;
        if (state.contains(id)) {
            String binding = state.getStringOr("round", "") + "/" + id;
            for (var stack : List.of(player.getMainHandItem(), player.getOffhandItem())) {
                if (!stack.is(OlympusItems.DUNGEON_KEY.get()) && !stack.is(OlympusItems.PARTHENON_KEY.get())) continue;
                if (!binding.equals(stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getStringOr(KEY, ""))) continue;
                stack.shrink(1);
                claim.putBoolean("open", true);
                data.setDirty();
                showUnlocked(player, site);
                var level = player.level();
                level.playSound(null, pos, SoundEvents.VAULT_OPEN_SHUTTER, SoundSource.BLOCKS, 1.0F, 1.0F);
                var random = level.getRandom();
                level.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5D, pos.getY() + 0.7D, pos.getZ() + 0.5D, 16, 0.42D, 0.35D, 0.42D, 0.08D);
                for (int i = 0; i < 8; i++) {
                    level.sendParticles(OlympusParticles.LIGHTNING_SPARKS.get(), pos.getX() + 0.2D + random.nextDouble() * 0.6D, pos.getY() + 0.2D + random.nextDouble() * 0.8D, pos.getZ() + 0.2D + random.nextDouble() * 0.6D, 1, 0, 0, 0, 0);
                }
                return claim;
            }
        }
        player.sendSystemMessage(Component.translatable("container.olympus.key_required"), true);
        return null;
    }

    static void changed(ServerLevel level) {
        of(level).setDirty();
    }
}
