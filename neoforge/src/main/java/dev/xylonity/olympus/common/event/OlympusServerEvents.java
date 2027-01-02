package dev.xylonity.olympus.common.event;

import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.common.ascent.DivineArmor;
import dev.xylonity.olympus.network.payload.DamageNumberPayload;
import dev.xylonity.olympus.network.payload.DamageNumberPayload.Kind;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.minecraft.world.damagesource.DamageTypes;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.common.util.FakePlayer;
import dev.xylonity.olympus.common.effect.InvisibilityOfHadesEffect;
import dev.xylonity.olympus.common.entity.HydraEntity;
import dev.xylonity.olympus.common.entity.SirenEntity;
import dev.xylonity.olympus.common.effect.PetrifiedEffect;
import dev.xylonity.olympus.common.item.MedusaHeadItem;
import dev.xylonity.olympus.registry.OlympusAttachments;
import dev.xylonity.olympus.common.entity.HarpyEntity;
import dev.xylonity.olympus.common.util.ArtemisArrow;
import dev.xylonity.olympus.common.item.BracersOfZeusItem;
import dev.xylonity.olympus.common.item.AresHelmetItem;
import dev.xylonity.olympus.common.item.AresShieldItem;
import dev.xylonity.olympus.common.item.AmuletOfHadesItem;
import dev.xylonity.olympus.common.item.HelmetOfHadesItem;
import dev.xylonity.olympus.common.item.HermesSandalsItem;
import dev.xylonity.olympus.common.item.InstrumentsOfHephaestusItem;
import dev.xylonity.olympus.common.item.PersephoneCupItem;
import dev.xylonity.olympus.common.item.PoseidonCrownItem;
import dev.xylonity.olympus.common.item.SpearOfAresItem;
import dev.xylonity.olympus.common.item.ability.BidentMinionAbility;
import dev.xylonity.olympus.config.OlympusConfig;
import dev.xylonity.olympus.registry.OlympusDamageTypes;
import dev.xylonity.olympus.registry.OlympusEntities;
import dev.xylonity.olympus.registry.OlympusItems;
import dev.xylonity.olympus.registry.OlympusParticles;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.fish.WaterAnimal;
import net.minecraft.world.entity.monster.zombie.Drowned;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.enchanting.EnchantedEntityLootEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = Olympus.MOD_ID)
public final class OlympusServerEvents {
    private static final TagKey<Item> KEEP_ON_DEATH = TagKey.create(Registries.ITEM, Olympus.of("keep_on_death"));
    private static final String TAG_WORN_ARMOR = "olympus_worn_armor";
    private static final String TAG_KEPT_ITEMS = "olympus_kept_items";
    private static final Map<UUID, Map<Holder<MobEffect>, Integer>> MANAGED_PASSIVE_EFFECTS = new HashMap<>();

    @SubscribeEvent
    public static void onAresShieldAnvilRepair(final AnvilUpdateEvent event) {
        if (!event.getLeft().is(OlympusItems.ARES_SHIELD.get())
                || !event.getRight().is(net.minecraft.world.item.Items.GOLD_BLOCK)
                || event.getOutput().isEmpty()) {
            return;
        }

        final ItemStack output = event.getOutput();
        output.remove(net.minecraft.core.component.DataComponents.REPAIR_COST);
        event.setOutput(output);
        event.setXpCost(0);
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(final PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            AmuletOfHadesItem.onDimensionChanged(player);
            AresHelmetItem.clearLaunchFallProtection(player);
        }
    }

    @SubscribeEvent
    public static void onEquipmentChanged(LivingEquipmentChangeEvent event) {
        DivineArmor.equipmentChanged(event);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void rememberWornArmor(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        // Drops no longer carry their original slot. Only use this snapshot to match actual drops.
        var worn = new ArrayList<ItemStack>();
        for (var slot : net.minecraft.world.entity.EquipmentSlot.VALUES) {
            var stack = player.getItemBySlot(slot);
            if (stack.getItem() instanceof DivineArmor piece && slot == piece.type.getSlot()) worn.add(stack);
        }
        player.getPersistentData().remove(TAG_WORN_ARMOR);
        if (!worn.isEmpty()) {
            var ops = player.registryAccess().createSerializationContext(NbtOps.INSTANCE);
            player.getPersistentData().store(TAG_WORN_ARMOR, ItemStack.CODEC.listOf(), ops, worn);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onPlayerDrops(final LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        final List<ItemStack> keptItems = new ArrayList<>();
        final var ops = player.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        player.getPersistentData().read(TAG_KEPT_ITEMS, ItemStack.CODEC.listOf(), ops).ifPresent(keptItems::addAll);

        final Iterator<ItemEntity> iterator = event.getDrops().iterator();
        while (iterator.hasNext()) {
            final ItemEntity drop = iterator.next();
            final ItemStack stack = drop.getItem();
            if (!stack.isEmpty() && stack.is(KEEP_ON_DEATH)
                    && (!(stack.getItem() instanceof DivineArmor piece) || piece.belongsTo(player, stack))) {
                keptItems.add(stack.copy());
                iterator.remove();
            }
        }

        if (!keptItems.isEmpty()) {
            player.getPersistentData().store(TAG_KEPT_ITEMS, ItemStack.CODEC.listOf(), ops, keptItems);
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(final PlayerEvent.Clone event) {
        if (!event.isWasDeath() || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        final var ops = player.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        final List<ItemStack> keptItems = event.getOriginal().getPersistentData()
                .read(TAG_KEPT_ITEMS, ItemStack.CODEC.listOf(), ops)
                .orElse(List.of());
        var worn = event.getOriginal().getPersistentData().read(TAG_WORN_ARMOR, ItemStack.CODEC.listOf(), ops)
                .orElse(List.of());
        event.getOriginal().getPersistentData().remove(TAG_WORN_ARMOR);
        event.getOriginal().getPersistentData().remove(TAG_KEPT_ITEMS);
        player.getPersistentData().remove(TAG_KEPT_ITEMS);

        for (final ItemStack stack : keptItems) {
            if (stack.getItem() instanceof DivineArmor piece && player.getItemBySlot(piece.type.getSlot()).isEmpty()
                    && worn.stream().anyMatch(original -> ItemStack.matches(original, stack))) {
                player.setItemSlot(piece.type.getSlot(), stack);
                continue;
            }
            if (!stack.isEmpty() && !player.getInventory().add(stack)) {
                player.level().addFreshEntity(new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), stack));
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(final PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            MANAGED_PASSIVE_EFFECTS.remove(player.getUUID());
            AmuletOfHadesItem.clearPendingDimensionSync(player);
            PoseidonCrownItem.clearWaterBoost(player);
            AresHelmetItem.clearLaunchCharge(player);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(final ServerStoppedEvent event) {
        MANAGED_PASSIVE_EFFECTS.clear();
        AmuletOfHadesItem.clearAllPendingDimensionSyncs();
        AresHelmetItem.clearAllState();
        PoseidonCrownItem.clearAllState();
    }

    @SubscribeEvent
    public static void registerAttributes(final EntityAttributeCreationEvent event) {
        OlympusEntities.registerAttributes(event);
        event.put(OlympusEntities.HARPY.get(), HarpyEntity.createAttributes().build());
        event.put(OlympusEntities.ELITE_HARPY.get(), HarpyEntity.createEliteAttributes().build());
    }

    @SubscribeEvent
    public static void registerSpawnPlacements(final RegisterSpawnPlacementsEvent event) {
        event.register(OlympusEntities.CURSED_HOPLITE.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkSurfaceMonstersSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(OlympusEntities.SIREN.get(), SpawnPlacementTypes.IN_WATER,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, SirenEntity::checkSirenSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(OlympusEntities.HARPY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkAnyLightMonsterSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(OlympusEntities.ELITE_HARPY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkAnyLightMonsterSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    @SubscribeEvent
    public static void onItemAttributeModifiers(final ItemAttributeModifierEvent event) {
        final ItemStack stack = event.getItemStack();
        if (stack.getItem() instanceof DivineArmor armor) {
            armor.addAttributes(event);
        }
        else if (stack.is(OlympusItems.POSEIDON_TRIDENT.get())) {
            event.replaceModifier(
                    Attributes.ATTACK_DAMAGE,
                    new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, OlympusConfig.INSTANCE.poseidonTridentAttackDamageBonus.get(), AttributeModifier.Operation.ADD_VALUE),
                    EquipmentSlotGroup.MAINHAND
            );
            event.replaceModifier(
                    NeoForgeMod.SWIM_SPEED,
                    new AttributeModifier(Olympus.of("poseidon_trident_swim_speed"), OlympusConfig.INSTANCE.poseidonTridentSwimSpeedBonus.get(), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
                    EquipmentSlotGroup.HAND
            );

        }
        else if (stack.is(OlympusItems.SPEAR_OF_ARES.get())) {
            event.replaceModifier(
                    Attributes.ATTACK_DAMAGE,
                    new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, OlympusConfig.INSTANCE.aresSpearAttackDamageBonus.get(), AttributeModifier.Operation.ADD_VALUE),
                    EquipmentSlotGroup.MAINHAND
            );

        }

    }

    @SubscribeEvent
    public static void onLivingIncomingDamage(final LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && HelmetOfHadesItem.isEquipped(player)
                && player.level().dimension() == Level.NETHER
                && OlympusConfig.INSTANCE.helmetOfHadesFireResistanceEnabled.get()
                && event.getSource().is(DamageTypeTags.IS_FIRE)) {
            event.setCanceled(true);
            return;
        }

        if (!OlympusConfig.INSTANCE.persephoneCupDamageAppliesToWeapons.get() || !(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }

        // Applies the extra damage given by the cup to the weapon in use
        final ItemStack weapon = event.getSource().getWeaponItem();
        final boolean isDirectAttack = event.getSource().is(DamageTypeTags.IS_PLAYER_ATTACK);
        final boolean isRangedWeaponAttack = event.getSource().getDirectEntity() != player && weapon != null && !weapon.isEmpty();
        if (!isDirectAttack && !isRangedWeaponAttack) {
            return;
        }

        final float damage = PersephoneCupItem.getEquippedDamageBonus(player);
        if (damage > 0) {
            event.setAmount(event.getAmount() + damage);
        }

    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onAegisBlock(final LivingShieldBlockEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !event.getOriginalBlock()
                || !event.getBlocked() || event.getBlockedDamage() <= 0
                || !player.getUseItem().is(OlympusItems.AEGIS_SHIELD.get())
                || !(event.getDamageSource().getDirectEntity() instanceof Mob attacker)
                || !MedusaHeadItem.canPetrify(player, attacker, true)) return;

        long now = player.level().getGameTime();
        if (now < player.getData(OlympusAttachments.AEGIS_READY_AT)) return;
        var config = OlympusConfig.INSTANCE;
        if (PetrifiedEffect.apply(player.level(), player, attacker, config.aegisPetrifyTicks.get())) {
            player.setData(OlympusAttachments.AEGIS_READY_AT, now + 20L * config.aegisCooldownSeconds.get());
            player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("olympus.aegis.hit",
                    attacker.getDisplayName(), config.aegisCooldownSeconds.get()));
        }
    }

    @SubscribeEvent
    public static void onAresShieldBlock(final LivingShieldBlockEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || !event.getOriginalBlock()
                || !event.getBlocked()
                || !player.getItemBlockingWith().is(OlympusItems.ARES_SHIELD.get())) {
            return;
        }

        // Ares' shield never loses durability from ordinary blocking.
        event.setShieldDamage(0);
        if (event.getBlockedDamage() > 0.0F) {
            dev.xylonity.olympus.common.ascent.Trials.count(player, "block", "hit");
            final int strengthTicks = OlympusConfig.secondsToTicks(OlympusConfig.INSTANCE.aresShieldStrengthSeconds.get());
            if (strengthTicks > 0) {
                player.addEffect(new MobEffectInstance(
                        MobEffects.STRENGTH,
                        strengthTicks,
                        OlympusConfig.INSTANCE.aresShieldStrengthLevel.get() - 1,
                        false,
                        true,
                        true
                ));
            }
        }
    }

    @SubscribeEvent
    public static void onAresShieldKnockBack(final LivingKnockBackEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && player.isBlocking()
                && player.getItemBlockingWith().is(OlympusItems.ARES_SHIELD.get())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLivingDamagePre(final LivingDamageEvent.Pre event) {
        if (event.getEntity() instanceof HydraEntity hydra) {
            event.setNewDamage(hydra.clampHeadDamage(event.getSource(), event.getNewDamage()));
            return;
        }

        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        if (AresHelmetItem.hasLaunchFallProtection(player) && event.getSource().is(DamageTypeTags.IS_FALL)) {
            event.setNewDamage(0);
            AresHelmetItem.clearLaunchFallProtection(player);
            return;
        }

        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) || event.getNewDamage() < player.getHealth() + player.getAbsorptionAmount()) {
            return;
        }

        // Prevents the player from dying on a mortal hit if the helmet or the cup are present
        if (AresShieldItem.tryActivateTotem(player)
                || HelmetOfHadesItem.tryActivateAbility(player)
                || PersephoneCupItem.tryActivateAbility(player)) {
            event.setNewDamage(0);
        }
    }

    @SubscribeEvent
    public static void onLivingChangeTarget(final LivingChangeTargetEvent event) {
        final LivingEntity target = event.getNewAboutToBeSetTarget();
        // Clears the current target when the invisibility of hades status effect is applied
        if (target != null && InvisibilityOfHadesEffect.preventsTargeting(target)) {
            event.setNewAboutToBeSetTarget(null);
            return;
        }

        if (target instanceof ServerPlayer player && event.getEntity() instanceof Mob mob) {
            final boolean protectedByHadesHelmet = HelmetOfHadesItem.isEquipped(player) && mob.level().dimension() == Level.NETHER && OlympusConfig.INSTANCE.helmetOfHadesNetherMobsIgnoreEnabled.get();
            final boolean protectedByPoseidonCrown = PoseidonCrownItem.isEquipped(player) && isSeaMob(mob) && OlympusConfig.INSTANCE.poseidonCrownSeaMobsIgnoreEnabled.get();
            if (protectedByHadesHelmet || protectedByPoseidonCrown) {
                event.setNewAboutToBeSetTarget(null);
            }
        }

    }

    @SubscribeEvent
    public static void onMobEffectApplicable(final MobEffectEvent.Applicable event) {
        if (event.getEntity() instanceof ServerPlayer player
                && PoseidonCrownItem.isEquipped(player)
                && OlympusConfig.INSTANCE.poseidonCrownMiningFatigueImmunityEnabled.get()
                && event.getEffectInstance().is(MobEffects.MINING_FATIGUE)) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }

    private static boolean isSeaMob(final Mob mob) {
        final MobCategory category = mob.getType().getCategory();
        return mob instanceof WaterAnimal
                || mob instanceof Drowned
                || mob instanceof Guardian
                || mob instanceof SirenEntity
                || category == MobCategory.WATER_CREATURE
                || category == MobCategory.WATER_AMBIENT
                || category == MobCategory.UNDERGROUND_WATER_CREATURE
                || category == MobCategory.AXOLOTLS;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLivingDeath(final LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (BidentMinionAbility.isMinion(event.getEntity())) {
            return;
        }

        // Spawns a soul if the cup is equipped
        if (event.getEntity() instanceof Mob defeatedMob) {
            PersephoneCupItem.spawnSoulOnKill(defeatedMob, player);
        }

        // Charges the spear of ares active ability
        SpearOfAresItem.chargeSpecialAbilityForKill(player, event.getSource());
        // Reduces the instruments of hephaestus repair cooldown
        InstrumentsOfHephaestusItem.reduceCooldownOnKill(player);
    }

    @SubscribeEvent
    public static void onLivingFall(final LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && HelmetOfHadesItem.isEquipped(player)
                && OlympusConfig.INSTANCE.helmetOfHadesFallImmunityEnabled.get()
                && player.level().dimension() == Level.NETHER) {
            event.setCanceled(true);
            return;
        }

        // If the spear of ares active ability is active, cancels the damage
        if (event.getEntity() instanceof ServerPlayer player && SpearOfAresItem.handleSpecialLanding(player, event.getDistance())) {
            event.setCanceled(true);
            AresHelmetItem.clearLaunchFallProtection(player);
            return;
        }

        if (event.getEntity() instanceof ServerPlayer player && AresHelmetItem.hasLaunchFallProtection(player)) {
            event.setCanceled(true);
            AresHelmetItem.clearLaunchFallProtection(player);
            return;
        }

        if (event.getEntity() instanceof ServerPlayer player
                && PoseidonCrownItem.isEquipped(player)
                && OlympusConfig.INSTANCE.poseidonCrownFallImmunityEnabled.get()
                && event.getDistance() > 3.0F) {
            event.setCanceled(true);
            final ServerLevel level = (ServerLevel) player.level();
            final double x = player.getX();
            final double y = player.getY() + 0.08D;
            final double z = player.getZ();
            level.sendParticles(OlympusParticles.TRIDENT_SPLASH_OF_WATER.get(), x, y, z, 0, 2.2D, 0, 0, 1);
            level.sendParticles(OlympusParticles.TRIDENT_WATER_DROP.get(), x, y + 0.15D, z, 24, 0.32D, 0.2D, 0.32D, 0.28D);
            level.sendParticles(ParticleTypes.BUBBLE, x, y, z, 12, 0.35D, 0.08D, 0.35D, 0.12D);
            level.playSound(null, x, y, z, SoundEvents.PLAYER_SPLASH, SoundSource.PLAYERS, 0.8F, 1.0F);
        }

    }

    @SubscribeEvent
    public static void onPlayerTick(final PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            AmuletOfHadesItem.restoreCooldownIfNeeded(player);
            HermesSandalsItem.rechargeExtraJumps(player);
            SpearOfAresItem.updateSpecialFall(player);
            AresHelmetItem.updateLaunchFallProtection(player);
            PoseidonCrownItem.updateWaterBoost(player);
            AresHelmetItem.updateLaunchCharge(player);
            final boolean aresHelmetEquipped = AresHelmetItem.isEquipped(player);
            final boolean crownEquipped = PoseidonCrownItem.isEquipped(player);
            final boolean crownInWater = crownEquipped && player.isInWater();
            final boolean hadesHelmetInNether = HelmetOfHadesItem.isEquipped(player) && player.level().dimension() == Level.NETHER;

            if (crownEquipped && OlympusConfig.INSTANCE.poseidonCrownMiningFatigueImmunityEnabled.get()) {
                player.removeEffect(MobEffects.MINING_FATIGUE);
            }

            final var maxHealth = player.getAttribute(Attributes.MAX_HEALTH);
            if (maxHealth != null) {
                setConditionalHealthBonus(maxHealth, new AttributeModifier(Olympus.of("poseidon_crown_water_health"), OlympusConfig.INSTANCE.poseidonCrownBonusHealth.get(), AttributeModifier.Operation.ADD_VALUE), crownInWater);
                setConditionalHealthBonus(maxHealth, new AttributeModifier(Olympus.of("hades_helmet_nether_health"), OlympusConfig.INSTANCE.helmetOfHadesBonusHealth.get(), AttributeModifier.Operation.ADD_VALUE), hadesHelmetInNether);
            }

            applyOrClearPassiveEffect(player, MobEffects.WATER_BREATHING,
                    crownEquipped && OlympusConfig.INSTANCE.poseidonCrownWaterBreathingEnabled.get() ? 0 : -1);
            applyOrClearPassiveEffect(player, MobEffects.DOLPHINS_GRACE,
                    crownEquipped && OlympusConfig.INSTANCE.poseidonCrownDolphinsGraceEnabled.get() ? 0 : -1);

            int regenAmplifier = -1;
            if (crownInWater && OlympusConfig.INSTANCE.poseidonCrownRegenerationEnabled.get()) {
                regenAmplifier = Math.max(regenAmplifier, OlympusConfig.INSTANCE.poseidonCrownRegenerationLevel.get() - 1);
            }
            if (hadesHelmetInNether && OlympusConfig.INSTANCE.helmetOfHadesRegenerationEnabled.get()) {
                regenAmplifier = Math.max(regenAmplifier, OlympusConfig.INSTANCE.helmetOfHadesRegenerationLevel.get() - 1);
            }
            if (aresHelmetEquipped && OlympusConfig.INSTANCE.aresHelmetRegenerationEnabled.get()) {
                regenAmplifier = Math.max(regenAmplifier, OlympusConfig.INSTANCE.aresHelmetRegenerationLevel.get() - 1);
            }
            applyOrClearPassiveEffect(player, MobEffects.REGENERATION, regenAmplifier);

            int strengthAmplifier = -1;
            if (crownInWater && OlympusConfig.INSTANCE.poseidonCrownStrengthEnabled.get()) {
                strengthAmplifier = Math.max(strengthAmplifier, OlympusConfig.INSTANCE.poseidonCrownStrengthLevel.get() - 1);
            }
            if (hadesHelmetInNether && OlympusConfig.INSTANCE.helmetOfHadesStrengthEnabled.get()) {
                strengthAmplifier = Math.max(strengthAmplifier, OlympusConfig.INSTANCE.helmetOfHadesStrengthLevel.get() - 1);
            }
            if (aresHelmetEquipped && OlympusConfig.INSTANCE.aresHelmetStrengthEnabled.get()) {
                strengthAmplifier = Math.max(strengthAmplifier, OlympusConfig.INSTANCE.aresHelmetStrengthLevel.get() - 1);
            }
            applyOrClearPassiveEffect(player, MobEffects.STRENGTH, strengthAmplifier);

            applyOrClearPassiveEffect(player, MobEffects.SPEED,
                    aresHelmetEquipped && OlympusConfig.INSTANCE.aresHelmetSpeedEnabled.get()
                            ? OlympusConfig.INSTANCE.aresHelmetSpeedLevel.get() - 1 : -1);
            applyOrClearPassiveEffect(player, MobEffects.JUMP_BOOST,
                    aresHelmetEquipped && OlympusConfig.INSTANCE.aresHelmetJumpBoostEnabled.get()
                            ? OlympusConfig.INSTANCE.aresHelmetJumpBoostLevel.get() - 1 : -1);
            applyOrClearPassiveEffect(player, MobEffects.SATURATION,
                    crownInWater && OlympusConfig.INSTANCE.poseidonCrownSaturationEnabled.get() ? 0 : -1);
        }

    }

    private static void setConditionalHealthBonus(final net.minecraft.world.entity.ai.attributes.AttributeInstance attribute, final AttributeModifier modifier, final boolean enabled) {
        if (enabled) {
            if (!attribute.hasModifier(modifier.id())) {
                attribute.addTransientModifier(modifier);
            }
        }
        else {
            attribute.removeModifier(modifier.id());
        }
    }

    private static void applyOrClearPassiveEffect(final ServerPlayer player, final Holder<MobEffect> effect, final int amplifier) {
        if (amplifier >= 0) {
            maintainPassiveEffect(player, effect, amplifier);
        }
        else {
            clearManagedPassiveEffect(player, effect);
        }
    }

    private static boolean isManagedEffectInstance(final MobEffectInstance instance, final int expectedAmplifier) {
        return instance != null
                && instance.isAmbient()
                && !instance.isVisible()
                && instance.getDuration() <= 60
                && instance.getAmplifier() == expectedAmplifier;
    }

    private static void maintainPassiveEffect(final ServerPlayer player, final Holder<MobEffect> effect, final int amplifier) {
        final Map<Holder<MobEffect>, Integer> managed = MANAGED_PASSIVE_EFFECTS.computeIfAbsent(player.getUUID(), id -> new HashMap<>());
        final MobEffectInstance current = player.getEffect(effect);
        final Integer previousAmplifier = managed.get(effect);

        if (current == null) {
            player.addEffect(new MobEffectInstance(effect, 60, amplifier, true, false, true));
            managed.put(effect, amplifier);
            return;
        }

        if (previousAmplifier != null && isManagedEffectInstance(current, previousAmplifier)) {
            if (current.getAmplifier() > amplifier) {
                player.removeEffect(effect);
                player.addEffect(new MobEffectInstance(effect, 60, amplifier, true, false, true));
                managed.put(effect, amplifier);
            }
            else if (current.getDuration() <= 20 || current.getAmplifier() != amplifier) {
                player.addEffect(new MobEffectInstance(effect, 60, amplifier, true, false, true));
                managed.put(effect, amplifier);
            }
            return;
        }

        if (isManagedEffectInstance(current, amplifier)) {
            managed.put(effect, amplifier);
            if (current.getDuration() <= 20) {
                player.addEffect(new MobEffectInstance(effect, 60, amplifier, true, false, true));
            }
            return;
        }

        if (current.getAmplifier() < amplifier || (current.getAmplifier() == amplifier && current.getDuration() <= 20)) {
            player.addEffect(new MobEffectInstance(effect, 60, amplifier, true, false, true));
            managed.put(effect, amplifier);
        }
        else {
            managed.remove(effect);
        }
    }

    private static void clearManagedPassiveEffect(final ServerPlayer player, final Holder<MobEffect> effect) {
        final Map<Holder<MobEffect>, Integer> managed = MANAGED_PASSIVE_EFFECTS.get(player.getUUID());
        if (managed == null) {
            return;
        }
        final Integer managedAmplifier = managed.remove(effect);
        if (managed.isEmpty()) {
            MANAGED_PASSIVE_EFFECTS.remove(player.getUUID());
        }
        if (managedAmplifier == null) {
            return;
        }
        final MobEffectInstance current = player.getEffect(effect);
        if (isManagedEffectInstance(current, managedAmplifier)) {
            player.removeEffect(effect);
        }
    }

    public static boolean crossesWarningThreshold(int max, int damage, int nextDamage) {
        return nextDamage < max && 10L * (max - nextDamage) < max && 10L * (max - damage) >= max;
    }

    public static void warnDurability(ServerPlayer player, ItemStack stack, int damage) {
        if (crossesWarningThreshold(stack.getMaxDamage(), stack.getDamageValue(), damage)
                && Olympus.MOD_ID.equals(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace())) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("olympus.wear", stack.getHoverName()), true);
        }
    }

    @SubscribeEvent
    public static void channeling(net.neoforged.neoforge.event.entity.EntityStruckByLightningEvent event) {
        var bolt = event.getLightning();
        if (bolt.getPersistentData().getBooleanOr("olympus:channeling", false) && bolt.getCause() != null
                && !AbilityTargets.allowed(bolt.getCause(), event.getEntity(), OlympusConfig.INSTANCE.channelingFriendlyFire)) {
            event.setCanceled(true);
        }
    }

    private record Critical(int target, int tick) {}
    private static final java.util.Map<ServerPlayer, Critical> CRITICAL = new java.util.WeakHashMap<>();

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public static void critical(CriticalHitEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (event.isCriticalHit()) CRITICAL.put(player, new Critical(event.getTarget().getId(), player.tickCount));
            else CRITICAL.remove(player);
        }
    }

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public static void healing(LivingHealEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !(player instanceof FakePlayer) && player.isAlive()) {
            float amount = Math.min(event.getAmount(), player.getMaxHealth() - player.getHealth());
            if (amount > 0) PacketDistributor.sendToPlayer(player, new DamageNumberPayload(amount, true, Kind.HEAL));
        }
    }

    @SubscribeEvent
    public static void onLivingDamagePost(final LivingDamageEvent.Post event) {
        if (event.getHealthDamage() > 0) {
            var damage = event.getSource();
            Kind kind = Kind.NORMAL;
            if (damage.is(OlympusDamageTypes.LIGHTNING) || damage.is(DamageTypes.LIGHTNING_BOLT)) {
                kind = Kind.LIGHTNING;
            } else if ((damage.is(DamageTypeTags.IS_PLAYER_ATTACK) || damage.is(DamageTypes.SPEAR))
                    && damage.getDirectEntity() instanceof ServerPlayer attacker) {
                var pending = CRITICAL.get(attacker);
                if (pending != null) {
                    if (pending.target() == event.getEntity().getId() && pending.tick() == attacker.tickCount) {
                        CRITICAL.remove(attacker);
                        kind = Kind.CRITICAL;
                    } else if (pending.tick() != attacker.tickCount) {
                        CRITICAL.remove(attacker);
                    }
                }
            }
            if (event.getEntity() instanceof ServerPlayer target && !(target instanceof FakePlayer)) {
                PacketDistributor.sendToPlayer(target, new DamageNumberPayload(event.getHealthDamage(), true, kind));
            }
            if (event.getSource().getEntity() instanceof ServerPlayer source && source != event.getEntity()
                    && !(source instanceof FakePlayer)) {
                PacketDistributor.sendToPlayer(source, new DamageNumberPayload(event.getHealthDamage(), false, kind));
            }
        }
        if (event.getHealthDamage() > 0 && event.getSource().getEntity() instanceof LivingEntity attacker
                && attacker != event.getEntity()) {
            long until = event.getEntity().level().getGameTime() + 100L;
            if (attacker instanceof ServerPlayer source) source.setData(OlympusAttachments.HUD_COMBAT_UNTIL, until);
            if (event.getEntity() instanceof ServerPlayer target) target.setData(OlympusAttachments.HUD_COMBAT_UNTIL, until);
        }
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }

        // On entity hit, if the player has the invisibility of hades affect, the duration is halved
        if (event.getEntity() != player && !event.getSource().is(OlympusDamageTypes.LIGHTNING) && event.getHealthDamage() > 0) {
            InvisibilityOfHadesEffect.shortenAfterAttack(player);
        }

        BracersOfZeusItem.tryActivateAbility(event.getEntity(), player, event.getSource(), event.getHealthDamage());

    }

    @SubscribeEvent
    public static void onEnchantedEntityLoot(final EnchantedEntityLootEvent event) {
        if (event.getDamageSource() != null && event.getDamageSource().getDirectEntity() instanceof ArtemisArrow artemisArrow && artemisArrow.olympus$isArtemisArrow() && event.getEnchantment().is(Enchantments.LOOTING)) {
            event.setEnchantmentLevel(event.getEnchantmentLevel() + OlympusConfig.INSTANCE.artemisBowLootingBonus.get());
        }

    }

}
