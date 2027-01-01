package dev.xylonity.olympus.common.event;

import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.config.OlympusConfig;
import dev.xylonity.olympus.registry.OlympusAttachments;
import dev.xylonity.olympus.registry.OlympusBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = Olympus.MOD_ID)
public final class LandmarkRewards {
    private static final String FORGE = "hephaestus_forge";
    private static final String SPRING = "artemis_spring";
    private static final OlympusConfig CONFIG = OlympusConfig.INSTANCE;

    private LandmarkRewards() {}

    static void visit(ServerPlayer player, String name, StructureStart start, boolean firstVisit) {
        var level = player.level();
        if (name.equals(FORGE)) {
            // The original template had a damaged vanilla anvil at this exact local position.
            if (start.getPieces().getFirst() instanceof PoolElementStructurePiece piece) {
                var pos = piece.getPosition().offset(new BlockPos(5, 3, 8).rotate(piece.getRotation()));
                if (level.hasChunkAt(pos) && level.getBlockState(pos).is(Blocks.DAMAGED_ANVIL)) {
                    level.setBlockAndUpdate(pos, OlympusBlocks.DIVINE_ANVIL.get().defaultBlockState()
                            .setValue(AnvilBlock.FACING, level.getBlockState(pos).getValue(AnvilBlock.FACING)));
                }
            }
            if (firstVisit) player.sendSystemMessage(Component.translatable("olympus.forge.hint", CONFIG.forgeCooldownDays.get()));
        } else if (name.equals(SPRING)) {
            var rewards = player.getData(OlympusAttachments.LANDMARK_REWARDS);
            if (rewards.getBooleanOr(SPRING, false)) return;
            if (firstVisit) player.sendSystemMessage(springMessage("hint"));
            if (!(start.getPieces().getFirst() instanceof PoolElementStructurePiece piece)) return;
            var center = piece.getPosition().offset(new BlockPos(9, 1, 10).rotate(piece.getRotation()));
            var pos = player.blockPosition();
            if (pos.getY() != center.getY() || pos.distSqr(center) > 16 || !level.isWaterAt(pos)) return;
            if (!player.isShiftKeyDown()) {
                if (player.tickCount % 40 == 0) player.sendOverlayMessage(springMessage("hint"));
                return;
            }
            rewards.putBoolean(SPRING, true);
            applyBlessing(player);
            player.heal(CONFIG.springHearts.get() * 2.0F);
            player.sendSystemMessage(springMessage("claimed"));
            level.playSound(null, pos, SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1, 1.3F);
            level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1, player.getZ(), 40, 0.6, 0.8, 0.6, 0.05);
        }
    }

    private static Component springMessage(String suffix) {
        return Component.translatable("olympus.spring." + suffix, CONFIG.springHearts.get(), CONFIG.springSpeedPercent.get());
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && player.getData(OlympusAttachments.LANDMARK_REWARDS).getBooleanOr(SPRING, false)) {
            applyBlessing(player);
            if (!event.isEndConquered()) player.setHealth(player.getMaxHealth());
        }
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 20 == 0
                && player.getData(OlympusAttachments.LANDMARK_REWARDS).getBooleanOr(SPRING, false)) {
            applyBlessing(player);
        }
    }

    private static void applyBlessing(ServerPlayer player) {
        boost(player.getAttribute(Attributes.MAX_HEALTH), CONFIG.springHearts.get() * 2.0, AttributeModifier.Operation.ADD_VALUE);
        boost(player.getAttribute(Attributes.MOVEMENT_SPEED), CONFIG.springSpeedPercent.get() / 100.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }

    private static void boost(AttributeInstance attribute, double amount, AttributeModifier.Operation operation) {
        var id = Olympus.of("artemis_blessing");
        var current = attribute.getModifier(id);
        if (current == null || current.amount() != amount) {
            attribute.addOrReplacePermanentModifier(new AttributeModifier(id, amount, operation));
        }
    }

    public static void forge(ServerPlayer player, BlockPos pos) {
        if (player.isSpectator() || !player.isAlive()) return;
        var level = player.level();
        var type = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getValue(Olympus.of(FORGE));
        if (type == null) return;
        var start = level.structureManager().getStructureAt(pos, type);
        if (!start.isValid() || !level.getBlockState(pos).is(OlympusBlocks.DIVINE_ANVIL)) return;
        var tool = player.getMainHandItem();
        var enchantment = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(DivineExcavation.KEY);
        if (!enchantment.value().isSupportedItem(tool)) {
            player.sendSystemMessage(Component.translatable("olympus.forge.hint", CONFIG.forgeCooldownDays.get()));
            return;
        }
        if (DivineExcavation.enchanted(tool)) {
            player.sendOverlayMessage(Component.translatable("olympus.forge.enchanted"));
            return;
        }
        var rewards = player.getData(OlympusAttachments.LANDMARK_REWARDS);
        String id = level.dimension().identifier() + "/" + Olympus.of(FORGE) + "/" + start.getChunkPos().pack();
        long now = level.getOverworldClockTime();
        long remaining = readyTime(rewards, id, now) - now;
        if (remaining > 0) {
            player.sendOverlayMessage(Component.translatable("olympus.forge.cooldown", (remaining + 999) / 1000));
            return;
        }
        tool.enchant(enchantment, 1);
        rewards.putLong(id, now + CONFIG.forgeCooldownDays.get() * 24000L);
        level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.8F, 1.1F);
        level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 30, 0.3, 0.15, 0.3, 0.06);
        player.sendSystemMessage(Component.translatable("olympus.forge.success"));
    }

    private static long readyTime(CompoundTag rewards, String id, long now) {
        long ready = rewards.getLongOr(id, 0);
        long delay = CONFIG.forgeCooldownDays.get() * 24000L;
        if (ready - now > delay) {
            ready = now + delay;
            rewards.putLong(id, ready);
        }
        return ready;
    }

    static void journal(ServerPlayer player, String name, String id, CompoundTag entry) {
        var rewards = player.getData(OlympusAttachments.LANDMARK_REWARDS);
        if (name.equals(FORGE)) entry.putLong("ready", readyTime(rewards, id, player.level().getOverworldClockTime()));
        if (name.equals(SPRING)) {
            if (rewards.getBooleanOr(SPRING, false)) entry.putBoolean("blessed", true);
            else entry.putLong("ready", 0);
        }
    }
}
