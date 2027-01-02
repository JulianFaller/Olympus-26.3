package dev.xylonity.olympus.common.tartaros;

import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.config.OlympusConfig;
import dev.xylonity.olympus.registry.OlympusBlocks;
import dev.xylonity.olympus.registry.OlympusEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Region-bound enemies. Their windups use a locked position so a solo player can dodge. */
@EventBusSubscriber(modid = Olympus.MOD_ID)
public final class TartarosSentinel extends Monster {
    public enum Region {
        CHAINS(0, -192, 9, 30), SEA(192, 0, 12, 24),
        ABYSS(0, 192, 10, 40), BATTLEFIELD(-192, 0, 3, 18);

        final BlockPos center;
        final int range;
        final int warning;

        Region(int x, int z, int range, int warning) {
            center = new BlockPos(x, 96, z);
            this.range = range;
            this.warning = warning;
        }

        private boolean contains(Vec3 point) {
            return center.closerToCenterThan(point, 46);
        }

        private EntityType<TartarosSentinel> type() {
            return switch (this) {
                case CHAINS -> OlympusEntities.CHAIN_KEEPER.get();
                case SEA -> OlympusEntities.WRECK_DIVER.get();
                case ABYSS -> OlympusEntities.PRISON_SHADE.get();
                case BATTLEFIELD -> OlympusEntities.ASH_HOPLITE.get();
            };
        }
    }

    private java.util.UUID commander;
    private int chargeLife;
    private boolean raider;

    public void raid(ServerPlayer player) {
        commander = player.getUUID();
        raider = true;
        xpReward = 0;
        setTarget(player);
        refreshCharge();
    }

    public boolean isRaiderOf(ServerPlayer player) {
        return raider && player.getUUID().equals(commander);
    }

    public void leadCharge(ServerPlayer player) {
        commander = player.getUUID();
        setNoAi(true);
        setNoGravity(true);
        setGlowingTag(true);
        setYRot(-90);
        setYBodyRot(-90);
        refreshCharge();
    }

    public boolean isLeaderOf(ServerPlayer player) {
        return !raider && player.getUUID().equals(commander);
    }

    public void thrust() {
        swingForAttack(InteractionHand.MAIN_HAND);
    }

    public void refreshCharge() {
        chargeLife = 10;
    }

    @Override
    public boolean shouldBeSaved() {
        return commander == null && super.shouldBeSaved();
    }

    @Override
    public void tick() {
        if (commander != null && --chargeLife <= 0) {
            discard();
            return;
        }
        super.tick();
    }

    private final Region region;
    private int windup;
    private int recovery;
    private int flying;
    private Vec3 mark = Vec3.ZERO;

    public TartarosSentinel(EntityType<? extends Monster> type, Level level, Region region) {
        super(type, level);
        this.region = region;
        var config = OlympusConfig.INSTANCE;
        int health = switch (region) {
            case CHAINS -> config.keeperHealth.get();
            case SEA -> config.diverHealth.get();
            case ABYSS -> config.shadeHealth.get();
            case BATTLEFIELD -> config.ashGuardHealth.get();
        };
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        setHealth(getMaxHealth());
        xpReward = 6;
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(switch (region) {
            case CHAINS -> Items.IRON_CHAIN;
            case SEA -> Items.TRIDENT;
            case ABYSS -> Items.SOUL_LANTERN;
            case BATTLEFIELD -> Items.IRON_SPEAR;
        }));
        setDropChance(EquipmentSlot.MAINHAND, 0);
        if (region == Region.BATTLEFIELD) {
            setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
            setDropChance(EquipmentSlot.OFFHAND, 0);
        }
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MOVEMENT_SPEED, 0.26).add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void registerGoals() {
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (commander != null && !raider) return false;
        Vec3 origin = source.getSourcePosition();
        if (region == Region.BATTLEFIELD && recovery == 0 && origin != null && !source.is(DamageTypeTags.BYPASSES_SHIELD)
                && Vec3.directionFromRotation(0, yBodyRot).dot(origin.subtract(position()).horizontal().normalize()) > 0.5) {
            playSound(SoundEvents.SHIELD_BLOCK.value(), 0.8F, 0.9F);
            return false;
        }
        return super.hurtServer(level, source, damage);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (recovery > 0) recovery--;
        LivingEntity target = getTarget();
        if (!region.contains(position())) {
            clearAction();
            setTarget(null);
            if (tickCount % 20 == 0) {
                getNavigation().moveTo(region.center.getX(), 96, region.center.getZ(), 1);
            }
            return;
        }
        if (target == null || !target.isAlive() || !region.contains(target.position()) || !canAttack(target)) {
            clearAction();
            getNavigation().stop();
            setTarget(null);
            return;
        }
        if (flying > 0) {
            Vec3 delta = mark.subtract(position());
            move(MoverType.SELF, delta.scale(1.0 / flying));
            if (--flying == 0) {
                if (distanceToSqr(target) <= 3 && hasLineOfSight(target)) {
                    strike(level, target, OlympusConfig.INSTANCE.shadeStrike.get());
                }
                clearAction();
                recovery = 40;
            }
            return;
        }
        if (recovery > 0) return;
        if (windup == 0) {
            getLookControl().setLookAt(target, 35, 35);
            if (distanceToSqr(target) > region.range * region.range || !hasLineOfSight(target)) {
                if (tickCount % 10 == 0) getNavigation().moveTo(target, 1);
                return;
            }
            getNavigation().stop();
            mark = target.position();
            lookAt(target, 180, 90);
            setYBodyRot(getYRot());
            windup = region.warning;
            setGlowingTag(true);
            if (region == Region.BATTLEFIELD) startUsingItem(InteractionHand.OFF_HAND);
        }
        if (region == Region.SEA && !hasLineOfSight(target)) {
            clearAction();
            recovery = 20;
            return;
        }
        if (windup % 5 == 0) {
            Vec3 line = mark.subtract(position());
            for (int i = 1; i <= 12; i++) {
                Vec3 p = position().add(line.scale(i / 12.0)).add(0, 0.7, 0);
                level.sendParticles(region == Region.SEA ? ParticleTypes.BUBBLE_POP : ParticleTypes.ELECTRIC_SPARK,
                        p.x, p.y, p.z, 1, 0.025, 0.025, 0.025, 0);
            }
        }
        if (--windup > 0) return;
        clearAction();
        swingForAttack(InteractionHand.MAIN_HAND);
        var config = OlympusConfig.INSTANCE;
        recovery = 40;
        switch (region) {
            case CHAINS, BATTLEFIELD -> {
                Vec3 direction = mark.subtract(position()).normalize();
                Vec3 delta = target.position().subtract(position());
                double along = delta.dot(direction);
                if (along > 0 && along <= region.range && delta.subtract(direction.scale(along)).lengthSqr() < 1.5
                        && hasLineOfSight(target)) {
                    strike(level, target, region == Region.CHAINS ? config.keeperStrike.get() : config.ashGuardStrike.get());
                }
                if (region == Region.BATTLEFIELD) recovery = 60;
            }
            case SEA -> pull(level, target, config.diverPull.get());
            case ABYSS -> {
                flying = 10;
                setNoGravity(true);
                recovery = 0;
            }
        }
    }

    private void clearAction() {
        windup = 0;
        flying = 0;
        setGlowingTag(false);
        if (region == Region.ABYSS) setNoGravity(false);
        if (isUsingItem()) stopUsingItem();
    }

    private void strike(ServerLevel level, LivingEntity target, int damage) {
        target.hurtServer(level, level.damageSources().mobAttack(this), damage);
    }

    private void pull(ServerLevel level, LivingEntity target, int range) {
        if (distanceToSqr(target) > region.range * region.range || target.isPassenger()) return;
        Vec3 step = position().subtract(target.position()).horizontal().normalize().scale(0.25);
        Vec3 offset = Vec3.ZERO;
        for (int i = 0; i < range * 4; i++) {
            Vec3 next = offset.add(step);
            Vec3 feet = target.position().add(next);
            if (distanceToSqr(feet) < 1 || !level.noCollision(target, target.getBoundingBox().move(next))
                    || level.isEmptyBlock(BlockPos.containing(feet).below())) break;
            offset = next;
        }
        Vec3 result = target.position().add(offset);
        if (offset.lengthSqr() > 0) target.teleportTo(result.x, result.y, result.z);
    }

    @SubscribeEvent
    public static void spawn(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != TartarosWorld.KEY
                || level.getGameTime() % OlympusConfig.INSTANCE.tartarosSpawnInterval.get() != 0
                || level.getDifficulty() == Difficulty.PEACEFUL || !level.getGameRules().get(GameRules.SPAWN_MOBS)) return;
        for (Region area : Region.values()) {
            var player = level.players().stream().filter(p -> p.isAlive() && !p.isSpectator() && !p.isCreative()
                    && area.contains(p.position())).findFirst().orElse(null);
            if (player == null) continue;
            int active = level.getEntitiesOfClass(TartarosSentinel.class, new AABB(area.center).inflate(64),
                    mob -> mob.region == area).size();
            int amount = Math.min(1 + level.getRandom().nextInt(2), OlympusConfig.INSTANCE.tartarosRegionCap.get() - active);
            BlockPos group = null;
            for (int attempt = 0; amount > 0 && attempt < 20; attempt++) {
                BlockPos base = group == null ? player.blockPosition() : group;
                int spread = group == null ? 46 : 4;
                int x = base.getX() + level.getRandom().nextIntBetweenInclusive(-spread, spread);
                int z = base.getZ() + level.getRandom().nextIntBetweenInclusive(-spread, spread);
                if (Math.min(Math.abs(x), Math.abs(z)) < 6 || !level.hasChunkAt(x, z)) continue;
                BlockPos ground = new BlockPos(x, 99, z);
                while (ground.getY() > 95 && level.isEmptyBlock(ground)) ground = ground.below();
                BlockPos feet = ground.above();
                var floor = level.getBlockState(ground);
                if (!floor.is(switch (area) {
                    case CHAINS -> OlympusBlocks.LIMESTONE.get();
                    case SEA -> OlympusBlocks.SALTSTONE.get();
                    case ABYSS -> OlympusBlocks.PRISON_STONE.get();
                    case BATTLEFIELD -> OlympusBlocks.ASH_BRICKS.get();
                })) continue;
                if (!area.contains(Vec3.atBottomCenterOf(feet)) || !feet.closerToCenterThan(player.position(), 48)
                        || level.players().stream().anyMatch(p -> !p.isSpectator() && feet.closerToCenterThan(p.position(), 24))) continue;
                TartarosSentinel mob = area.type().create(level, EntitySpawnReason.NATURAL);
                if (mob == null) break;
                mob.setPos(Vec3.atBottomCenterOf(feet));
                if (level.noCollision(mob) && level.addFreshEntity(mob)) {
                    group = feet;
                    amount--;
                }
            }
        }
    }
}
