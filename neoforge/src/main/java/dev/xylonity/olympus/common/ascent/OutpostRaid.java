package dev.xylonity.olympus.common.ascent;

import dev.xylonity.olympus.config.OlympusConfig;
import dev.xylonity.olympus.registry.OlympusBlocks;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Actors and construction supplies belong to a single attempt. */
final class OutpostRaid {
    private static final OlympusConfig CONFIG = OlympusConfig.INSTANCE;
    private static final BlockPos HOME = new BlockPos(-185, 96, 10);
    private static final Direction[] GATES = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
    private static final int[][] FRONTS = {{0}, {1, 3}, {2, 0}, {3, 2, 1}, {0, 1, 2, 3}};
    private final ServerBossEvent bar = new ServerBossEvent(UUID.randomUUID(), Component.empty(),
            BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
    private final List<Villager> villagers = new ArrayList<>();
    private final List<Mob> enemies = new ArrayList<>();
    private final int[] damage = new int[4];
    private ServerLevel level;
    private int wave;
    private int remaining;
    private int stock;
    private int ticks;
    private float strength;

    private static BlockPos gate(int index) {
        return HOME.relative(GATES[index], 3);
    }

    private static boolean wall(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).is(OlympusBlocks.BARRICADE.get());
    }

    // Only the itemless trial block may be removed, including after an interrupted save.
    private void removeWalls() {
        for (int i = 0; i < 4; i++) {
            damage[i] = 0;
            for (int y = 0; y < 2; y++) {
                var pos = gate(i).above(y);
                if (wall(level, pos)) level.removeBlock(pos, false);
            }
        }
    }

    void clear() {
        if (level == null) return;
        bar.removeAllPlayers();
        villagers.forEach(Mob::discard);
        enemies.forEach(Mob::discard);
        villagers.clear();
        enemies.clear();
        removeWalls();
        level = null;
    }

    void start(ServerPlayer p) {
        if (level != null) return;
        level = p.level();
        removeWalls();
        if (level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) {
            fail(p, "peaceful");
            return;
        }
        for (int i = -1; i <= 1; i++) {
            var villager = new Villager(EntityTypes.VILLAGER, level) {
                @Override public boolean shouldBeSaved() { return false; }
                @Override public boolean isPushable() { return false; }
                @Override public InteractionResult mobInteract(Player player, InteractionHand hand) {
                    return InteractionResult.SUCCESS;
                }
            };
            villager.setNoAi(true);
            villager.setPersistenceRequired();
            villager.setCanPickUpLoot(false);
            villager.setPos(Vec3.atBottomCenterOf(HOME.offset(i, 0, i == 0 ? 1 : -1)));
            villager.setYRot(180);
            if (!level.noCollision(villager) || !level.addFreshEntity(villager)) {
                fail(p, "blocked");
                return;
            }
            villagers.add(villager);
        }
        wave = 0;
        stock = 5;
        ticks = 0;
        prepare(p, CONFIG.raidBuildSeconds.get());
        bar.addPlayer(p);
    }

    private void prepare(ServerPlayer p, int seconds) {
        remaining = seconds * 20;
        bar.setColor(BossEvent.BossBarColor.YELLOW);
        bar.setProgress(1);
        bar.setName(Component.translatable("ascent.raid.prepare", wave + 1, seconds, stock));
        p.sendSystemMessage(Component.translatable("ascent.raid.build", stock));
        level.playSound(null, HOME, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 2, 0.75F);
    }

    void build(ServerPlayer p, BlockPos pos) {
        if (level == null || !p.getMainHandItem().isEmpty()) return;
        for (int i = 0; i < 4; i++) {
            var base = gate(i);
            var side = GATES[i].getClockWise();
            var foot = new BlockPos(pos.getX(), 96, pos.getZ());
            if (pos.getY() < 96 || pos.getY() > 97
                    || !(foot.equals(base.relative(side)) || foot.equals(base.relative(side.getOpposite())))
                    || !level.getBlockState(pos).is(OlympusBlocks.BRONZE_PLATE.get())) continue;
            if (stock == 0) {
                p.sendOverlayMessage(Component.translatable("ascent.raid.empty"));
                return;
            }
            var next = wall(level, base) ? base.above() : base;
            if (!level.isEmptyBlock(next) || !level.getEntities((Entity) null, new AABB(next), e -> e.isAlive() && e.blocksBuilding).isEmpty()) return;
            if (!level.setBlockAndUpdate(next, OlympusBlocks.BARRICADE.get().defaultBlockState())) return;
            damage[i] = 0;
            stock--;
            level.playSound(null, next, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.45F, 1.4F);
            level.sendParticles(ParticleTypes.WAX_ON, next.getX() + 0.5, next.getY() + 0.5, next.getZ() + 0.5,
                    22, 0.4, 0.5, 0.4, 0.05);
            return;
        }
    }

    private void fail(ServerPlayer p, String reason) {
        level.playSound(null, HOME, SoundEvents.SHIELD_BREAK.value(), SoundSource.BLOCKS, 2, 0.65F);
        p.sendSystemMessage(Component.translatable("ascent.raid." + reason));
        clear();
    }

    boolean tick(ServerPlayer p) {
        if (level == null) return false;
        if (villagers.stream().anyMatch(v -> !v.isAlive() || !HOME.closerToCenterThan(v.position(), 5))) {
            fail(p, "lost");
            return true;
        }
        if (level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) {
            fail(p, "peaceful");
            return true;
        }
        ticks++;
        if (remaining > 0) {
            if (ticks % 5 == 0) {
                bar.setName(Component.translatable("ascent.raid.prepare", wave + 1, (remaining + 19) / 20, stock));
                for (int lane : FRONTS[wave]) {
                    var at = Vec3.atCenterOf(gate(lane).relative(GATES[lane]));
                    level.sendParticles(ParticleTypes.FLAME, at.x, 96.2, at.z, 12, 0.35, 0.25, 0.35, 0.04);
                }
            }
            if (--remaining == 0) unleash(p);
            return true;
        }
        enemies.removeIf(Mob::isDeadOrDying);
        if (enemies.isEmpty()) {
            if (++wave == FRONTS.length) {
                level.playSound(null, HOME, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1, 1);
                for (var v : villagers) level.sendParticles(ParticleTypes.HAPPY_VILLAGER, v.getX(), 98, v.getZ(), 25, 0.4, 0.4, 0.4, 0.02);
                RegionTrials.reset(p, God.ARES, Pantheon.of(p).seat(God.ARES));
                Trials.advance(p, true);
            } else {
                stock = Math.min(8, stock + 3);
                villagers.forEach(v -> v.heal(4));
                prepare(p, CONFIG.raidRepairSeconds.get());
            }
            return true;
        }
        float health = 0;
        for (var mob : enemies) {
            if (mob.isRemoved() || !HOME.closerToCenterThan(mob.position(), 40)) {
                fail(p, "scattered");
                return true;
            }
            health += mob.getHealth();
            if (mob instanceof Breacher soldier) drive(soldier, p);
            if (ticks % 100 == 0) mob.setGlowingTag(true);
        }
        bar.setProgress(Math.min(1, health / strength));
        if (ticks % 5 == 0) {
            bar.setName(Component.translatable("ascent.raid.wave", wave + 1, enemies.size(), stock));
            p.sendOverlayMessage(Component.translatable("ascent.raid.health", hp(0), hp(1), hp(2)));
        }
        return true;
    }

    private int hp(int index) {
        return (int) Math.ceil(villagers.get(index).getHealth());
    }

    private static final class Breacher extends Zombie {
        final int lane;
        final boolean captain;
        int cooldown;
        boolean inside;

        Breacher(ServerLevel level, int lane, boolean captain) {
            super(level);
            this.lane = lane;
            this.captain = captain;
            if (captain) {
                setCustomName(Component.translatable("ascent.raid.captain"));
                setCustomNameVisible(true);
                getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(48);
                setHealth(48);
                OutpostRaid.equip(this, EquipmentSlot.HEAD, Items.GOLDEN_HELMET);
                OutpostRaid.equip(this, EquipmentSlot.CHEST, Items.GOLDEN_CHESTPLATE);
                OutpostRaid.equip(this, EquipmentSlot.MAINHAND, Items.IRON_AXE);
            }
        }

        // Navigation and attacks are ordered by the raid, even without line of sight to the house.
        @Override protected void registerGoals() {}
        @Override protected boolean isSunSensitive() { return false; }
        @Override public boolean shouldBeSaved() { return false; }
        @Override protected boolean shouldDropLoot(ServerLevel world) { return false; }
        @Override public boolean killedEntity(ServerLevel world, net.minecraft.world.entity.LivingEntity entity,
                                               net.minecraft.world.damagesource.DamageSource source) {
            return true; // No conversion of the three defenders.
        }
    }

    private static void equip(Mob mob, EquipmentSlot slot, net.minecraft.world.item.Item item) {
        mob.setItemSlot(slot, new ItemStack(item));
        mob.setDropChance(slot, 0);
    }

    private void unleash(ServerPlayer p) {
        var fronts = FRONTS[wave];
        strength = 0;
        for (int i = 0; i < 4 + 2 * wave; i++) {
            int lane = fronts[i % fronts.length];
            Mob mob;
            if (wave > 0 && i < wave) {
                mob = new Skeleton(EntityTypes.SKELETON, level) {
                    @Override public boolean shouldBeSaved() { return false; }
                    @Override protected boolean shouldDropLoot(ServerLevel world) { return false; }
                };
                equip(mob, EquipmentSlot.MAINHAND, Items.BOW);
                mob.setTarget(p);
            } else {
                mob = new Breacher(level, lane, wave == 4 && i == 4);
                if (wave >= 2 && i % 2 == 1) {
                    equip(mob, EquipmentSlot.HEAD, Items.CHAINMAIL_HELMET);
                    equip(mob, EquipmentSlot.MAINHAND, Items.STONE_SWORD);
                }
                mob.setTarget(villagers.get(i % 3));
            }
            mob.setCanPickUpLoot(false);
            mob.setPersistenceRequired();
            mob.skipDropExperience();
            var dir = GATES[lane];
            boolean placed = false;
            for (int j = 0; j < 12 && !placed; j++) {
                var spawn = HOME.relative(dir, 12 + j / 5).relative(dir.getClockWise(), (i / fronts.length + j) % 5 - 2);
                for (int y = 0; y <= 3; y++) {
                    var feet = spawn.above(y);
                    if (!level.getBlockState(feet.below()).isSolid()) continue;
                    mob.setPos(Vec3.atBottomCenterOf(feet));
                    if (!level.noCollision(mob) || enemies.stream().anyMatch(e -> e.distanceToSqr(mob) < 0.8)) continue;
                    if (level.addFreshEntity(mob)) {
                        enemies.add(mob);
                        strength += mob.getMaxHealth();
                        level.sendParticles(ParticleTypes.LARGE_SMOKE, mob.getX(), mob.getY() + 1, mob.getZ(), 25, 0.35, 0.7, 0.35, 0.05);
                        placed = true;
                    }
                    break;
                }
            }
            if (!placed) {
                fail(p, "blocked");
                return;
            }
        }
        level.playSound(null, HOME, SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 2, 1.15F - wave * 0.08F);
        bar.setColor(BossEvent.BossBarColor.RED);
        bar.setName(Component.translatable("ascent.raid.wave", wave + 1, enemies.size(), stock));
    }

    private void drive(Breacher mob, ServerPlayer p) {
        if (mob.cooldown > 0) mob.cooldown--;
        int lane = mob.lane;
        var door = gate(lane);
        var target = villagers.stream().min(java.util.Comparator.comparingDouble(v -> mob.distanceToSqr(v))).orElseThrow();
        if (HOME.closerToCenterThan(mob.position(), 3)) mob.inside = true;
        boolean sealed = !mob.inside && wall(level, door);
        var victim = !p.isCreative() && mob.isWithinMeleeAttackRange(p) && mob.hasLineOfSight(p) ? p : target;
        if (mob.isWithinMeleeAttackRange(victim) && mob.hasLineOfSight(victim)) {
            mob.getLookControl().setLookAt(victim, 45, 40);
            if (mob.cooldown == 0) {
                mob.swingForAttack(InteractionHand.MAIN_HAND);
                mob.doHurtTarget(level, victim);
                mob.cooldown = 24;
            }
            return;
        }
        if (sealed && door.closerToCenterThan(mob.position(), 2.1)) {
            mob.getNavigation().stop();
            mob.getLookControl().setLookAt(door.getX() + 0.5, 97, door.getZ() + 0.5);
            if (mob.cooldown == 0) {
                mob.swingForAttack(InteractionHand.MAIN_HAND);
                mob.cooldown = 22;
                var hit = wall(level, door.above()) ? door.above() : door;
                damage[lane] += mob.captain ? 3 : 1;
                level.playSound(null, hit, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.5F, 0.65F);
                level.sendParticles(ParticleTypes.CRIT, hit.getX() + 0.5, hit.getY() + 0.6, hit.getZ() + 0.5, 18, 0.5, 0.45, 0.5, 0.15);
                if (damage[lane] >= CONFIG.raidWallHits.get()) {
                    level.destroyBlock(hit, false);
                    damage[lane] = 0;
                }
            }
        } else if (ticks % 10 == 0) {
            mob.setTarget(target);
            mob.setAggressive(true);
            if (sealed) {
                var approach = Vec3.atBottomCenterOf(door.relative(GATES[lane]));
                mob.getNavigation().moveTo(approach.x, approach.y, approach.z, 1.15);
            } else {
                mob.getNavigation().moveTo(target, 1.1 + wave * 0.055);
            }
        }
    }
}
