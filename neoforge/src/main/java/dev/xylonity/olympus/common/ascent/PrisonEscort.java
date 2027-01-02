package dev.xylonity.olympus.common.ascent;

import dev.xylonity.olympus.common.tartaros.SoulRoad;
import dev.xylonity.olympus.config.OlympusConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.entity.monster.skeleton.Stray;
import net.minecraft.world.entity.monster.skeleton.WitherSkeleton;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Only deliveries and the uphill journey persist. Actors and paths belong to the current session. */
final class PrisonEscort {
    private static final BlockPos GATE = SoulRoad.GATE;
    private static final OlympusConfig CONFIG = OlympusConfig.INSTANCE;
    private final Captive[] captives = new Captive[3];
    private final List<Mob> attackers = new ArrayList<>();
    private int active = -1;
    private int wave;
    private int warning;
    private int elapsed;
    private int separated;
    private Vec3 origin;

    // Vanilla appearance, movement and collisions. A prisoner's brain must not seek village jobs or beds.
    private static final class Captive extends Villager {
        private boolean injured;
        private boolean walking;

        Captive(ServerLevel level, int index) {
            super(EntityTypes.VILLAGER, level);
            setCustomName(Component.translatable("ascent.prison.captive." + index));
            setCustomNameVisible(true);
            setPersistenceRequired();
            setCanPickUpLoot(false);
            setNoAi(true);
            setYRot(180);
            setYBodyRot(180);
        }

        @Override
        protected void customServerAiStep(ServerLevel level) {}

        @Override
        public InteractionResult mobInteract(Player player, InteractionHand hand) {
            return InteractionResult.SUCCESS;
        }

        @Override
        public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
            // Resolve on the next trial tick, before zombies can convert a villager or generate drops.
            if (walking && damage > 0 && !isInvulnerableTo(level, source)) injured = true;
            return false;
        }

        @Override
        public boolean canBeLeashed() {
            return false;
        }

        @Override
        protected boolean canRide(Entity vehicle) {
            return false;
        }

        @Override
        public boolean canUsePortal(boolean ignorePassenger) {
            return false;
        }

        @Override
        public boolean isPushable() {
            return walking;
        }

        @Override
        public boolean shouldBeSaved() {
            return false;
        }
    }

    private void populate(ServerLevel level, int rescued) {
        for (int i = 0; i < captives.length; i++) {
            if (i == active || (rescued & 1 << i) != 0 || captives[i] != null && captives[i].isAlive()) continue;
            var cell = RegionTrials.CELLS.get(i);
            if (!level.hasChunkAt(cell) || !level.getBlockState(cell).is(Blocks.CRYING_OBSIDIAN)) continue;
            var prisoner = new Captive(level, i);
            prisoner.setPos(Vec3.atBottomCenterOf(cell.south(2)));
            if (level.noCollision(prisoner) && level.addFreshEntity(prisoner)) captives[i] = prisoner;
        }
    }

    void free(ServerPlayer player, CompoundTag seat, int index) {
        int rescued = seat.getIntOr("rescued", 0);
        if (active >= 0 || (rescued & 1 << index) != 0) return;
        var level = player.level();
        populate(level, rescued);
        var prisoner = captives[index];
        if (prisoner == null || !prisoner.isAlive()) return;
        var seal = RegionTrials.CELLS.get(index);
        var exit = Vec3.atBottomCenterOf(seal.south(6));
        if (!level.noCollision(prisoner, prisoner.getBoundingBox().move(exit.subtract(prisoner.position())))) return;

        // Pass through the magical seal without deleting bars or changing a player's build.
        for (int i = 0; i < 10; i++) {
            var point = prisoner.position().lerp(exit, i / 9.0);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, point.x, point.y + 1, point.z, 6, 0.22, 0.5, 0.15, 0.04);
        }
        level.playSound(null, seal, SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 1, 0.7F);
        prisoner.setPos(exit);
        player.sendSystemMessage(Component.translatable("ascent.prison.south", prisoner.getName()));
        prisoner.setNoAi(false);
        prisoner.setGlowingTag(true);
        prisoner.walking = true;
        active = index;
        elapsed = separated = wave = warning = 0;
        seat.putInt("soul", index);
        Pantheon.of(player).setDirty();
    }

    void tick(ServerPlayer player, CompoundTag seat) {
        var level = player.level();
        int rescued = seat.getIntOr("rescued", 0);
        if (player.getZ() < 225) populate(level, rescued);
        if (active < 0) {
            if (seat.contains("soul") || seat.contains("spiritPos") || seat.contains("visited")) {
                seat.remove("soul");
                seat.remove("spiritPos");
                seat.remove("visited");
                Pantheon.of(player).setDirty();
            }
            for (int i = 0; i < 3; i++) {
                if ((rescued & 1 << i) == 0) {
                    RegionTrials.mark(player, RegionTrials.CELLS.get(i), ParticleTypes.SOUL, 0);
                    break;
                }
            }
            return;
        }

        var prisoner = captives[active];
        int range = CONFIG.escortRange.get();
        double distance = player.distanceToSqr(prisoner);
        separated = distance > range * range ? separated + 1 : 0;
        if (prisoner.injured || !prisoner.isAlive() || prisoner.getY() < SoulRoad.height(prisoner.getBlockZ()) - 3 || separated >= 100
                || ++elapsed > CONFIG.escortSeconds.get() * 20) {
            level.playSound(null, prisoner.blockPosition(), SoundEvents.VILLAGER_HURT, SoundSource.NEUTRAL, 1, 0.85F);
            level.sendParticles(ParticleTypes.SOUL, prisoner.getX(), prisoner.getY() + 1, prisoner.getZ(), 30, 0.4, 0.7, 0.4, 0.05);
            player.sendSystemMessage(Component.translatable("ascent.prison.retry", prisoner.getName()));
            endAttempt(seat);
            populate(level, rescued);
            Pantheon.of(player).setDirty();
            return;
        }

        attackers.removeIf(m -> !m.isAlive());
        if (elapsed % 5 == 1) {
            prisoner.getLookControl().setLookAt(player, 40, 35);
            if (distance > 4 && separated == 0 && player.getZ() >= 198 && warning == 0 && attackers.isEmpty()) {
                prisoner.getNavigation().moveTo(player.getX(), player.getY(), player.getZ(), 0.58);
            }
            else prisoner.getNavigation().stop();
            var from = prisoner.position().add(0, 1, 0);
            for (int i = 1; i < 10; i++) {
                var point = from.lerp(player.position().add(0, 1, 0), i / 10.0);
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, point.x, point.y - 0.35 * Math.sin(i * 0.314),
                        point.z, 1, 0, 0, 0, 0);
            }
            if (player.getZ() > 310) {
                for (int i = -3; i <= 3; i++) {
                    level.sendParticles(ParticleTypes.SOUL, i + 0.5, 73, 332.5, 5, 0.35, 1, 0.25, 0.05);
                }
            }
            if (!attackers.isEmpty() && separated == 0) {
                player.sendOverlayMessage(Component.translatable("ascent.prison.battle", wave, attackers.size(),
                        CONFIG.escortSeconds.get() - elapsed / 20));
            } else {
                player.sendOverlayMessage(Component.translatable(separated > 0 ? "ascent.prison.wait" : "ascent.prison.distance",
                        prisoner.getName(), (int) Math.ceil(prisoner.position().distanceTo(Vec3.atCenterOf(GATE))),
                        CONFIG.escortSeconds.get() - elapsed / 20));
            }
        }

        if (warning == 0 && attackers.isEmpty() && wave < SoulRoad.BATTLES) {
            var arena = SoulRoad.point(SoulRoad.arena(wave));
            if (arena.closerToCenterThan(prisoner.position(), 9)) {
                origin = Vec3.atBottomCenterOf(arena);
                warning = 45;
                prisoner.getNavigation().stop();
                level.playSound(null, arena, wave < 2 ? SoundEvents.ZOMBIE_AMBIENT : SoundEvents.WITHER_SKELETON_AMBIENT,
                        SoundSource.HOSTILE, 2, 0.65F);
                player.sendSystemMessage(Component.translatable("ascent.prison.front." + wave));
            }
        }
        if (warning > 0) {
            if (warning % 4 == 0) {
                for (int side : new int[]{-1, 1}) {
                    level.sendParticles(ParticleTypes.SOUL, origin.x + side * 3, origin.y + 0.4, origin.z, 12, 0.45, 0.3, 0.45, 0.03);
                }
            }
            if (--warning == 0) {
                ambush(player, prisoner, Integer.bitCount(rescued & 7));
                if (!attackers.isEmpty()) wave++;
            }
        }
        if (wave == SoulRoad.BATTLES && attackers.isEmpty() && GATE.closerToCenterThan(prisoner.position(), 3.5)
                && GATE.closerToCenterThan(player.position(), 5)) {
            level.playSound(null, GATE, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1, 0.55F);
            for (int i = 0; i < 32; i++) {
                double radius = 2.5 - i / 14.0;
                level.sendParticles(ParticleTypes.SOUL, 0.5 + radius * Math.sin(i * 0.52), 72 + i * 0.23,
                        332.5 + radius * Math.cos(i * 0.52), 4, 0.14, 0.16, 0.14, 0.03);
            }
            rescued |= 1 << active;
            player.sendSystemMessage(Component.translatable(rescued == 7 ? "ascent.prison.ready" : "ascent.prison.claimed",
                    prisoner.getName()));
            seat.putInt("rescued", rescued);
            endAttempt(seat);
            if (Pantheon.step(seat) == 15) Trials.advance(player, true);
            // Alpha.7 saves may already be on VI.2 with zero, one or two arrivals.
            seat.putInt("progress", Integer.bitCount(rescued & 7) - 1);
            Trials.advance(player, false);
        }
    }

    void collect(ServerPlayer player, CompoundTag seat, BlockPos pos) {
        if (pos.equals(GATE.south(2).below())) {
            player.sendSystemMessage(Component.translatable(seat.contains("soulReturn")
                    ? "ascent.prison.walk" : "ascent.prison.pickup"));
            return;
        }
        if (!pos.equals(SoulRoad.LANTERN) || !player.level().getBlockState(pos).is(Blocks.SOUL_LANTERN)
                || seat.contains("soulReturn")) return;
        // Entering VI.3 already proves all deliveries, including in worlds from the original ritual.
        RegionTrials.reset(player, God.HADES, seat);
        seat.putInt("soulReturn", 0);
        Pantheon.of(player).setDirty();
        player.level().playSound(null, pos, SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 2, 0.65F);
        player.level().sendParticles(ParticleTypes.SOUL, pos.getX() + 0.5, pos.getY() + 0.5,
                pos.getZ() + 0.5, 24, 0.4, 0.4, 0.4, 0.05);
        player.sendSystemMessage(Component.translatable("ascent.prison.walk"));
    }

    void ascend(ServerPlayer player, CompoundTag seat) {
        var level = player.level();
        boolean carrying = seat.contains("soulReturn");
        var focus = carrying ? player.position().add(0, 1.15, 0) : Vec3.atCenterOf(SoulRoad.LANTERN);
        long now = level.getGameTime();
        if (now % 2 == 0 && player.distanceToSqr(focus) < 48 * 48) {
            for (int i = 0; i < 3; i++) {
                double angle = now * 0.095 + 2 * Math.PI * i / 3;
                double radius = carrying ? 1.15 : 0.65;
                var point = focus.add(radius * Math.cos(angle), 0.32 * Math.sin(angle * 2 + now * 0.04),
                        radius * Math.sin(angle));
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, point.x, point.y, point.z, 3, 0.045, 0.065, 0.045, 0);
                if (now % 8 == 0) level.sendParticles(ParticleTypes.SOUL, point.x, point.y, point.z, 1, 0, 0, 0, 0);
            }
        }
        if (!carrying) {
            RegionTrials.mark(player, SoulRoad.LANTERN, ParticleTypes.SOUL, 0);
            return;
        }
        attackers.removeIf(m -> !m.isAlive());
        int passed = seat.getIntOr("soulReturn", 0);
        if (passed < SoulRoad.BATTLES) {
            var arena = SoulRoad.point(SoulRoad.arena(SoulRoad.BATTLES - 1 - passed));
            if (warning == 0 && arena.closerToCenterThan(player.position(), 13)) {
                origin = Vec3.atBottomCenterOf(arena);
                warning = 20;
                level.playSound(null, arena, SoundEvents.WITHER_SKELETON_AMBIENT, SoundSource.HOSTILE, 2, 0.55F);
                player.sendSystemMessage(Component.translatable("ascent.prison.pursuit", passed + 1));
            }
            if (warning > 0) {
                for (int side : new int[]{-1, 1}) {
                    level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, origin.x + side * 3, origin.y + 0.6,
                            origin.z, 5, 0.3, 0.6, 0.3, 0.02);
                }
                if (--warning == 0) {
                    wave = passed;
                    ambush(player, null, 3);
                    seat.putInt("soulReturn", passed + 1);
                    Pantheon.of(player).setDirty();
                }
            }
            if (player.getZ() < arena.getZ() - 12) {
                RegionTrials.mark(player, arena, ParticleTypes.SOUL, 0);
                return;
            }
        }
        if (now % 5 == 0) {
            int distance = (int) Math.ceil(player.position().distanceTo(Vec3.atCenterOf(SoulRoad.START)));
            player.sendOverlayMessage(Component.translatable("ascent.prison.carry", distance));
        }
        if (passed == SoulRoad.BATTLES && SoulRoad.START.closerToCenterThan(player.position(), 3)
                && level.getBlockState(SoulRoad.START).is(Blocks.SOUL_LANTERN)) {
            var start = Vec3.atCenterOf(SoulRoad.START);
            for (int i = 0; i < 24; i++) {
                double r = (24 - i) / 12.0;
                level.sendParticles(ParticleTypes.SOUL, start.x + r * Math.cos(i), start.y + r,
                        start.z + r * Math.sin(i), 3, 0.1, 0.1, 0.1, 0.02);
            }
            level.playSound(null, SoulRoad.START, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1, 1.25F);
            RegionTrials.reset(player, God.HADES, seat);
            seat.remove("rescued");
            Trials.advance(player, true);
        }
    }

    private void ambush(ServerPlayer player, Captive prisoner, int delivered) {
        var level = player.level();
        double healthBonus = delivered * CONFIG.soulHealthPercent.get() / 100.0;
        double damageBonus = delivered * CONFIG.soulDamagePercent.get() / 100.0;
        int flank = (active + wave) % 2 == 0 ? 1 : -1;
        for (int i = 0; i < CONFIG.escortWaveSize.get(); i++) {
            Mob mob = switch (i) {
                case 0 -> wave >= 2 ? new WitherSkeleton(EntityTypes.WITHER_SKELETON, level) {
                    @Override public boolean shouldBeSaved() { return false; }
                    @Override protected boolean shouldDropLoot(ServerLevel world) { return false; }
                } : wave == 0 ? new Zombie(level) {
                    @Override public boolean shouldBeSaved() { return false; }
                    @Override protected boolean shouldDropLoot(ServerLevel world) { return false; }
                } : new Husk(EntityTypes.HUSK, level) {
                    @Override public boolean shouldBeSaved() { return false; }
                    @Override protected boolean shouldDropLoot(ServerLevel world) { return false; }
                };
                case 1 -> wave == 0 ? new Skeleton(EntityTypes.SKELETON, level) {
                    @Override protected AbstractArrow getArrow(ItemStack projectile, float power, ItemStack weapon) {
                        return super.getArrow(projectile, (float) (power * (1 + damageBonus)), weapon);
                    }
                    @Override public boolean shouldBeSaved() { return false; }
                    @Override protected boolean shouldDropLoot(ServerLevel world) { return false; }
                } : new Stray(EntityTypes.STRAY, level) {
                    @Override protected AbstractArrow getArrow(ItemStack projectile, float power, ItemStack weapon) {
                        return super.getArrow(projectile, (float) (power * (1 + damageBonus)), weapon);
                    }
                    @Override public boolean shouldBeSaved() { return false; }
                    @Override protected boolean shouldDropLoot(ServerLevel world) { return false; }
                };
                default -> new Zombie(level) {
                    @Override public boolean shouldBeSaved() { return false; }
                    @Override protected boolean shouldDropLoot(ServerLevel world) { return false; }
                };
            };
            if (i == 0 && wave >= 2) {
                mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
                mob.setDropChance(EquipmentSlot.MAINHAND, 0);
                if (wave == 3) {
                    mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(52);
                    mob.setHealth(52);
                    mob.setCustomName(Component.translatable("ascent.prison.warden"));
                    mob.setCustomNameVisible(true);
                }
            }
            if (i != 1) {
                mob.setItemSlot(EquipmentSlot.CHEST, new ItemStack(wave >= 2 ? Items.IRON_CHESTPLATE : Items.CHAINMAIL_CHESTPLATE));
                mob.setDropChance(EquipmentSlot.CHEST, 0);
            }
            if (i == 1) {
                mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                mob.setDropChance(EquipmentSlot.MAINHAND, 0);
            }
            if (delivered > 0) {
                var health = mob.getAttribute(Attributes.MAX_HEALTH);
                health.setBaseValue(health.getBaseValue() * (1 + healthBonus));
                mob.setHealth(mob.getMaxHealth());
                var attack = mob.getAttribute(Attributes.ATTACK_DAMAGE);
                if (attack != null) attack.addTransientModifier(new AttributeModifier(
                        dev.xylonity.olympus.Olympus.of("soul_tribute"), damageBonus, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
            mob.setPersistenceRequired();
            mob.setGlowingTag(true);
            mob.setCanPickUpLoot(false);
            mob.skipDropExperience();
            int side = i % 2 == 0 ? flank : -flank;
            for (int offset = 0; offset < 6; offset++) {
                var feet = BlockPos.containing(origin).offset(side * (3 - offset % 3), 0, (i / 2) * 2 - offset / 3);
                mob.setPos(Vec3.atBottomCenterOf(feet));
                if (!level.getBlockState(feet.below()).isSolid() || !level.noCollision(mob)
                        || attackers.stream().anyMatch(other -> other.distanceToSqr(mob) < 0.9)) continue;
                mob.setTarget(prisoner != null && i == 0 && wave == 1 ? prisoner : player);
                if (level.addFreshEntity(mob)) attackers.add(mob);
                break;
            }
        }
    }

    void returnFromGate(ServerPlayer player, BlockPos pos) {
        if (active >= 0 || !pos.equals(GATE.south(2).below()) || !player.level().getBlockState(pos).is(Blocks.LODESTONE)) return;
        var level = player.level();
        var landing = new BlockPos(0, 96, 190);
        level.getChunkAt(landing);
        var target = Vec3.atBottomCenterOf(landing);
        if (level.getBlockState(landing.below()).isSolid()
                && level.noCollision(player, player.getBoundingBox().move(target.subtract(player.position())))) {
            player.teleportTo(level, target.x, target.y, target.z, java.util.Set.of(), 0, 0, false);
        }
    }

    private void endAttempt(CompoundTag seat) {
        for (var mob : attackers) mob.discard();
        attackers.clear();
        if (active >= 0) {
            captives[active].discard();
            captives[active] = null;
        }
        active = -1;
        warning = 0;
        seat.remove("soul");
    }

    void clear(CompoundTag seat) {
        endAttempt(seat);
        for (int i = 0; i < captives.length; i++) {
            if (captives[i] != null) captives[i].discard();
            captives[i] = null;
        }
    }
}
