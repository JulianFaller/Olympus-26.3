package dev.xylonity.olympus.test;

import com.mojang.authlib.GameProfile;
import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.common.ascent.AscentView;
import dev.xylonity.olympus.common.ascent.Kronos;
import dev.xylonity.olympus.common.ascent.God;
import dev.xylonity.olympus.common.ascent.Pantheon;
import dev.xylonity.olympus.common.ascent.Relics;
import dev.xylonity.olympus.common.ascent.Trials;
import dev.xylonity.olympus.common.block.AirCloudBlock;
import dev.xylonity.olympus.common.block.ClimbingRoseBlock;
import dev.xylonity.olympus.common.block.LockedChestBlock;
import dev.xylonity.olympus.common.block.ParthenonSpawnerBlock;
import dev.xylonity.olympus.common.block.PentelicMarbleColumnBlock;
import dev.xylonity.olympus.common.block.PoppyOfDemeterBlock;
import dev.xylonity.olympus.common.block.entity.ParthenonSpawnerBlockEntity;
import dev.xylonity.olympus.common.block.entity.PoppyOfDemeterBlockEntity;
import dev.xylonity.olympus.common.effect.InvisibilityOfHadesEffect;
import dev.xylonity.olympus.common.effect.PetrifiedEffect;
import dev.xylonity.olympus.common.entity.HarpyEntity;
import dev.xylonity.olympus.common.entity.MedusaEntity;
import dev.xylonity.olympus.common.entity.ai.harpy.internal.*;
import dev.xylonity.olympus.common.entity.projectile.AbsorbedSoulEntity;
import dev.xylonity.olympus.common.entity.projectile.HarpyProjectileEntity;
import dev.xylonity.olympus.common.entity.projectile.PoseidonTridentEntity;
import dev.xylonity.olympus.common.entity.projectile.SpearOfAresEntity;
import dev.xylonity.olympus.common.entity.projectile.SummoningSpearsEntity;
import dev.xylonity.olympus.common.item.*;
import dev.xylonity.olympus.common.util.ArtemisArrow;
import dev.xylonity.olympus.config.OlympusConfig;
import dev.xylonity.olympus.common.event.ArtifactSets;
import dev.xylonity.olympus.common.item.ability.BidentMinionAbility;
import dev.xylonity.olympus.registry.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/** Regression expectations taken from Xylonity's original Olympus 26.1.2 implementation. */
@Mod(OlympusGameTests.MOD_ID)
@EventBusSubscriber(modid = OlympusGameTests.MOD_ID)
public final class OlympusGameTests {
    public static final String MOD_ID = "olympus_tests";
    private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, MOD_ID);
    private static final Map<String, Consumer<GameTestHelper>> TESTS = new LinkedHashMap<>();

    static {
        add("registered_content", OlympusGameTests::registeredContent);
        add("labyrinth", OlympusGameTests::labyrinth);
        add("gorgon_temple", OlympusGameTests::temple);
        add("hermes_waystation", h -> landmark(h, "hermes_waystation", 15, 14, 19));
        add("artemis_spring", h -> landmark(h, "artemis_spring", 19, 15, 21));
        add("hephaestus_forge", h -> landmark(h, "hephaestus_forge", 17, 18, 19));
        add("four_thrones", OlympusGameTests::fourThrones);
        add("kronos_combat", OlympusGameTests::kronosCombat);
        add("kronos_prison", OlympusGameTests::kronosPrison);
        add("kronos_divine", OlympusGameTests::kronosDivine);
        add("ascent", OlympusGameTests::ascent);
        add("aegis", OlympusGameTests::aegis);
        add("phalanx", OlympusGameTests::phalanx);
        add("siren_song", OlympusGameTests::sirenSong);
        add("hydra_heads", OlympusGameTests::hydraHeads);
        add("hydra_lair", h -> guardedStructure(h, "hydra_lair", 41, 21, 41, new BlockPos(20, 4, 23), OlympusEntities.HYDRA.get()));
        add("sunken_temple", h -> guardedStructure(h, "sunken_temple", 23, 14, 27, new BlockPos(7, 3, 11), OlympusEntities.SIREN.get()));
        add("barracks_columns", OlympusGameTests::barracksColumns);
        add("spartan_barracks", h -> guardedStructure(h, "spartan_barracks", 27, 15, 29, new BlockPos(13, 3, 20), OlympusEntities.HOPLITE_CAPTAIN.get()));
        add("medusa_gaze", OlympusGameTests::gaze);
        add("gorgon_relics", OlympusGameTests::gorgonRelics);
        add("icarus", OlympusGameTests::icarus);
        add("bloodlust", OlympusGameTests::bloodlust);
        add("tsunami", OlympusGameTests::tsunami);
        add("army", OlympusGameTests::army);
        add("pegasus", OlympusGameTests::pegasus);
        add("harpy_attributes", h -> harpyAttributes(h, false));
        add("elite_harpy_attributes", h -> harpyAttributes(h, true));
        add("harpy_state_and_fall_immunity", OlympusGameTests::harpyState);
        add("curios_slot_rules", OlympusGameTests::slotRules);
        add("cup_charge_clamp_and_model", OlympusGameTests::cupCharges);
        add("cup_charge_saturation", OlympusGameTests::cupSaturation);
        add("cup_requires_full_charge", OlympusGameTests::cupRequiresFullCharge);
        add("cup_death_protection", OlympusGameTests::cupProtection);
        add("helmet_death_protection_and_cooldown", OlympusGameTests::helmetProtection);
        add("helmet_priority_over_cup", OlympusGameTests::helmetPriority);
        add("hades_prevents_targeting", OlympusGameTests::hadesTargeting);
        add("hades_attack_shortens_duration", OlympusGameTests::hadesDuration);
        add("stun_blocks_horizontal_travel", OlympusGameTests::stunTravel);
        add("hermes_three_jumps_and_recharge", OlympusGameTests::hermesJumps);
        add("hermes_rejects_ground_and_flying", OlympusGameTests::hermesInvalid);
        add("hephaestus_repairs_most_damaged_tool", OlympusGameTests::repairTool);
        add("hephaestus_kill_reduces_cooldown", OlympusGameTests::repairCooldown);
        add("lyre_breeds_adults_only", OlympusGameTests::lyreBreeding);
        add("thunderbolt_throw_and_strike", OlympusGameTests::thunderboltThrow);
        add("zeus_damage_stun_chain_and_cooldown", OlympusGameTests::zeusLightning);
        add("ares_charge_and_ability_cooldown", OlympusGameTests::aresCharge);
        add("ares_landing_summons_spears", OlympusGameTests::aresLanding);
        add("ares_uncharged_landing_rejected", OlympusGameTests::aresUncharged);
        add("summoned_spears_damage_once", OlympusGameTests::summonedDamage);
        add("poppy_accelerates_crops", OlympusGameTests::poppyGrowth);
        add("climbing_rose_bonemeal", OlympusGameTests::roseGrowth);
        add("air_cloud_collision_and_fall", OlympusGameTests::cloudCollision);
        add("chest_requires_key_and_preserves_facing", OlympusGameTests::unlockChest);
        add("parthenon_two_waves_and_rewards", OlympusGameTests::spawnerWaves);
        add("artemis_arrow_attachment", OlympusGameTests::artemisAttachment);
        add("projectiles_spawn_and_tick", OlympusGameTests::projectileLifecycle);
        add("weapon_attributes_and_attack_animation", OlympusGameTests::weaponAttributes);
        add("worldgen_and_loot_resources", OlympusGameTests::dataResources);
        add("olympus_structure_spacing", OlympusGameTests::structureSpacing);
        add("elite_harpy_projectile_bypasses_damage_cooldown", h -> harpyProjectileDamage(h, true));
        add("normal_harpy_projectile_respects_damage_cooldown", h -> harpyProjectileDamage(h, false));
        add("trident_direct_and_splash_damage", OlympusGameTests::tridentDamage);
        add("harpy_ai_single_projectile", h -> harpyShooting(h, false));
        add("elite_harpy_ai_triple_projectile", h -> harpyShooting(h, true));
        add("harpy_ai_melee_damage", h -> harpyMelee(h, false));
        add("elite_harpy_ai_melee_damage", h -> harpyMelee(h, true));
        add("harpy_ai_dash_phases", OlympusGameTests::harpyDash);
        add("harpy_ai_flight_and_retreat", OlympusGameTests::harpyFlight);
        add("harpy_ai_dodge_guards", OlympusGameTests::harpyDodgeGuards);
        add("cup_charge_persists_through_item_codec", OlympusGameTests::cupPersistence);
        add("cup_soul_spawns_once_and_collects", OlympusGameTests::soulCollection);
        add("artemis_bow_speed_and_arrow_marker", OlympusGameTests::artemisShot);
        add("artemis_arrow_heals_owned_pet", OlympusGameTests::artemisHealing);
        add("ares_throw_preserves_item_and_sets_cooldown", h -> weaponThrow(h, true));
        add("poseidon_throw_consumes_held_item", h -> weaponThrow(h, false));
        add("all_network_payload_codecs", OlympusGameTests::networkCodecs);
        add("parthenon_template_contains_gameplay_blocks", OlympusGameTests::structureContents);
    }

    public OlympusGameTests(IEventBus bus) {
        FUNCTIONS.register(bus);
        bus.addListener(OlympusGameTests::registerTests);
    }

    @SubscribeEvent
    public static void prepareDisposableWorld(net.neoforged.neoforge.event.server.ServerStartedEvent event) {
        if (event.getServer() instanceof GameTestServer && event.getServer().getWorldData() instanceof net.minecraft.world.level.storage.PrimaryLevelData data) {
            // The client opens a copy of this generated fixture, never a user's existing world.
            data.withConfirmedWarning(true);
        }
    }

    private static void add(String name, Consumer<GameTestHelper> test) {
        TESTS.put(name, test);
        FUNCTIONS.register(name, () -> test);
    }

    private static void registerTests(RegisterGameTestsEvent event) {
        Holder<TestEnvironmentDefinition<?>> environment = event.registerEnvironment(id("normal"), new TestEnvironmentDefinition.SetDifficulty(Difficulty.NORMAL));
        TESTS.forEach((name, test) -> event.registerTest(id(name), new FunctionGameTestInstance(
                ResourceKey.create(Registries.TEST_FUNCTION, id(name)), new TestData<>(environment, id("platform"), 400, 0, true))));
    }

    private static Identifier id(String name) {
        return Identifier.fromNamespaceAndPath(MOD_ID, name);
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(Component.literal(message));
        }
    }

    private static void near(GameTestHelper helper, double actual, double expected, String message) {
        check(helper, Math.abs(actual - expected) < 0.0001D, message + ": expected " + expected + ", got " + actual);
    }

    private static FakePlayer player(GameTestHelper helper) {
        return preparePlayer(helper, new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "OlympusTest")));
    }

    private static FakePlayer preparePlayer(GameTestHelper helper, FakePlayer player) {
        player.setGameMode(GameType.SURVIVAL);
        player.setPermanentlyInvulnerable(false);
        player.getAbilities().invulnerable = false;
        player.setPos(helper.absoluteVec(new Vec3(8, 2, 8)));
        helper.getLevel().addNewPlayer(player);
        player.connection.markClientLoaded();
        player.setInvulnerableTime(0);
        CuriosApi.getCuriosInventory(player).orElseThrow().reset();
        return player;
    }

    private static ItemStack equip(GameTestHelper helper, ServerPlayer player, String slot, net.minecraft.world.item.Item item) {
        ItemStack stack = new ItemStack(item);
        var handler = CuriosApi.getCuriosInventory(player).orElseThrow();
        check(helper, handler.getStacksHandler(slot).isPresent(), "Missing Curios slot " + slot);
        handler.setEquippedCurio(slot, 0, stack);
        check(helper, handler.isEquipped(item), "Curios did not equip " + item);
        return stack;
    }

    private static Mob target(GameTestHelper helper, double x, double z) {
        Mob mob = EntityTypes.HUSK.create(helper.getLevel(), EntitySpawnReason.COMMAND);
        mob.setPos(helper.absoluteVec(new Vec3(x, 2, z)));
        mob.setNoAi(true);
        mob.setNoGravity(true);
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
        mob.getAttribute(Attributes.ARMOR).setBaseValue(0);
        mob.setHealth(100);
        helper.getLevel().addFreshEntity(mob);
        return mob;
    }

    private static void checkGeneration(GameTestHelper h, String name, int width, int height, int depth) {
        // Use the normal Overworld generator. The flat test platform is too shallow for a dungeon.
        var level = h.getLevel();
        var access = level.registryAccess();
        var preset = access.lookupOrThrow(Registries.WORLD_PRESET)
                .getOrThrow(net.minecraft.world.level.levelgen.presets.WorldPresets.NORMAL).value();
        var generator = (net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator) preset.overworld().orElseThrow().generator();
        long seed = 2026L;
        var random = net.minecraft.world.level.levelgen.RandomState.create(access.lookupOrThrow(Registries.NOISE),
                seed, generator.generatorSettings().value());
        var sampler = random.createClimateSampler(net.minecraft.world.level.levelgen.densityfunction.SamplerContext.EMPTY_UNCACHED);
        var set = access.lookupOrThrow(Registries.STRUCTURE_SET).getValue(Olympus.of(name));
        var spread = (net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement) set.placement();
        var holder = set.structures().getFirst().structure();
        if (name.equals("gorgon_temple")) {
            // Seed 2026: one and two blocks of water at the center, then a dry center beside water.
            for (int x : new int[]{25, 40, 8}) {
                var chunk = new net.minecraft.world.level.ChunkPos(x, 0);
                var rejected = holder.value().generate(holder, level.dimension(), access, generator, generator.getBiomeSource(),
                        sampler, random, level.getStructureTemplateManager(), seed, chunk, 0, level, biome -> true);
                check(h, !rejected.isValid(), "Gorgon temple must reject water at " + chunk);
            }
        }
        if (name.equals("spartan_barracks")) {
            // Windswept cliff on seed 2026. Bypass biome filtering to exercise the slope check itself.
            var cliff = new net.minecraft.world.level.ChunkPos(-228, 467);
            var rejected = holder.value().generate(holder, level.dimension(), access, generator, generator.getBiomeSource(),
                    sampler, random, level.getStructureTemplateManager(), seed, cliff, 0, level, biome -> true);
            check(h, !rejected.isValid(), "Barracks must reject a mountainside even when the biome is eligible");
        }
        // Sample a grid across climate regions so rarer mountain and desert biomes are represented.
        for (int i = 0; i < 256; i++) {
            var chunk = spread.getPotentialStructureChunk(seed,
                    (i % 16 - 8) * 5 * spread.spacing(), (i / 16 - 8) * 5 * spread.spacing());
            var start = holder.value().generate(holder, level.dimension(), access, generator, generator.getBiomeSource(),
                    sampler, random, level.getStructureTemplateManager(), seed, chunk, 0, level, holder.value().biomes()::contains);
            if (start.isValid()) {
                var box = start.getPieces().getFirst().getBoundingBox();
                near(h, Math.min(box.getXSpan(), box.getZSpan()), width, name + " width");
                near(h, Math.max(box.getXSpan(), box.getZSpan()), depth, name + " depth");
                near(h, box.getYSpan(), height, name + " height");
                return;
            }
        }
        check(h, false, "No valid " + name + " starts in normal Overworld");
    }

    private static void landmark(GameTestHelper h, String name, int width, int height, int depth) {
        checkGeneration(h, name, width, height, depth);
        var level = h.getLevel();
        var template = level.getStructureTemplateManager().get(Olympus.of(name)).orElseThrow();
        var settings = new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings();
        var chests = template.filterBlocks(BlockPos.ZERO, settings, Blocks.CHEST);
        near(h, chests.size(), 1, name + " chest count");
        var chest = chests.getFirst();
        var lootId = Olympus.of("chests/" + name);
        check(h, chest.nbt().getStringOr("LootTable", "").equals(lootId.toString()), name + " chest loot");
        var target = h.absolutePos(new BlockPos(8, 2, 8));
        settings.setBoundingBox(net.minecraft.world.level.levelgen.structure.BoundingBox.fromCorners(
                target.offset(-1, -1, -1), target.offset(1, 1, 1)));
        template.placeInWorld(level, target.subtract(chest.pos()), target, settings, level.getRandom(), 2);
        var front = target.relative(chest.state().getValue(ChestBlock.FACING));
        check(h, level.isEmptyBlock(target.above()) && level.isEmptyBlock(front), name + " chest access");
        check(h, level.getBlockEntity(target) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity container
                && !container.isEmpty(), name + " chest must generate loot");
        h.succeed();
    }

    private static void temple(GameTestHelper h) {
        checkGeneration(h, "gorgon_temple", 41, 23, 45);
        var level = h.getLevel();
        var template = level.getStructureTemplateManager().get(Olympus.of("gorgon_temple")).orElseThrow();
        var settings = new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings();
        var chests = template.filterBlocks(BlockPos.ZERO, settings, Blocks.CHEST);
        near(h, chests.size(), 2, "Side chamber chests");
        for (var chest : chests) {
            check(h, chest.nbt().getStringOr("LootTable", "").equals("olympus:chests/gorgon_temple"), "Temple chest loot");
        }
        check(h, template.filterBlocks(BlockPos.ZERO, settings, OlympusBlocks.PENTELIC_MARBLE_COLUMN.get()).size() > 100, "Column cover");
        var origin = h.absolutePos(new BlockPos(8, 2, 8));
        settings.setBoundingBox(net.minecraft.world.level.levelgen.structure.BoundingBox.fromCorners(
                origin.offset(-5, -1, -5), origin.offset(5, 5, 5))).setFinalizeEntities(true);
        template.placeInWorld(level, origin.offset(-20, -5, -28), origin, settings, level.getRandom(), 2);
        var area = new net.minecraft.world.phys.AABB(origin).inflate(4);
        var bosses = level.getEntitiesOfClass(MedusaEntity.class, area);
        near(h, bosses.size(), 1, "Temple boss count");
        var boss = bosses.getFirst();
        check(h, boss.requiresCustomPersistence() && level.noCollision(boss), "Medusa must persist and have room");
        near(h, boss.getHealth(), OlympusConfig.INSTANCE.medusaHealth.get(), "Medusa health");
        boss.setHealth(boss.getMaxHealth() / 2);
        boss.tick();
        check(h, boss.isEnraged(), "Mask must break at half health");
        var slayer = player(h);
        boss.hurtServer(level, slayer.damageSources().playerAttack(slayer), 10000);
        var loot = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, area);
        for (var item : java.util.List.of(OlympusItems.MEDUSA_HEAD.get(), OlympusItems.GORGON_SCALE.get())) {
            check(h, loot.stream().anyMatch(drop -> drop.getItem().is(item)), "Missing Medusa loot " + item);
        }
        h.succeed();
    }

    private static void gaze(GameTestHelper h) {
        var player = player(h);
        var medusa = OlympusEntities.MEDUSA.get().create(h.getLevel(), EntitySpawnReason.COMMAND);
        medusa.setPos(player.position().add(0, 0, 5));
        medusa.setNoGravity(true);
        h.getLevel().addFreshEntity(medusa);
        medusa.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        player.setYRot(0);
        player.setXRot(-14);
        check(h, medusa.isLookingAtMe(player, 0.1, false, false, medusa.getEyeY()), "Face the boss");
        player.setYRot(180);
        player.setYHeadRot(180);
        check(h, !medusa.isLookingAtMe(player, 0.1, false, false, medusa.getEyeY()), "Looking away protects");
        player.setYRot(0);
        player.setYHeadRot(0);
        var cover = player.blockPosition().offset(0, 2, 2);
        h.getLevel().setBlockAndUpdate(cover, OlympusBlocks.PENTELIC_MARBLE_COLUMN.get().defaultBlockState());
        check(h, !medusa.isLookingAtMe(player, 0.1, false, false, medusa.getEyeY()), "Column interrupts gaze");
        h.getLevel().setBlockAndUpdate(cover, Blocks.AIR.defaultBlockState());
        medusa.setTarget(player);
        for (int i = 0; i < 33 + OlympusConfig.INSTANCE.gazeWarningTicks.get(); i++) medusa.tick();
        check(h, !player.hasEffect(OlympusMobEffects.PETRIFIED), "Gaze must give time to react");
        medusa.tick();
        check(h, player.hasEffect(OlympusMobEffects.PETRIFIED), "Gaze petrifies after warning");
        near(h, player.getAttributeValue(Attributes.MOVEMENT_SPEED), 0, "Stone movement");
        int delay = OlympusConfig.INSTANCE.attackIntervalTicks.get();
        for (int i = 0; i < delay + 13; i++) medusa.tick();
        var area = medusa.getBoundingBox().inflate(5);
        var volley = h.getLevel().getEntitiesOfClass(dev.xylonity.olympus.common.entity.projectile.MedusaVenomEntity.class,
                area, shot -> shot.getOwner() == medusa);
        near(h, volley.size(), 3, "Initial Medusa volley");
        float health = player.getHealth();
        for (var shot : volley) {
            for (int i = 0; i < 4 && shot.isAlive(); i++) shot.tick();
            shot.discard();
        }
        check(h, player.hasEffect(MobEffects.POISON) && player.getHealth() < health, "Venom damages and poisons on impact");
        var center = medusa.blockPosition();
        for (var pos : BlockPos.betweenClosed(center.offset(-2, -1, -2), center.offset(2, -1, 2))) {
            h.getLevel().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        }
        for (int i = 0; i < delay + 19; i++) medusa.tick();
        var snakes = h.getLevel().getEntitiesOfClass(dev.xylonity.olympus.common.entity.GorgonSnakeEntity.class, area);
        near(h, snakes.size(), OlympusConfig.INSTANCE.broodSize.get(), "Brood summons");
        medusa.discard();
        for (var snake : snakes) {
            snake.tick();
            check(h, snake.isRemoved(), "Summons disappear with Medusa");
        }
        h.succeed();
    }

    private static void aegis(GameTestHelper h) {
        var player = player(h);
        var gold = new ItemStack(Items.GOLD_INGOT);
        var scale = new ItemStack(OlympusItems.GORGON_SCALE.get());
        var input = CraftingInput.of(3, 3, List.of(gold, scale, gold, scale, new ItemStack(OlympusItems.MEDUSA_HEAD.get()),
                scale, ItemStack.EMPTY, new ItemStack(Items.SHIELD), ItemStack.EMPTY));
        var level = h.getLevel();
        var shield = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level).orElseThrow().value().assemble(input);
        check(h, shield.is(OlympusItems.AEGIS_SHIELD.get()), "Aegis recipe");
        player.setYRot(0);
        player.setItemInHand(InteractionHand.OFF_HAND, shield);
        player.startUsingItem(InteractionHand.OFF_HAND);
        for (int i = 0; i < 7; i++) player.doTick();
        var first = target(h, 8, 10);
        var second = target(h, 9, 10);
        check(h, player.isBlocking(), "Aegis raised");
        player.hurtServer(level, first.damageSources().mobAttack(first), 6);
        check(h, first.hasEffect(OlympusMobEffects.PETRIFIED), "Blocked melee attack petrifies attacker");
        player.hurtServer(level, second.damageSources().mobAttack(second), 6);
        check(h, !second.hasEffect(OlympusMobEffects.PETRIFIED) && player.isBlocking(), "Passive recharge preserves blocking");
        near(h, player.getHealth(), player.getMaxHealth(), "Both attacks blocked");
        player.stopUsingItem();
        player.setData(OlympusAttachments.AEGIS_READY_AT, 0L);
        player.hurtServer(level, second.damageSources().mobAttack(second), 6);
        check(h, !second.hasEffect(OlympusMobEffects.PETRIFIED), "Lowered Aegis cannot counter");
        h.succeed();
    }

    private static void phalanx(GameTestHelper h) {
        var player = player(h);
        var soldier = h.spawn(OlympusEntities.CURSED_HOPLITE.get(), new BlockPos(7, 2, 12));
        var captain = h.spawn(OlympusEntities.HOPLITE_CAPTAIN.get(), new BlockPos(9, 2, 12));
        near(h, captain.getMaxHealth(), OlympusConfig.INSTANCE.captainHealth.get(), "Captain health");
        near(h, soldier.getAttributeValue(Attributes.ATTACK_DAMAGE), OlympusConfig.INSTANCE.hopliteDamage.get(), "Spear damage");
        soldier.setTarget(player);
        captain.setTarget(player);
        for (int i = 0; i < 4; i++) {
            soldier.tick();
            captain.tick();
        }
        check(h, soldier.isInPhalanx() && captain.isInPhalanx(), "Soldier and captain form a shield wall");
        PetrifiedEffect.apply(h.getLevel(), player, captain, 40);
        check(h, !captain.isInPhalanx(), "Petrification breaks the formation");
        h.succeed();
    }

    private static void sirenSong(GameTestHelper h) {
        var player = player(h);
        var pos = new BlockPos(8, 2, 13);
        h.setBlock(pos, Blocks.WATER);
        h.setBlock(pos.above(), Blocks.WATER);
        var siren = h.spawn(OlympusEntities.SIREN.get(), pos);
        check(h, siren.canBreatheUnderwater(), "Sirens can live underwater");
        siren.setTarget(player);
        siren.tick();
        check(h, siren.isSinging() && player.getDeltaMovement().z > 0, "Siren draws the player toward water");
        player.setShiftKeyDown(true);
        player.setDeltaMovement(Vec3.ZERO);
        siren.tick();
        check(h, siren.isSinging() && player.getDeltaMovement().z > 0, "Sneaking does not resist the song");
        // Curios caches queries for a tick. Use a second player for the same-tick crown immunity check.
        // Prevent target selection from reacquiring the first, unprotected player.
        player.setGameMode(GameType.SPECTATOR);
        var crowned = player(h);
        equip(h, crowned, "head", OlympusItems.POSEIDON_CROWN.get());
        siren.setTarget(crowned);
        check(h, siren.getTarget() == null && !siren.canAttack(crowned), "Sirens ignore Poseidon's Crown wearer");
        crowned.setDeltaMovement(Vec3.ZERO);
        siren.tick();
        check(h, !siren.isSinging() && crowned.getDeltaMovement().equals(Vec3.ZERO),
                "Poseidon's Crown prevents the siren song");
        var temple = h.getLevel().registryAccess().lookupOrThrow(Registries.STRUCTURE)
                .getValue(ResourceKey.create(Registries.STRUCTURE, Olympus.of("sunken_temple")));
        check(h, temple != null, "Sunken temple structure registered");
        var override = temple.spawnOverrides().get(net.minecraft.world.entity.MobCategory.MONSTER);
        check(h, override != null
                && override.boundingBox() == net.minecraft.world.level.levelgen.structure.StructureSpawnOverride.BoundingBoxType.STRUCTURE
                && override.spawns().unwrap().stream().anyMatch(entry -> entry.value().type() == OlympusEntities.SIREN.get()),
                "Sunken temple spawns sirens like an ocean monument");
        var box = net.minecraft.world.level.levelgen.structure.BoundingBox.fromCorners(
                h.absolutePos(pos).offset(-5, -2, -5), h.absolutePos(pos).offset(5, 4, 5));
        int cap = OlympusConfig.INSTANCE.sirenTempleMaxCount.get();
        for (int i = 1; i < cap; i++) {
            check(h, dev.xylonity.olympus.common.entity.SirenEntity.canSpawnInTemple(h.getLevel(), box),
                    "Temple allows siren spawns below cap");
            h.spawn(OlympusEntities.SIREN.get(), pos);
        }
        check(h, !dev.xylonity.olympus.common.entity.SirenEntity.canSpawnInTemple(h.getLevel(), box),
                "Temple caps sirens at max count");
        h.succeed();
    }

    private static void hydraHeads(GameTestHelper h) {
        var hydra = h.spawn(OlympusEntities.HYDRA.get(), new BlockPos(8, 2, 8));
        var slayer = player(h);
        hydra.setNoAi(true);
        hydra.setNoGravity(true);
        float perHead = hydra.headHealth();
        near(h, hydra.headCount(), 3, "Initial heads");
        near(h, hydra.getHealth(), 3 * perHead, "Initial health matches heads");
        hydra.hurtServer(h.getLevel(), slayer.damageSources().playerAttack(slayer), 10000);
        check(h, hydra.isAlive(), "Hydra cannot die while heads remain");
        near(h, hydra.headCount(), 2, "Head severed");
        near(h, hydra.getHealth(), 2 * perHead, "Health tied to remaining heads");
        for (int i = 0; i < OlympusConfig.INSTANCE.hydraRegrowTicks.get(); i++) hydra.tick();
        near(h, hydra.headCount(), 4, "Two heads regrow");
        near(h, hydra.getMaxHealth(), 4 * perHead, "Max health scales with regrown heads");
        near(h, hydra.getHealth(), 4 * perHead, "Regrowth restores head health");
        hydra.damageCooldownTime = 0;
        hydra.hurtServer(h.getLevel(), slayer.damageSources().playerAttack(slayer), 10000);
        near(h, hydra.headCount(), 3, "Head severed from four");
        near(h, hydra.getHealth(), 3 * perHead, "Health matches three heads");
        hydra.igniteForSeconds(2);
        hydra.tick();
        near(h, hydra.openWounds(), 0, "Fire seals the wound");
        near(h, hydra.headCount(), 3, "Burned wound cannot regrow");
        hydra.damageCooldownTime = 0;
        hydra.hurtServer(h.getLevel(), slayer.damageSources().playerAttack(slayer), 10000);
        check(h, hydra.isAlive() && hydra.headCount() == 2, "Still alive at two heads");
        hydra.damageCooldownTime = 0;
        hydra.hurtServer(h.getLevel(), slayer.damageSources().playerAttack(slayer), 10000);
        check(h, hydra.isAlive() && hydra.headCount() == 1, "Still alive at one head");
        near(h, hydra.getHealth(), perHead, "One head health left");
        hydra.damageCooldownTime = 0;
        hydra.hurtServer(h.getLevel(), slayer.damageSources().playerAttack(slayer), 10000);
        check(h, !hydra.isAlive(), "Hydra dies when the last head is severed");
        var arrow = new ItemStack(Items.ARROW);
        var input = CraftingInput.of(3, 3, List.of(arrow, arrow, arrow, arrow, new ItemStack(OlympusItems.HYDRA_FANG.get()),
                arrow, arrow, arrow, arrow));
        var result = h.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, h.getLevel()).orElseThrow().value().assemble(input);
        check(h, result.is(Items.TIPPED_ARROW) && result.getCount() == 8
                && result.get(DataComponents.POTION_CONTENTS).is(net.minecraft.world.item.alchemy.Potions.STRONG_POISON), "Fang recipe");
        h.succeed();
    }

    private static void barracksColumns(GameTestHelper h) {
        var template = h.getLevel().getStructureTemplateManager().get(Olympus.of("spartan_barracks")).orElseThrow();
        var settings = new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings();
        var columns = template.filterBlocks(BlockPos.ZERO, settings, OlympusBlocks.PENTELIC_MARBLE_COLUMN.get())
                .stream().filter(block -> block.pos().getZ() == 18).toList();
        near(h, columns.size(), 30, "Six complete five-block columns");
        for (int x : List.of(4, 6, 10, 16, 20, 22)) {
            for (int y = 3; y <= 7; y++) {
                var pos = new BlockPos(x, y, 18);
                var part = switch (y) {
                    case 3 -> PentelicMarbleColumnBlock.ColumnPart.BASE;
                    case 7 -> PentelicMarbleColumnBlock.ColumnPart.CAPITAL;
                    default -> PentelicMarbleColumnBlock.ColumnPart.MIDDLE;
                };
                check(h, columns.stream().anyMatch(block -> block.pos().equals(pos)
                        && block.state().getValue(PentelicMarbleColumnBlock.PART) == part), "Missing column section at " + pos);
            }
        }
        h.succeed();
    }

    private static void guardedStructure(GameTestHelper h, String name, int width, int height, int depth,
                                         BlockPos localSpawn, net.minecraft.world.entity.EntityType<?> type) {
        checkGeneration(h, name, width, height, depth);
        var level = h.getLevel();
        var template = level.getStructureTemplateManager().get(Olympus.of(name)).orElseThrow();
        var settings = new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings();
        var chests = template.filterBlocks(BlockPos.ZERO, settings, Blocks.CHEST);
        near(h, chests.size(), 2, name + " treasure count");
        var lootId = Olympus.of("chests/" + name);
        for (var chest : chests) {
            check(h, chest.nbt().getStringOr("LootTable", "").equals(lootId.toString()), name + " loot");
        }
        check(h, level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, lootId))
                != net.minecraft.world.level.storage.loot.LootTable.EMPTY, name + " loot table missing");
        var spawn = h.absolutePos(new BlockPos(8, 2, 8));
        settings.setBoundingBox(net.minecraft.world.level.levelgen.structure.BoundingBox.fromCorners(
                spawn.offset(-3, -1, -3), spawn.offset(3, 5, 3))).setFinalizeEntities(true);
        template.placeInWorld(level, spawn.subtract(localSpawn), spawn, settings, level.getRandom(), 2);
        var guardians = level.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(spawn).inflate(2), mob -> mob.getType() == type);
        near(h, guardians.size(), 1, name + " guardian");
        var guard = guardians.getFirst();
        check(h, (guard.isPersistenceRequired() || guard.requiresCustomPersistence()) && level.noCollision(guard), name + " guardian spawn");
        h.succeed();
    }

    private static void gorgonRelics(GameTestHelper h) {
        var player = player(h);
        player.setYRot(0);
        var front = target(h, 8, 12);
        var back = target(h, 8, 4);
        var head = new ItemStack(OlympusItems.MEDUSA_HEAD.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, head);
        head.getItem().use(h.getLevel(), player, InteractionHand.MAIN_HAND);
        check(h, front.hasEffect(OlympusMobEffects.PETRIFIED) && !back.hasEffect(OlympusMobEffects.PETRIFIED), "Head cone");
        check(h, player.getCooldowns().isOnCooldown(head), "Medusa head cooldown");
        front.updateDataBeforeSync();
        check(h, front.hasData(OlympusAttachments.PETRIFIED), "Stone appearance synchronized");
        for (int i = 0; i <= OlympusConfig.INSTANCE.headPetrifyTicks.get(); i++) front.tick();
        front.updateDataBeforeSync();
        check(h, !front.hasEffect(OlympusMobEffects.PETRIFIED) && !front.hasData(OlympusAttachments.PETRIFIED), "Stone expires");
        head.use(h.getLevel(), player, InteractionHand.MAIN_HAND);
        check(h, !front.hasEffect(OlympusMobEffects.PETRIFIED), "Cooldown prevents reuse");
        player.getCooldowns().removeCooldown(player.getCooldowns().getCooldownGroup(head));
        var wall = player.blockPosition().south(2);
        for (int i = 0; i < 3; i++) h.getLevel().setBlockAndUpdate(wall.above(i), Blocks.STONE.defaultBlockState());
        head.use(h.getLevel(), player, InteractionHand.MAIN_HAND);
        check(h, !front.hasEffect(OlympusMobEffects.PETRIFIED) && !player.getCooldowns().isOnCooldown(head), "Cover blocks gaze without consuming cooldown");
        front.setPos(player.position().add(0, 0, 1));
        player.setXRot(48);
        player.interactOn(front, InteractionHand.MAIN_HAND, Vec3.ZERO);
        check(h, front.hasEffect(OlympusMobEffects.PETRIFIED), "Right-click on a nearby monster's body");
        h.succeed();
    }

    private static void labyrinth(GameTestHelper h) {
        checkGeneration(h, "minotaur_labyrinth", 45, 24, 45);
        var settings = new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings();
        for (int i = 0; i < 4; i++) {
            var template = h.getLevel().getStructureTemplateManager().get(Olympus.of("minotaur_labyrinth_" + i)).orElseThrow();
            near(h, template.filterBlocks(BlockPos.ZERO, settings, Blocks.LADDER).size(), 16, "Entrance ladder");
            check(h, !template.filterBlocks(BlockPos.ZERO, settings, Blocks.MAGMA_BLOCK).isEmpty(), "Missing trap");
            check(h, !template.filterBlocks(BlockPos.ZERO, settings, OlympusBlocks.CRACKED_PENTELIC_MARBLE_BRICK.get()).isEmpty(), "Missing weak wall");
            var floor = new java.util.HashSet<BlockPos>();
            for (var block : template.filterBlocks(BlockPos.ZERO, settings, Blocks.AIR)) {
                if (block.pos().getY() == 2) floor.add(block.pos());
            }
            var queue = new java.util.ArrayDeque<BlockPos>();
            queue.add(new BlockPos(22, 2, 22));
            while (!queue.isEmpty()) {
                var cell = queue.removeFirst();
                for (var next : java.util.List.of(cell.north(), cell.south(), cell.east(), cell.west())) {
                    if (floor.remove(next)) queue.add(next);
                }
            }
            check(h, floor.isEmpty(), "Disconnected passages in layout " + i);
        }
        // Place just the arena within the test fixture, including the actual NBT boss.
        var origin = h.absolutePos(new BlockPos(8, 1, 8));
        settings.setBoundingBox(net.minecraft.world.level.levelgen.structure.BoundingBox.fromCorners(
                origin.offset(-5, 0, -5), origin.offset(5, 5, 5))).setFinalizeEntities(true);
        var template = h.getLevel().getStructureTemplateManager().get(Olympus.of("minotaur_labyrinth_0")).orElseThrow();
        template.placeInWorld(h.getLevel(), origin.offset(-38, 0, -38), origin, settings, h.getLevel().getRandom(), 2);
        var bosses = h.getLevel().getEntitiesOfClass(dev.xylonity.olympus.common.entity.MinotaurEntity.class,
                new net.minecraft.world.phys.AABB(origin).inflate(4));
        near(h, bosses.size(), 1, "Arena boss count");
        check(h, bosses.getFirst().requiresCustomPersistence(), "Boss must persist when players leave");
        near(h, bosses.getFirst().getHealth(), OlympusConfig.INSTANCE.minotaurHealth.get(), "Boss health");
        var slayer = player(h);
        bosses.getFirst().hurtServer(h.getLevel(), slayer.damageSources().playerAttack(slayer), 10000);
        var loot = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                new net.minecraft.world.phys.AABB(origin).inflate(4));
        near(h, loot.size(), 1, "Minotaur drop count");
        check(h, loot.stream().allMatch(drop -> drop.getItem().is(OlympusItems.MINOTAUR_HORN.get())), "Only horn drop");
        h.succeed();
    }

    private static void icarus(GameTestHelper h) {
        var player = player(h);
        var wings = new ItemStack(OlympusItems.ICARUS_WINGS.get());
        check(h, wings.has(net.minecraft.core.component.DataComponents.GLIDER), "Wings must glide");
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, wings);
        player.startFallFlying();
        player.setLastClientInput(new net.minecraft.world.entity.player.Input(false, false, false, false, true, false, false));
        var tick = new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(player);
        ArtifactSets.tick(tick);
        double speed = OlympusConfig.INSTANCE.icarusSpeed.get();
        near(h, player.getDeltaMovement().length(), speed, "Thrust");
        check(h, player.hasData(OlympusAttachments.ICARUS_THRUST), "Powered flight must signal a wingbeat");
        var jump = player.getLastClientInput();
        player.setLastClientInput(net.minecraft.world.entity.player.Input.EMPTY);
        ArtifactSets.tick(tick);
        check(h, !player.hasData(OlympusAttachments.ICARUS_THRUST), "Gliding must stop the wingbeat");
        player.setLastClientInput(jump);
        // Curios caches queries for a tick. Use a second loadout for the same-tick comparison.
        var swift = player(h);
        equip(h, swift, "feet", OlympusItems.HERMES_SANDALS.get());
        swift.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, wings.copy());
        swift.startFallFlying();
        swift.setLastClientInput(player.getLastClientInput());
        ArtifactSets.tick(new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(swift));
        near(h, swift.getDeltaMovement().length(), speed * OlympusConfig.INSTANCE.hermesBoost.get(), "Hermes speed");
        player.setPos(player.getX(), OlympusConfig.INSTANCE.icarusHeatHeight.get() + 1, player.getZ());
        int limit = OlympusConfig.INSTANCE.icarusHeatSeconds.get() * 20;
        player.getPersistentData().putInt("olympus:icarus_heat", limit - 2);
        ArtifactSets.tick(tick);
        check(h, player.isFallFlying() && !wings.isEmpty(), "Wings must survive below 100%");
        player.setDeltaMovement(1, 1, 0);
        player.tickCount = 1;
        ArtifactSets.tick(tick);
        check(h, !player.isFallFlying() && player.getDeltaMovement().y < 0, "Immediate fall at maximum heat");
        check(h, player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).isEmpty(), "Wings must break");
        check(h, !player.getPersistentData().contains("olympus:icarus_heat"), "Replacement must start cold");
        check(h, !player.hasData(OlympusAttachments.ICARUS_THRUST), "Broken wings must clear thrust");
        h.succeed();
    }

    private static void bloodlust(GameTestHelper h) {
        var player = player(h);
        equip(h, player, "head", OlympusItems.ARES_HELMET.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OlympusItems.SPEAR_OF_ARES.get()));
        var kill = new net.neoforged.neoforge.event.entity.living.LivingDeathEvent(target(h, 6, 6), player.damageSources().playerAttack(player));
        ArtifactSets.onKill(kill);
        check(h, !player.hasEffect(MobEffects.SPEED), "Incomplete set");
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(OlympusItems.ARES_SHIELD.get()));
        ArtifactSets.onKill(kill);
        check(h, player.hasEffect(MobEffects.SPEED), "Full set");
        h.succeed();
    }

    private static void tsunami(GameTestHelper h) {
        var player = player(h);
        equip(h, player, "head", OlympusItems.POSEIDON_CROWN.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OlympusItems.POSEIDON_TRIDENT.get()));
        player.setShiftKeyDown(true);
        player.setYRot(0);
        var mob = target(h, 10, 11);
        ArtifactSets.tick(new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(player));
        check(h, !mob.hasEffect(MobEffects.SLOWNESS) && mob.getDeltaMovement().x == 0, "Sneaking pulled a mob");
        player.setShiftKeyDown(false);
        var ahead = target(h, 8, 13);
        var behind = target(h, 8, 5);
        var wave = new dev.xylonity.olympus.common.ascent.Tsunami(player);
        wave.tick(player);
        near(h, ahead.getHealth(), 100, "Instantaneous wave damage");
        h.onEachTick(() -> wave.tick(player));
        h.runAfterDelay(13, () -> {
            near(h, ahead.getHealth(), 100 - 2 * OlympusConfig.INSTANCE.ultimateDamage.get(), "Forward wave damage");
            near(h, behind.getHealth(), 100, "Wave struck behind caster");
            check(h, ahead.getZ() > player.getZ() + 5 || ahead.getDeltaMovement().z > 0, "No forward push");
            h.succeed();
        });
    }

    private static void army(GameTestHelper h) {
        var player = player(h);
        equip(h, player, "head", OlympusItems.HELMET_OF_HADES.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OlympusItems.HADES_BIDENT.get()));
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(OlympusItems.AMULET_OF_HADES.get()));
        player.setShiftKeyDown(true);
        BidentMinionAbility.recordKill(player, target(h, 6, 6));
        OlympusItems.HADES_BIDENT.get().use(h.getLevel(), player, InteractionHand.MAIN_HAND);
        near(h, h.getLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(4),
                BidentMinionAbility::isMinion).size(), 3, "Army formation");
        h.succeed();
    }

    private static void pegasus(GameTestHelper h) {
        var player = player(h);
        player.setYRot(0);
        var pos = player.blockPosition().relative(player.getDirection(), 3);
        h.getLevel().setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OlympusItems.MINOTAUR_HORN.get()));
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.GOLDEN_APPLE));
        OlympusItems.MINOTAUR_HORN.get().use(h.getLevel(), player, InteractionHand.MAIN_HAND);
        var mounts = h.getLevel().getEntitiesOfClass(dev.xylonity.olympus.common.entity.PegasusEntity.class,
                player.getBoundingBox().inflate(5));
        near(h, mounts.size(), 1, "Pegasus summon");
        check(h, player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty(), "Summon cost");
        var mount = mounts.getFirst();
        mount.tameWithName(player);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SADDLE));
        player.getMainHandItem().interactLivingEntity(player, mount, InteractionHand.MAIN_HAND);
        check(h, mount.isFlyingVehicle(), "Saddled Pegasus must support sustained flight");
        check(h, mount.isTamed() && !mount.causeFallDamage(50, 1, player.damageSources().fall()), "Tamed mount fall immunity");
        h.succeed();
    }

    private static void registeredContent(GameTestHelper h) {
        near(h, OlympusItems.ITEMS.getEntries().size(), 53, "Item count");
        near(h, OlympusEntities.ENTITIES.getEntries().size(), 19, "Entity count");
        OlympusItems.ITEMS.getEntries().forEach(entry -> check(h, !entry.get().getDefaultInstance().isEmpty(), "Empty item " + entry.getId()));
        OlympusBlocks.BLOCKS.getEntries().forEach(entry -> check(h, entry.get().defaultBlockState().getBlock() == entry.get(), "Block state " + entry.getId()));
        h.succeed();
    }

    private static void harpyAttributes(GameTestHelper h, boolean elite) {
        HarpyEntity harpy = (elite ? OlympusEntities.ELITE_HARPY : OlympusEntities.HARPY).get().create(h.getLevel(), EntitySpawnReason.COMMAND);
        check(h, harpy.isElite() == elite, "Elite flag");
        near(h, harpy.getMaxHealth(), elite ? 70 : 35, "Harpy health");
        near(h, harpy.getAttributeValue(Attributes.ATTACK_DAMAGE), elite ? 8 : 5, "Harpy damage");
        near(h, harpy.getAttributeValue(Attributes.ARMOR), elite ? 8 : 6, "Harpy armor");
        check(h, harpy.isNoGravity(), "Harpy must fly");
        h.succeed();
    }

    private static void harpyState(GameTestHelper h) {
        HarpyEntity harpy = h.spawn(OlympusEntities.HARPY.get(), new BlockPos(8, 3, 8));
        for (int state = 0; state <= 6; state++) {
            harpy.setAttackState(state);
            near(h, harpy.getAttackState(), state, "Harpy attack state");
        }
        check(h, !harpy.causeFallDamage(100, 1, h.getLevel().damageSources().fall()), "Harpy fall damage");
        harpy.setAttackState(HarpyEntity.STATE_IDLE);
        harpy.delaySpecialAttacks();
        check(h, !harpy.canStartSpecialAttack(), "Harpy special attack delay");
        h.succeed();
    }

    private static void slotRules(GameTestHelper h) {
        var player = player(h);
        Map<String, net.minecraft.world.item.Item> items = Map.of("head", OlympusItems.HELMET_OF_HADES.get(), "feet", OlympusItems.HERMES_SANDALS.get(), "bracelet", OlympusItems.BRACERS_OF_ZEUS.get(), "belt", OlympusItems.INSTRUMENTS_OF_HEPHAESTUS.get(), "jewelry", OlympusItems.PERSEPHONE_CUP.get());
        items.forEach((slot, item) -> {
            var curio = (ICurioItem) item;
            var context = new SlotContext(slot, player, 0, false, true);
            check(h, curio.canEquip(context, new ItemStack(item)), "Valid slot rejected: " + slot);
            check(h, curio.canEquipFromUse(context, new ItemStack(item)), "Use equip rejected: " + slot);
            check(h, !curio.canEquip(new SlotContext("invalid", player, 0, false, true), new ItemStack(item)), "Invalid slot accepted");
            equip(h, player, slot, item);
        });
        h.succeed();
    }

    private static void cupCharges(GameTestHelper h) {
        ItemStack cup = new ItemStack(OlympusItems.PERSEPHONE_CUP.get());
        PersephoneCupItem.setSoulCharges(cup, 999);
        near(h, PersephoneCupItem.getSoulCharges(cup), 40, "Cup upper clamp");
        near(h, cup.get(DataComponents.CUSTOM_MODEL_DATA).floats().getFirst(), 40, "Cup fill model");
        PersephoneCupItem.setSoulCharges(cup, -1);
        near(h, PersephoneCupItem.getSoulCharges(cup), 0, "Cup lower clamp");
        check(h, !cup.has(DataComponents.CUSTOM_MODEL_DATA), "Empty cup model data");
        h.succeed();
    }

    private static void cupSaturation(GameTestHelper h) {
        ItemStack cup = new ItemStack(OlympusItems.PERSEPHONE_CUP.get());
        for (int i = 0; i < 50; i++) PersephoneCupItem.addSoulCharge(cup);
        near(h, PersephoneCupItem.getSoulCharges(cup), 40, "Soul saturation");
        h.succeed();
    }

    private static void cupRequiresFullCharge(GameTestHelper h) {
        var player = player(h);
        ItemStack cup = equip(h, player, "jewelry", OlympusItems.PERSEPHONE_CUP.get());
        PersephoneCupItem.setSoulCharges(cup, 39);
        check(h, !PersephoneCupItem.tryActivateAbility(player), "Partially filled cup prevented death");
        near(h, PersephoneCupItem.getSoulCharges(cup), 39, "Failed ability consumed souls");
        h.succeed();
    }

    private static void cupProtection(GameTestHelper h) {
        var player = player(h);
        ItemStack cup = equip(h, player, "jewelry", OlympusItems.PERSEPHONE_CUP.get());
        PersephoneCupItem.setSoulCharges(cup, 40);
        player.setHealth(1);
        player.hurtServer(h.getLevel(), h.getLevel().damageSources().generic(), 100);
        check(h, player.isAlive(), "Cup did not intercept lethal damage");
        near(h, player.getHealth(), 6, "Cup restored health");
        near(h, PersephoneCupItem.getSoulCharges(cup), 20, "Cup soul cost");
        check(h, player.hasEffect(MobEffects.REGENERATION), "Cup regeneration");
        h.succeed();
    }

    private static void helmetProtection(GameTestHelper h) {
        var player = player(h);
        ItemStack helmet = equip(h, player, "head", OlympusItems.HELMET_OF_HADES.get());
        player.setHealth(1);
        player.hurtServer(h.getLevel(), h.getLevel().damageSources().generic(), 100);
        near(h, player.getHealth(), 10, "Helmet restored health");
        check(h, player.hasEffect(OlympusMobEffects.INVISIBILITY_OF_HADES), "Helmet invisibility");
        check(h, player.getCooldowns().isOnCooldown(helmet), "Helmet cooldown");
        check(h, !HelmetOfHadesItem.tryActivateAbility(player), "Helmet bypassed cooldown");
        h.succeed();
    }

    private static void helmetPriority(GameTestHelper h) {
        var player = player(h);
        equip(h, player, "head", OlympusItems.HELMET_OF_HADES.get());
        ItemStack cup = equip(h, player, "jewelry", OlympusItems.PERSEPHONE_CUP.get());
        PersephoneCupItem.setSoulCharges(cup, 40);
        player.setHealth(1);
        player.hurtServer(h.getLevel(), h.getLevel().damageSources().generic(), 100);
        near(h, PersephoneCupItem.getSoulCharges(cup), 40, "Helmet must take priority over cup");
        near(h, player.getHealth(), 10, "Helmet priority healing");
        h.succeed();
    }

    private static void hadesTargeting(GameTestHelper h) {
        var player = player(h);
        player.addEffect(new MobEffectInstance(OlympusMobEffects.INVISIBILITY_OF_HADES, 600));
        Mob mob = target(h, 6, 8);
        mob.setTarget(player);
        check(h, mob.getTarget() == null, "Hidden player targeted");
        check(h, !player.canBeSeenAsEnemy(), "Hades mixin did not hide player");
        h.succeed();
    }

    private static void hadesDuration(GameTestHelper h) {
        var player = player(h);
        player.addEffect(new MobEffectInstance(OlympusMobEffects.INVISIBILITY_OF_HADES, 600));
        InvisibilityOfHadesEffect.shortenAfterAttack(player);
        near(h, player.getEffect(OlympusMobEffects.INVISIBILITY_OF_HADES).getDuration(), 300, "Attack halves invisibility");
        h.succeed();
    }

    private static void stunTravel(GameTestHelper h) {
        Mob mob = target(h, 8, 8);
        mob.addEffect(new MobEffectInstance(OlympusMobEffects.LIGHTNING_STUN, 100));
        mob.setDeltaMovement(0.5, 0, 0.5);
        Vec3 before = mob.position();
        mob.travel(new Vec3(1, 0, 1));
        near(h, mob.getX(), before.x, "Stun X movement");
        near(h, mob.getZ(), before.z, "Stun Z movement");
        near(h, mob.getAttributeValue(Attributes.ATTACK_DAMAGE), 0, "Stun damage suppression");
        h.succeed();
    }

    private static void hermesJumps(GameTestHelper h) {
        var player = player(h);
        equip(h, player, "feet", OlympusItems.HERMES_SANDALS.get());
        player.setOnGround(false);
        for (int i = 0; i < 3; i++) {
            player.setDeltaMovement(Vec3.ZERO);
            HermesSandalsItem.tryActiveAbility(player);
            check(h, player.getDeltaMovement().y > 0, "Extra jump " + i);
        }
        player.setDeltaMovement(Vec3.ZERO);
        HermesSandalsItem.tryActiveAbility(player);
        near(h, player.getDeltaMovement().y, 0, "Fourth jump accepted");
        player.setOnGround(true);
        HermesSandalsItem.rechargeExtraJumps(player);
        player.setOnGround(false);
        HermesSandalsItem.tryActiveAbility(player);
        check(h, player.getDeltaMovement().y > 0, "Jump recharge");
        h.succeed();
    }

    private static void hermesInvalid(GameTestHelper h) {
        check(h, !HermesSandalsItem.canExtraJump(player(h)), "Jump without sandals");
        var player = player(h);
        equip(h, player, "feet", OlympusItems.HERMES_SANDALS.get());
        player.setOnGround(true);
        check(h, !HermesSandalsItem.canExtraJump(player), "Ground jump");
        player.setOnGround(false);
        player.getAbilities().flying = true;
        check(h, !HermesSandalsItem.canExtraJump(player), "Creative flight jump");
        h.succeed();
    }

    private static void repairTool(GameTestHelper h) {
        var player = player(h);
        ItemStack instruments = equip(h, player, "belt", OlympusItems.INSTRUMENTS_OF_HEPHAESTUS.get());
        ItemStack first = new ItemStack(Items.DIAMOND_PICKAXE);
        ItemStack second = new ItemStack(Items.IRON_PICKAXE);
        first.setDamageValue(100);
        second.setDamageValue(50);
        player.getInventory().setItem(0, first);
        player.getInventory().setItem(1, second);
        ((InstrumentsOfHephaestusItem) instruments.getItem()).curioTick(new SlotContext("belt", player, 0, false, true), instruments);
        near(h, first.getDamageValue(), 70, "Repair amount");
        near(h, second.getDamageValue(), 50, "Only most damaged tool repaired");
        check(h, player.getCooldowns().isOnCooldown(instruments), "Repair cooldown");
        h.succeed();
    }

    private static void repairCooldown(GameTestHelper h) {
        var player = player(h);
        ItemStack instruments = equip(h, player, "belt", OlympusItems.INSTRUMENTS_OF_HEPHAESTUS.get());
        long end = h.getLevel().getGameTime() + 1000;
        CustomData.update(DataComponents.CUSTOM_DATA, instruments, tag -> tag.putLong("olympus_hephaestus_cooldown_end", end));
        InstrumentsOfHephaestusItem.reduceCooldownOnKill(player);
        near(h, instruments.get(DataComponents.CUSTOM_DATA).copyTag().getLongOr("olympus_hephaestus_cooldown_end", 0), end - 100, "Kill reduces repair cooldown by five seconds");
        h.succeed();
    }

    private static void lyreBreeding(GameTestHelper h) {
        var player = player(h);
        var adult = h.spawn(EntityTypes.COW, new BlockPos(9, 2, 8));
        var baby = h.spawn(EntityTypes.COW, new BlockPos(10, 2, 8));
        baby.setBaby(true);
        ItemStack lyre = new ItemStack(OlympusItems.APHRODITE_LYRE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, lyre);
        lyre.getItem().use(h.getLevel(), player, InteractionHand.MAIN_HAND);
        lyre.getItem().onUseTick(h.getLevel(), player, lyre, AphroditeLyreItem.DURATION_TICKS);
        check(h, adult.isInLove(), "Adult did not enter love mode");
        check(h, !baby.isInLove(), "Baby entered love mode");
        lyre.getItem().releaseUsing(lyre, h.getLevel(), player, 100);
        check(h, player.getCooldowns().isOnCooldown(lyre), "Lyre cooldown");
        h.succeed();
    }

    private static void zeusLightning(GameTestHelper h) {
        var player = player(h);
        ItemStack bracers = equip(h, player, "bracelet", OlympusItems.BRACERS_OF_ZEUS.get());
        Mob first = target(h, 7, 8);
        Mob second = target(h, 9, 8);
        BracersOfZeusItem.tryActivateAbility(first, player, h.getLevel().damageSources().playerAttack(player), 1);
        near(h, first.getHealth(), 92, "Lightning damage");
        near(h, second.getHealth(), 96, "Chain lightning damage");
        check(h, first.hasEffect(OlympusMobEffects.LIGHTNING_STUN), "Lightning stun");
        check(h, player.getCooldowns().isOnCooldown(bracers), "Lightning cooldown");
        BracersOfZeusItem.tryActivateAbility(first, player, h.getLevel().damageSources().playerAttack(player), 1);
        near(h, first.getHealth(), 92, "Cooldown allowed another strike");
        h.succeed();
    }

    private static void aresCharge(GameTestHelper h) {
        var player = player(h);
        ItemStack spear = new ItemStack(OlympusItems.SPEAR_OF_ARES.get());
        check(h, !SpearOfAresItem.isSpecialAbilityCharged(spear), "New spear charged");
        SpearOfAresItem.setSpecialAbilityCharged(spear, player, true);
        check(h, SpearOfAresItem.isSpecialAbilityCharged(spear), "Spear did not charge");
        SpearOfAresItem.startSpecialAbilityCooldown(spear, h.getLevel());
        check(h, !SpearOfAresItem.isSpecialAbilityReady(spear, h.getLevel()), "Spear ability cooldown");
        h.succeed();
    }

    private static void aresLanding(GameTestHelper h) {
        var player = player(h);
        ItemStack spear = new ItemStack(OlympusItems.SPEAR_OF_ARES.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, spear);
        SpearOfAresItem.setSpecialAbilityCharged(spear, player, true);
        player.setShiftKeyDown(true);
        check(h, SpearOfAresItem.handleSpecialLanding(player, 4), "Charged landing rejected");
        check(h, !SpearOfAresItem.isSpecialAbilityCharged(spear), "Landing did not consume charge");
        check(h, !h.getLevel().getEntitiesOfClass(SummoningSpearsEntity.class, player.getBoundingBox().inflate(2)).isEmpty(), "Landing did not summon spears");
        h.succeed();
    }

    private static void aresUncharged(GameTestHelper h) {
        var player = player(h);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OlympusItems.SPEAR_OF_ARES.get()));
        player.setShiftKeyDown(true);
        check(h, !SpearOfAresItem.handleSpecialLanding(player, 4), "Uncharged ability accepted");
        h.succeed();
    }

    private static void summonedDamage(GameTestHelper h) {
        var player = player(h);
        Mob mob = target(h, 9, 8);
        h.getLevel().addFreshEntity(new SummoningSpearsEntity(h.getLevel(), player));
        h.runAfterDelay(8, () -> {
            near(h, mob.getHealth(), 85, "Summoned spear damage");
            h.runAfterDelay(25, () -> {
                near(h, mob.getHealth(), 85, "Summoned spears damaged twice");
                h.succeed();
            });
        });
    }

    private static void poppyGrowth(GameTestHelper h) {
        BlockPos flower = new BlockPos(8, 2, 8);
        BlockPos crop = new BlockPos(9, 2, 8);
        h.setBlock(flower.below(), Blocks.DIRT);
        h.setBlock(crop.below(), Blocks.FARMLAND);
        h.setBlock(flower, OlympusBlocks.POPPY_OF_DEMETER.get());
        h.setBlock(crop, Blocks.WHEAT);
        h.runAfterDelay(55, () -> {
            check(h, h.getBlockState(crop).getValue(CropBlock.AGE) > 0, "Poppy did not grow wheat");
            h.succeed();
        });
    }

    private static void roseGrowth(GameTestHelper h) {
        BlockPos pos = new BlockPos(8, 2, 8);
        h.setBlock(pos.below(), Blocks.STONE);
        h.setBlock(pos.below().east(), Blocks.STONE);
        h.setBlock(pos.below().west(), Blocks.STONE);
        BlockState state = OlympusBlocks.CLIMBING_ROSE.get().defaultBlockState().setValue(net.minecraft.world.level.block.MultifaceBlock.getFaceProperty(Direction.DOWN), true);
        h.setBlock(pos, state);
        var rose = (ClimbingRoseBlock) state.getBlock();
        check(h, rose.isValidBonemealTarget(h.getLevel(), h.absolutePos(pos), state, BonemealSource.INTERACTION), "Rose not growable");
        rose.performBonemeal(h.getLevel(), h.getLevel().getRandom(), h.absolutePos(pos), state, BonemealSource.INTERACTION);
        check(h, h.getBlockState(pos.east()).is(rose) || h.getBlockState(pos.west()).is(rose), "Rose did not spread");
        h.succeed();
    }

    private static void cloudCollision(GameTestHelper h) {
        var player = player(h);
        BlockPos pos = h.absolutePos(new BlockPos(8, 2, 8));
        BlockState state = OlympusBlocks.AIR_CLOUD_BLOCK.get().defaultBlockState();
        player.fallDistance = 0;
        check(h, state.getCollisionShape(h.getLevel(), pos, CollisionContext.of(player)).isEmpty(), "Cloud blocks normal movement");
        player.fallDistance = 4;
        near(h, state.getCollisionShape(h.getLevel(), pos, CollisionContext.of(player)).max(Direction.Axis.Y), 0.9, "Cloud landing height");
        ((AirCloudBlock) state.getBlock()).fallOn(h.getLevel(), state, pos, player, 4);
        near(h, player.fallDistance, 0, "Cloud fall reset");
        h.succeed();
    }

    private static void unlockChest(GameTestHelper h) {
        var player = player(h);
        BlockPos pos = new BlockPos(8, 2, 8);
        h.setBlock(pos, OlympusBlocks.LOCKED_CHEST.get().defaultBlockState().setValue(LockedChestBlock.FACING, Direction.EAST));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        h.useBlock(pos, player);
        check(h, h.getBlockState(pos).is(OlympusBlocks.LOCKED_CHEST), "Wrong item unlocked chest");
        ItemStack key = new ItemStack(OlympusItems.PARTHENON_KEY.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, key);
        h.useBlock(pos, player);
        check(h, h.getBlockState(pos).is(Blocks.CHEST), "Key did not unlock chest");
        check(h, h.getBlockState(pos).getValue(ChestBlock.FACING) == Direction.EAST, "Chest facing changed");
        near(h, key.getCount(), 1, "Chest key consumption");
        h.succeed();
    }

    private static void spawnerWaves(GameTestHelper h) {
        var player = player(h);
        BlockPos pos = new BlockPos(8, 1, 8);
        h.setBlock(pos, OlympusBlocks.PARTHENON_SPAWNER.get());
        var spawner = h.getBlockEntity(pos, ParthenonSpawnerBlockEntity.class);
        ParthenonSpawnerBlockEntity.serverTick(h.getLevel(), h.absolutePos(pos), h.getBlockState(pos), spawner);
        var bounds = new net.minecraft.world.phys.AABB(h.absolutePos(pos)).inflate(10);
        var first = h.getLevel().getEntitiesOfClass(HarpyEntity.class, bounds);
        near(h, first.size(), 2, "First wave count");
        check(h, first.stream().noneMatch(HarpyEntity::isElite), "First wave elite");
        first.forEach(Entity::discard);
        ParthenonSpawnerBlockEntity.serverTick(h.getLevel(), h.absolutePos(pos), h.getBlockState(pos), spawner);
        h.runAfterDelay(42, () -> {
            var second = h.getLevel().getEntitiesOfClass(HarpyEntity.class, bounds);
            near(h, second.size(), 3, "Second wave count");
            near(h, second.stream().filter(HarpyEntity::isElite).count(), 1, "Second wave elite count");
            second.forEach(Entity::discard);
            h.runAfterDelay(25, () -> {
                check(h, !h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, bounds, item -> item.getItem().is(OlympusItems.PARTHENON_KEY)).isEmpty(), "Spawner did not reward key");
                h.succeed();
            });
        });
    }

    private static void artemisAttachment(GameTestHelper h) {
        var arrow = h.spawn(EntityTypes.ARROW, new BlockPos(8, 3, 8));
        check(h, arrow instanceof ArtemisArrow, "Arrow mixin missing");
        ArtemisArrow artemis = (ArtemisArrow) arrow;
        artemis.olympus$setArtemisArrow(true);
        check(h, artemis.olympus$isArtemisArrow(), "Arrow attachment not stored");
        artemis.olympus$setArtemisArrow(false);
        check(h, !artemis.olympus$isArtemisArrow(), "Arrow attachment not removed");
        h.succeed();
    }

    private static void projectileLifecycle(GameTestHelper h) {
        OlympusEntities.ENTITIES.getEntries().forEach(entry -> {
            if (entry.get() != OlympusEntities.HARPY.get() && entry.get() != OlympusEntities.ELITE_HARPY.get()) {
                Entity entity = entry.get().create(h.getLevel(), EntitySpawnReason.COMMAND);
                check(h, entity != null, "Entity factory " + entry.getId());
                if (entity instanceof AbsorbedSoulEntity) {
                    check(h, entity.getMoveSimulationType() == net.minecraft.world.entity.MoveSimulationType.SERVER_AND_CLIENT, "Soul movement must run on both sides like vanilla XP orbs");
                }
                entity.setPos(h.absoluteVec(new Vec3(8, 4, 8)));
                h.getLevel().addFreshEntity(entity);
            }
        });
        h.runAfterDelay(10, h::succeed);
    }

    private static void weaponAttributes(GameTestHelper h) {
        var player = player(h);
        ItemStack trident = new ItemStack(OlympusItems.POSEIDON_TRIDENT.get());
        ItemStack spear = new ItemStack(OlympusItems.SPEAR_OF_ARES.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, spear);
        check(h, spear.get(DataComponents.ATTACK_ANIMATION).type() == net.minecraft.world.item.SwingAnimationType.STAB, "Ares stab animation");
        near(h, spear.get(DataComponents.ATTACK_ANIMATION).duration(), 10, "Ares stab duration");
        near(h, trident.getMaxDamage(), 2000, "Trident durability");
        near(h, spear.getMaxDamage(), 2000, "Spear durability");
        check(h, spear.has(DataComponents.PIERCING_WEAPON), "Ares piercing weapon");
        h.succeed();
    }

    private static void dataResources(GameTestHelper h) {
        var access = h.getLevel().registryAccess();
        check(h, access.lookupOrThrow(Registries.STRUCTURE).getValue(Olympus.of("celestial_parthenon")) != null, "Parthenon structure missing");
        check(h, access.lookupOrThrow(Registries.TEMPLATE_POOL).getValue(Olympus.of("celestial_parthenon")) != null, "Parthenon pool missing");
        check(h, access.lookupOrThrow(Registries.FEATURE).getValue(Olympus.of("pentelic_marble")) != null, "Marble feature missing");
        check(h, h.getLevel().getStructureTemplateManager().get(Olympus.of("celestial_parthenon")).isPresent(), "Parthenon template missing");
        check(h, h.getLevel().getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Olympus.of("chests/parthenon_chest"))) != net.minecraft.world.level.storage.loot.LootTable.EMPTY, "Parthenon loot missing");
        h.succeed();
    }

    private static void hitEntity(Entity projectile, Entity target) {
        try {
            Class<?> type = projectile.getClass();
            java.lang.reflect.Method method = null;
            while (type != null && method == null) {
                try {
                    method = type.getDeclaredMethod("onHitEntity", net.minecraft.world.phys.EntityHitResult.class);
                } catch (NoSuchMethodException ignored) {
                    type = type.getSuperclass();
                }
            }
            if (method == null) throw new NoSuchMethodException("onHitEntity");
            method.setAccessible(true);
            method.invoke(projectile, new net.minecraft.world.phys.EntityHitResult(target));
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Could not exercise projectile impact", exception);
        }
    }

    private static void harpyProjectileDamage(GameTestHelper h, boolean elite) {
        HarpyEntity owner = h.spawn((elite ? OlympusEntities.ELITE_HARPY : OlympusEntities.HARPY).get(), new BlockPos(8, 3, 3));
        owner.setNoAi(true);
        Mob target = target(h, 8, 8);
        target.hurtServer(h.getLevel(), h.getLevel().damageSources().generic(), 4);
        check(h, target.damageCooldownTime > 10, "Initial damage did not start cooldown");
        var projectile = new HarpyProjectileEntity(h.getLevel(), owner, target);
        hitEntity(projectile, target);
        near(h, target.getHealth(), elite ? 92 : 96, "Harpy projectile damage during cooldown");
        check(h, projectile.isRemoved(), "Harpy projectile did not disappear on impact");
        h.succeed();
    }

    private static void tridentDamage(GameTestHelper h) {
        var player = player(h);
        Mob direct = target(h, 7, 8);
        Mob splash = target(h, 9, 8);
        Mob distant = target(h, 14, 8);
        var trident = new PoseidonTridentEntity(h.getLevel(), player, new ItemStack(OlympusItems.POSEIDON_TRIDENT.get()));
        trident.setPos(direct.position());
        hitEntity(trident, direct);
        near(h, direct.getHealth(), 90, "Trident direct damage");
        near(h, splash.getHealth(), 90, "Trident splash damage");
        near(h, distant.getHealth(), 100, "Trident splash radius");
        near(h, player.getHealth(), 20, "Trident splash hurt owner");
        h.succeed();
    }

    private static HarpyEntity combatHarpy(GameTestHelper h, boolean elite, Mob target) {
        var harpy = h.spawn((elite ? OlympusEntities.ELITE_HARPY : OlympusEntities.HARPY).get(), new BlockPos(8, 2, 3));
        harpy.setNoAi(true);
        harpy.setTarget(target);
        return harpy;
    }

    private static void harpyShooting(GameTestHelper h, boolean elite) {
        Mob target = target(h, 8, 11);
        var harpy = combatHarpy(h, elite, target);
        var goal = new HarpyProjectileGoal(harpy, 30, 17, 240);
        check(h, goal.canUse(), "Harpy ranged attack cannot start");
        goal.start();
        near(h, harpy.getAttackState(), HarpyEntity.STATE_SHOT, "Ranged animation state");
        for (int i = 0; i < 16; i++) goal.tick();
        var bounds = new net.minecraft.world.phys.AABB(h.absolutePos(new BlockPos(8, 3, 8))).inflate(12);
        near(h, h.getLevel().getEntitiesOfClass(HarpyProjectileEntity.class, bounds).size(), 0, "Projectile released too early");
        goal.tick();
        near(h, h.getLevel().getEntitiesOfClass(HarpyProjectileEntity.class, bounds).size(), elite ? 3 : 1, "Projectile volley size");
        goal.stop();
        near(h, harpy.getAttackState(), HarpyEntity.STATE_IDLE, "Ranged attack state reset");
        check(h, !harpy.canStartSpecialAttack(), "Post-shot special attack delay");
        h.succeed();
    }

    private static void harpyMelee(GameTestHelper h, boolean elite) {
        Mob target = target(h, 8, 4);
        var harpy = combatHarpy(h, elite, target);
        var goal = new HarpyMeleeGoal(harpy, 20, 20);
        check(h, goal.canUse(), "Harpy melee cannot start");
        goal.start();
        for (int i = 0; i < 20; i++) goal.tick();
        near(h, target.getHealth(), elite ? 92 : 95, "Melee damage must apply exactly once");
        check(h, !goal.canContinueToUse(), "Melee animation exceeded 20 ticks");
        goal.stop();
        check(h, !goal.canUse(), "Melee cooldown absent");
        h.succeed();
    }

    private static void harpyDash(GameTestHelper h) {
        var harpy = combatHarpy(h, false, target(h, 8, 11));
        var goal = new HarpyDashGoal(harpy, 19, 17);
        check(h, goal.canUse(), "Dash cannot start");
        goal.start();
        near(h, harpy.getAttackState(), HarpyEntity.STATE_DASH_PREPARING, "Dash preparation state");
        for (int i = 0; i < 25; i++) goal.tick();
        check(h, harpy.getAttackState() == HarpyEntity.STATE_DASHING || harpy.getAttackState() == HarpyEntity.STATE_DASH_ENDING, "Dash did not leave preparation");
        goal.stop();
        near(h, harpy.getDeltaMovement().length(), 0, "Dash stop movement");
        check(h, !harpy.noPhysics, "Dash stop restored collision");
        h.succeed();
    }

    private static void harpyFlight(GameTestHelper h) {
        var harpy = h.spawn(OlympusEntities.HARPY.get(), new BlockPos(8, 5, 8));
        harpy.setNoAi(true);
        var flight = new HarpyFlightGoal(harpy);
        check(h, flight.canUse(), "Idle harpy cannot fly");
        flight.start();
        for (int i = 0; i < 30; i++) flight.tick();
        harpy.setTarget(target(h, 8, 11));
        check(h, !flight.canContinueToUse(), "Idle flight ignored combat target");
        flight.stop();
        harpy.setAttackState(HarpyEntity.STATE_IDLE);
        var retreat = new HarpyRetreatGoal(harpy);
        check(h, retreat.canUse(), "Combat retreat cannot start");
        retreat.start();
        for (int i = 0; i < 20; i++) retreat.tick();
        retreat.stop();
        check(h, Double.isFinite(harpy.getDeltaMovement().length()), "Retreat produced invalid movement");
        h.succeed();
    }

    private static void harpyDodgeGuards(GameTestHelper h) {
        var harpy = h.spawn(OlympusEntities.HARPY.get(), new BlockPos(8, 4, 8));
        harpy.setNoAi(true);
        var goal = new HarpyProjectileDodgeGoal(harpy);
        check(h, !goal.canUse(), "Dodge started without a projectile");
        harpy.setAttackState(HarpyEntity.STATE_DASHING);
        check(h, !goal.canUse(), "Dodge interrupted dash");
        h.succeed();
    }

    private static void cupPersistence(GameTestHelper h) {
        var cup = new ItemStack(OlympusItems.PERSEPHONE_CUP.get());
        PersephoneCupItem.setSoulCharges(cup, 27);
        var ops = net.minecraft.resources.RegistryOps.create(net.minecraft.nbt.NbtOps.INSTANCE, h.getLevel().registryAccess());
        var saved = ItemStack.CODEC.encodeStart(ops, cup).getOrThrow();
        var restored = ItemStack.CODEC.parse(ops, saved).getOrThrow();
        near(h, PersephoneCupItem.getSoulCharges(restored), 27, "Saved cup charges");
        check(h, ItemStack.isSameItemSameComponents(cup, restored), "Cup components did not survive serialization");
        h.succeed();
    }

    private static void soulCollection(GameTestHelper h) {
        var player = player(h);
        h.getLevel().getServer().getPlayerList().getPlayersByUUID().put(player.getUUID(), player);
        var cup = equip(h, player, "jewelry", OlympusItems.PERSEPHONE_CUP.get());
        var mob = target(h, 8, 9);
        PersephoneCupItem.spawnSoulOnKill(mob, player);
        PersephoneCupItem.spawnSoulOnKill(mob, player);
        var souls = h.getLevel().getEntitiesOfClass(AbsorbedSoulEntity.class, mob.getBoundingBox().inflate(3));
        near(h, souls.size(), 1, "A kill must spawn exactly one soul");
        var soul = souls.getFirst();
        soul.playerTouch(player);
        near(h, PersephoneCupItem.getSoulCharges(cup), 0, "Soul collected before 20 tick delay");
        h.runAfterDelay(23, () -> {
            try {
                soul.playerTouch(player);
                near(h, PersephoneCupItem.getSoulCharges(cup), 1, "Soul collection did not charge cup");
                check(h, soul.isRemoved(), "Collected soul did not despawn");
                h.succeed();
            } finally {
                h.getLevel().getServer().getPlayerList().getPlayersByUUID().remove(player.getUUID());
            }
        });
    }

    private static void artemisShot(GameTestHelper h) {
        var player = player(h);
        var bow = new ItemStack(OlympusItems.BOW_OF_ARTEMIS.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, bow);
        player.getInventory().setItem(1, new ItemStack(Items.ARROW, 2));
        int duration = bow.getItem().getUseDuration(bow, player);
        bow.getItem().releaseUsing(bow, h.getLevel(), player, duration - 20);
        var arrows = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.projectile.arrow.AbstractArrow.class, player.getBoundingBox().inflate(4));
        near(h, arrows.size(), 1, "Bow projectile count");
        var arrow = arrows.getFirst();
        check(h, ((ArtemisArrow) arrow).olympus$isArtemisArrow(), "Bow did not mark Artemis arrow");
        check(h, Math.abs(arrow.getDeltaMovement().length() - 3.6) < 0.15, "Artemis projectile speed including vanilla random spread");
        h.succeed();
    }

    private static void artemisHealing(GameTestHelper h) {
        var player = player(h);
        var wolf = h.spawn(EntityTypes.WOLF, new BlockPos(8, 2, 9));
        wolf.tame(player);
        wolf.setHealth(10);
        var arrow = h.spawn(EntityTypes.ARROW, new BlockPos(8, 3, 8));
        arrow.setOwner(player);
        arrow.setCritArrow(false);
        arrow.setBaseDamage(2);
        arrow.setDeltaMovement(2, 0, 0);
        ((ArtemisArrow) arrow).olympus$setArtemisArrow(true);
        hitEntity(arrow, wolf);
        near(h, wolf.getHealth(), 12, "Artemis arrow must heal owned pet by half damage");
        check(h, arrow.isRemoved(), "Healing arrow did not disappear");
        h.succeed();
    }

    private static void thunderboltThrow(GameTestHelper h) {
        var player = player(h);
        var stack = new ItemStack(OlympusItems.THUNDERBOLT.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var weapon = stack.getItem();
        check(h, stack.get(DataComponents.ATTRIBUTE_MODIFIERS).equals(net.minecraft.world.item.TridentItem.createAttributes()),
                "Thunderbolt melee should match a trident");
        int duration = weapon.getUseDuration(stack, player);
        player.setYRot(0);
        player.setXRot(0);
        Mob target = target(h, 8, 14);
        check(h, !weapon.releaseUsing(stack, h.getLevel(), player, duration - 9), "Early release");
        check(h, weapon.releaseUsing(stack, h.getLevel(), player, duration - 10), "Charged thunderbolt");
        check(h, !weapon.releaseUsing(stack, h.getLevel(), player, duration - 20), "Cooldown bypass");
        near(h, target.getHealth(), 100, "Lightning hit before projectile");
        near(h, stack.getCount(), 1, "Thunderbolt consumed");
        var shots = h.getLevel().getEntitiesOfClass(dev.xylonity.olympus.common.entity.projectile.ThunderboltEntity.class,
                player.getBoundingBox().inflate(2));
        near(h, shots.size(), 1, "One flying thunderbolt");
        for (int i = 0; i < 4 && shots.getFirst().isAlive(); i++) shots.getFirst().tick();
        check(h, shots.getFirst().isRemoved(), "Projectile did not stop on impact");
        near(h, target.getHealth(), 100 - OlympusConfig.INSTANCE.thunderboltDamage.get(), "Lightning damage");

        for (int tick = 1; tick < 60; tick++) player.getCooldowns().tick();
        check(h, player.getCooldowns().isOnCooldown(stack), "Throw cooldown ended before three seconds");
        player.getCooldowns().tick();
        var cow = h.spawn(EntityTypes.COW, new BlockPos(8, 2, 11));
        cow.setPos(h.absoluteVec(new Vec3(8, 2, 11)));
        player.setXRot(6);
        float previousHealth = target.getHealth();
        check(h, weapon.releaseUsing(stack, h.getLevel(), player, duration - 10), "Throw still blocked after three seconds");
        var second = h.getLevel().getEntitiesOfClass(dev.xylonity.olympus.common.entity.projectile.ThunderboltEntity.class,
                player.getBoundingBox().inflate(2)).getFirst();
        for (int i = 0; i < 4 && second.isAlive(); i++) second.tick();
        check(h, second.isRemoved() && cow.getHealth() < cow.getMaxHealth(), "Thunderbolt passed through a passive mob");
        near(h, target.getHealth(), previousHealth, "Thunderbolt hit a second mob");
        h.succeed();
    }

    private static void weaponThrow(GameTestHelper h, boolean ares) {
        var player = player(h);
        var stack = new ItemStack(ares ? OlympusItems.SPEAR_OF_ARES.get() : OlympusItems.POSEIDON_TRIDENT.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        int duration = stack.getItem().getUseDuration(stack, player);
        check(h, !stack.getItem().releaseUsing(stack, h.getLevel(), player, duration - 1), "Uncharged throw accepted");
        check(h, stack.getItem().releaseUsing(stack, h.getLevel(), player, duration - 20), "Charged throw rejected");
        var bounds = player.getBoundingBox().inflate(4);
        if (ares) {
            near(h, h.getLevel().getEntitiesOfClass(SpearOfAresEntity.class, bounds).size(), 1, "Ares projectile spawn");
            near(h, stack.getCount(), 1, "Ares throw consumed held spear");
            check(h, stack.has(DataComponents.UNBREAKABLE), "Ares spear should be unbreakable");
            near(h, stack.getDamageValue(), 0, "Ares throw changed unbreakable spear durability");
            check(h, player.getCooldowns().isOnCooldown(stack), "Ares throw cooldown");
        } else {
            near(h, h.getLevel().getEntitiesOfClass(PoseidonTridentEntity.class, bounds).size(), 1, "Trident projectile spawn");
            check(h, stack.isEmpty(), "Thrown trident was duplicated in hand");
        }
        h.succeed();
    }

    private static <T> void roundTrip(GameTestHelper h, net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, T> codec, T value) {
        var buffer = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), h.getLevel().registryAccess());
        try {
            codec.encode(buffer, value);
            check(h, value.equals(codec.decode(buffer)), "Payload codec round trip: " + value.getClass().getSimpleName());
            check(h, !buffer.isReadable(), "Payload codec left unread bytes");
        } finally {
            buffer.release();
        }
    }

    private static int adminCommand(ServerPlayer player, String command) {
        var server = player.level().getServer();
        var admin = server.createCommandSourceStack().withEntity(player);
        try {
            return server.getCommands().getDispatcher().execute("olympus " + command, admin);
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            throw new AssertionError(command, e);
        }
    }

    private static void fourThrones(GameTestHelper h) {
        var data = Pantheon.get(h.getLevel().getServer());
        var players = new java.util.ArrayList<ServerPlayer>();
        try {
            for (var god : God.values()) {
                var player = player(h);
                players.add(player);
                check(h, data.claim(god, player.getUUID(), god.name()), "Cannot assign " + god);
                Trials.advance(player, true);
                check(h, adminCommand(player, "quest completeall") == 1, "Complete remaining trials");
                check(h, adminCommand(player, "quest completeall") == 0, "No repeat rewards");
                if (god == God.POSEIDON) {
                    check(h, god.relics.size() == 2 && god.trials.get(12).target().equals("shipwreck"), "Poseidon path");
                    check(h, player.getInventory().getNonEquipmentItems().stream().anyMatch(s -> s.is(Items.HEART_OF_THE_SEA)),
                            "Missing Poseidon chapter IV reward");
                    check(h, god.reward(3).equals(Items.HEART_OF_THE_SEA.getDefaultInstance().getHoverName()), "Journal reward");
                }
                for (var item : god.relics) {
                    var relic = player.getInventory().getNonEquipmentItems().stream()
                            .filter(stack -> stack.is(item.get())).findFirst().orElseThrow();
                    check(h, Relics.allowed(player, relic), "Missing seal for " + item);
                    check(h, relic.is(net.minecraft.tags.TagKey.create(Registries.ITEM, Olympus.of("keep_on_death"))),
                            "Missing death protection for " + item);
                }
            }
            var caller = players.getFirst();
            caller.setYRot(0);
            caller.setXRot(0);
            var pos = caller.blockPosition().offset(0, -1, 6);
            h.getLevel().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
            check(h, data.full(), "Roster incomplete");
            var codec = Pantheon.TYPE.codecFactory().create(h.getLevel());
            var ops = net.minecraft.nbt.NbtOps.INSTANCE;
            var saved = codec.encodeStart(ops, data).getOrThrow();
            var restored = codec.parse(ops, saved).getOrThrow();
            check(h, restored.god(caller.getUUID()) == God.ZEUS && Pantheon.step(restored.seat(God.ARES)) == 15,
                    "Roster or progress lost on save");
            for (int size = 1; size <= 4; size++) {
                for (int i = 1; i < 4; i++) players.get(i).setGameMode(i < size ? GameType.SURVIVAL : GameType.SPECTATOR);
                if (size < 4) {
                    check(h, Kronos.summon(caller, false) == 0, "Missing warning for " + size);
                    check(h, !data.finale().contains("active"), "Boss spawned before confirmation");
                }
                check(h, Kronos.summon(caller, size < 4) == 1, "Cannot summon in group of " + size);
                check(h, Kronos.summon(caller, true) == 0, "Second Kronos summoned");
                var bosses = h.getLevel().getEntitiesOfClass(Kronos.class, caller.getBoundingBox().inflate(10));
                check(h, bosses.size() == 1, "Kronos count");
                var boss = bosses.getFirst();
                if (size == 4) boss.hurtServer(h.getLevel(), boss.damageSources().genericKill(), 10000);
                boss.discard();
            }
            long now = h.getLevel().getOverworldClockTime();
            check(h, data.finale().getLongOr("nextSummon", 0) == now + 168000, "Seven days after victory");
            check(h, Kronos.summon(caller, false) == 0, "Cooldown ignored");
            data.finale().putLong("nextSummon", now + 1);
            check(h, Kronos.remainingDays(h.getLevel()) == 1 && Kronos.summon(caller, false) == 0, "Last cooldown tick");
            data.finale().putLong("nextSummon", now);
            check(h, Kronos.summon(caller, false) == 1, "Rematch on day seven");
            h.getLevel().getEntitiesOfClass(Kronos.class, caller.getBoundingBox().inflate(10)).forEach(Kronos::discard);
            data.release(God.ZEUS);
            data.finale().putLong("nextSummon", now + 168000);
            check(h, adminCommand(caller, "kronos summon") == 1, "Admin bypasses cooldown and ascension");
            check(h, adminCommand(caller, "kronos summon") == 0, "Admin cannot duplicate Kronos");
            h.getLevel().getEntitiesOfClass(Kronos.class, caller.getBoundingBox().inflate(10)).forEach(Kronos::discard);
        } finally {
            data.finale().remove("nextSummon");
            for (var god : God.values()) data.release(god);
        }
        h.succeed();
    }

    private static Kronos finalPhaseBoss(GameTestHelper h, Vec3 origin) {
        var boss = OlympusEntities.KRONOS.get().create(h.getLevel(), EntitySpawnReason.COMMAND);
        boss.setPos(origin);
        boss.setNoGravity(true);
        boss.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        h.getLevel().addFreshEntity(boss);
        boss.setHealth(boss.getMaxHealth() * 0.15F);
        return boss;
    }

    private static void kronosPrison(GameTestHelper h) {
        // FakePlayerNetHandler drops teleport packets without updating the server position.
        var captive = preparePlayer(h, new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "Captive")) {
            @Override
            public void teleportTo(double x, double y, double z) {
                setPos(x, y, z);
            }
        });
        var ally = player(h);
        // Keep other tests' players outside the enlarged encounter radius.
        var start = captive.position().add(0, 60, 0);
        var config = OlympusConfig.INSTANCE;
        for (int attempt = 0; attempt < 3; attempt++) {
            captive.setPos(start);
            captive.setOnGround(true);
            ally.setPos(start.add(2, 0, 0));
            ally.setShiftKeyDown(false);
            var boss = finalPhaseBoss(h, start.add(0, 0, 3));
            for (int i = 0; i < Math.min(30, config.kronosEnragedRecoveryTicks.get()); i++) boss.tick();
            captive.setPos(start.add(-1, 0, 0));
            boss.tick();
            near(h, captive.distanceToSqr(start), 0, "Prison holds the nearest player");
            if (attempt == 0) {
                ally.setShiftKeyDown(true);
                for (int i = 0; i < 19; i++) boss.tick();
                captive.setPos(start.add(-1, 0, 0));
                boss.tick();
                near(h, captive.distanceToSqr(start), 0, "Full second required to break chains");
            } else if (attempt == 1) {
                ally.setGameMode(GameType.SPECTATOR);
                boss.tick();
                ally.setGameMode(GameType.SURVIVAL);
            } else {
                for (int i = 1; i < config.kronosPrisonSeconds.get() * 20; i++) boss.tick();
            }
            near(h, captive.getHealth(), 20 - (attempt == 2 ? config.kronosPrisonDamage.get() : 0),
                    "Only an expired prison hurts the captive, aura suspended");
            captive.setPos(start.add(-1, 0, 0));
            boss.tick();
            near(h, captive.distanceToSqr(start), 1, "Prison released after rescue, losing ally or timeout");
            boss.discard();
        }
        h.succeed();
    }

    private static void kronosDivine(GameTestHelper h) {
        var player = player(h);
        // Keep both sides of the aura clear of the test structure walls.
        player.setPos(player.position().add(0, 180, 0));
        var config = OlympusConfig.INSTANCE;
        var boss = finalPhaseBoss(h, player.position().add(0, 0, 3));
        boss.setHealth(boss.getMaxHealth() * 0.16F);
        boss.tick();
        check(h, !boss.isDivine(), "No premature divine phase");
        boss.setHealth(boss.getMaxHealth() * 0.15F);
        player.setOnGround(true);
        boss.tick();
        check(h, boss.isDivine(), "Divine form at exactly 15 percent");
        boss.heal(10);
        for (int i = 1; i < config.kronosAuraIntervalTicks.get() - 1; i++) {
            boss.tick();
            if (i == config.kronosEnragedRecoveryTicks.get()) {
                player.setPos(boss.position().add(0, 0, config.kronosAuraRadius.get() - 1));
            }
        }
        check(h, boss.isDivine(), "Soul healing cannot undo divine form");
        near(h, player.getHealth(), 20, "Aura has an initial warning");
        var outside = player(h);
        outside.setPos(boss.position().add(0, 0, -config.kronosAuraRadius.get() - 1));
        boss.tick();
        near(h, player.getHealth(), 20 - config.kronosAuraDamage.get(), "Divine pulse hits in range");
        near(h, outside.getHealth(), 20, "Outside the fire ring is safe");
        boss.discard();
        h.succeed();
    }

    private static void kronosCombat(GameTestHelper h) {
        var player = player(h);
        var boss = OlympusEntities.KRONOS.get().create(h.getLevel(), EntitySpawnReason.COMMAND);
        // Run above the test barriers so distant targets remain in sight.
        player.setPos(player.position().add(0, 120, 0));
        var origin = player.position().add(0, 0, 4);
        boss.setPos(origin);
        boss.setNoGravity(true);
        boss.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        h.getLevel().addFreshEntity(boss);
        player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(300);
        player.setHealth(300);
        var config = OlympusConfig.INSTANCE;
        float damage = config.kronosDamage.get();
        int recovery = config.kronosRecoveryTicks.get();
        int enragedRecovery = config.kronosEnragedRecoveryTicks.get();
        float multiplier = config.kronosEnragedDamageMultiplier.get().floatValue();

        for (int i = 0; i < 65; i++) boss.tick();
        near(h, player.getHealth(), 300, "Time fracture gives a full warning");
        player.setPos(origin.add(8, 0, 0));
        boss.tick();
        near(h, player.getHealth(), 300, "Time fracture stays at the marked position");
        for (int i = 0; i < recovery + 17; i++) boss.tick();
        near(h, player.getHealth(), 300, "Sickle windup");
        boss.setHealth(boss.getMaxHealth() - 20);
        var ally = player(h);
        ally.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
        ally.setHealth(100);
        ally.setPos(origin.add(8, 0, 1));
        boss.tick();
        near(h, boss.getHealth(), boss.getMaxHealth() - 20 + Math.min(1.5 * damage, config.kronosSoulHealCap.get()),
                "Soul drain is capped across both players");
        near(h, player.getHealth(), 300 - 1.5 * damage, "Sickle strikes inside the arc");

        player.damageCooldownTime = 0;
        ally.damageCooldownTime = 0;
        ally.setPos(origin.add(20, 0, 0));
        float beforeWave = ally.getHealth();
        for (int i = 0; i < recovery + 22; i++) boss.tick();
        player.setPos(origin.add(8, 1, 0));
        for (int i = 0; i < 15; i++) boss.tick();
        near(h, player.getHealth(), 300 - 1.5 * damage, "Jump clears the fire ring");

        near(h, ally.getHealth(), Math.max(0, beforeWave - damage), "Wave reaches twenty blocks");
        ally.setGameMode(GameType.SPECTATOR);
        boss.setHealth(boss.getMaxHealth() / 2);
        player.setPos(origin.add(8, 0, 0));
        for (int i = 0; i < Math.min(recovery, enragedRecovery); i++) boss.tick();
        player.setPos(origin.add(8, 0, -6.6));
        ally.setGameMode(GameType.SURVIVAL);
        ally.damageCooldownTime = 0;
        ally.setPos(origin.add(38, 0, 1.8));
        float beforeBeam = ally.getHealth();
        for (int i = 0; i < 24; i++) boss.tick();
        float afterBeam = 300 - 1.5F * damage - 1.5F * damage * multiplier;
        near(h, player.getHealth(), afterBeam, "Enraged side beam");
        near(h, ally.getHealth(), beforeBeam - 1.5F * damage * multiplier, "Wide beam reaches beyond 32 blocks");

        player.damageCooldownTime = 0;
        player.setPos(origin.add(16, 0, 0));
        ally.setPos(origin.add(-2, 0, 0));
        for (int i = 0; i < enragedRecovery + 29; i++) boss.tick();
        check(h, !player.hasEffect(MobEffects.SLOWNESS), "Clock grants time to reach safety");
        boss.tick();
        check(h, player.hasEffect(MobEffects.SLOWNESS) && player.hasEffect(MobEffects.MINING_FATIGUE),
                "Time field slows movement and attacks");
        check(h, !ally.hasEffect(MobEffects.SLOWNESS), "Gold circle protects the second player");
        ally.setGameMode(GameType.SPECTATOR);

        for (int i = 0; i < enragedRecovery + 17; i++) boss.tick();
        player.setPos(origin.add(2, 0, 0));
        boss.tick();
        near(h, player.getHealth(), afterBeam, "Moving escapes first bolt");
        player.setPos(origin.add(4.5, 0, 0));
        for (int i = 0; i < 15; i++) boss.tick();
        float bolt = damage * config.kronosStormDamageMultiplier.get().floatValue() * multiplier;
        near(h, player.getHealth(), afterBeam - bolt, "Second bolt targets the new position");
        player.damageCooldownTime = 0;
        for (int i = 0; i < 15; i++) boss.tick();
        near(h, player.getHealth(), afterBeam - 2 * bolt, "Third bolt strikes once");
        player.damageCooldownTime = 0;
        for (int i = 0; i < enragedRecovery + 35; i++) boss.tick();
        near(h, player.getHealth(), afterBeam - 2 * bolt, "Shorter recovery preserves the fracture warning");
        player.setPos(player.position().add(3.5, 0, 0));
        boss.tick();
        near(h, player.getHealth(), afterBeam - 2 * bolt - 2 * damage * multiplier, "Enraged follow-up fracture");
        boss.discard();
        h.succeed();
    }

    private static void ascent(GameTestHelper h) {
        var owner = player(h);
        var other = player(h);
        var data = Pantheon.of(owner);
        try {
            check(h, data.claim(God.ZEUS, owner.getUUID(), "First"), "First claim");
            check(h, !data.claim(God.ZEUS, other.getUUID(), "Second"), "Seat claimed twice");
            check(h, !data.claim(God.ARES, owner.getUUID(), "First"), "Two gods for one player");
            for (God god : God.values()) check(h, god.trials.size() == 15, "Incomplete path");
            Trials.count(owner, "craft", "minecraft:shield");
            check(h, Pantheon.step(data.seat(God.ZEUS)) == 0, "Wrong craft credited");
            Trials.count(owner, "craft", "minecraft:bow");
            check(h, Pantheon.step(data.seat(God.ZEUS)) == 1, "Bow craft missing");
            for (int i = 1; i < 6; i++) Trials.advance(owner, true);
            var stack = owner.getInventory().getNonEquipmentItems().stream()
                    .filter(s -> s.is(OlympusItems.BRACERS_OF_ZEUS.get())).findFirst().orElseThrow();
            check(h, Relics.allowed(owner, stack), "Bracers not bound");
            check(h, data.claim(God.HADES, other.getUUID(), "Second"), "Second claim");
            check(h, !Relics.allowed(other, stack), "Transferred relic usable");
            check(h, !Relics.allowed(owner, new ItemStack(OlympusItems.THUNDERBOLT.get())), "Locked relic usable");
            check(h, Relics.allowed(owner, new ItemStack(OlympusItems.ICARUS_WINGS.get())), "Wings restricted");
            var lost = stack.split(1);
            Relics.issue(owner, God.ZEUS, 0);
            check(h, !Relics.allowed(owner, lost), "Recalled seal still usable");
            var replacement = owner.getInventory().getNonEquipmentItems().stream()
                    .filter(s -> s.is(OlympusItems.BRACERS_OF_ZEUS.get())).findFirst().orElseThrow();
            check(h, Relics.allowed(owner, replacement), "Replacement missing");
            for (int i = 6; i < 9; i++) Trials.advance(owner, true);
            var eye = owner.getInventory().getNonEquipmentItems().stream()
                    .filter(s -> s.is(OlympusItems.EAGLE_EYE_OF_ZEUS.get())).findFirst().orElseThrow();
            check(h, Relics.allowed(owner, eye) && !Relics.allowed(other, eye), "Eagle Eye must be bound to Zeus");
            owner.setItemInHand(InteractionHand.OFF_HAND, eye.copy());
            var target = h.spawn(EntityTypes.HUSK, new BlockPos(8, 3, 8));
            var outside = h.spawn(EntityTypes.HUSK, new BlockPos(8, 4, 8));
            target.setPos(owner.position().add(0, 100, 0));
            outside.setPos(owner.position().add(0, 101, 0));
            var ceiling = owner.blockPosition().above(3);
            var original = h.getLevel().getBlockState(ceiling);
            try {
                h.getLevel().setBlockAndUpdate(ceiling, Blocks.STONE.defaultBlockState());
                check(h, !owner.hasLineOfSight(target), "Eagle Eye target must be hidden");
                dev.xylonity.olympus.common.ascent.Powers.relic(
                        new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickItem(owner, InteractionHand.OFF_HAND));
                check(h, target.hasEffect(MobEffects.GLOWING), "Eagle Eye reveals hidden enemies at 100 blocks");
                check(h, !outside.hasEffect(MobEffects.GLOWING), "Eagle Eye stops at 100 blocks");
            } finally {
                h.getLevel().setBlockAndUpdate(ceiling, original);
                target.discard();
                outside.discard();
                owner.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            }
            data.reset(God.ZEUS);
            check(h, !Relics.allowed(owner, replacement), "Reset left old seal active");
            for (int i = 0; i < 15; i++) Trials.advance(other, true);
            long castTime = h.getLevel().getGameTime();
            near(h, dev.xylonity.olympus.common.ascent.Powers.cast(other, God.HADES, true), 1, "Hades ultimate cast");
            var army = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.zombie.Zombie.class,
                    other.getBoundingBox().inflate(5), z -> z.isBaby() && BidentMinionAbility.isMinion(z));
            near(h, army.size(), OlympusConfig.INSTANCE.hadesArmyCount.get(), "Hades ultimate spawns 20 baby zombies");
            long expectedExpiry = castTime + OlympusConfig.INSTANCE.hadesArmySeconds.get() * 20L;
            check(h, army.stream().allMatch(z -> z.getPersistentData().getLongOr("olympus:expires", 0L) == expectedExpiry),
                    "Hades baby zombies expire after 20 seconds");
            for (var z : army) {
                z.getPersistentData().putLong("olympus:expires", castTime);
                BidentMinionAbility.tickMinion(z);
            }
            check(h, army.stream().allMatch(net.minecraft.world.entity.Entity::isRemoved),
                    "Hades baby zombies despawn on expiry");
        } finally {
            data.release(God.ZEUS);
            data.release(God.HADES);
        }
        h.succeed();
    }

    private static void networkCodecs(GameTestHelper h) {
        var state = new net.minecraft.nbt.CompoundTag();
        state.putString("god", "ARES");
        roundTrip(h, AscentView.CODEC, new AscentView(state));
        roundTrip(h, dev.xylonity.olympus.network.payload.TsunamiPayload.CODEC,
                new dev.xylonity.olympus.network.payload.TsunamiPayload(Vec3.ZERO, Vec3.Z_AXIS, 14));
        roundTrip(h, dev.xylonity.olympus.network.payload.CameraShakePayload.STREAM_CODEC, new dev.xylonity.olympus.network.payload.CameraShakePayload(new Vec3(1.5, -2, 3.25), 36, 1.5F, 35));
        roundTrip(h, dev.xylonity.olympus.network.payload.LightningBoltPayload.STREAM_CODEC, new dev.xylonity.olympus.network.payload.LightningBoltPayload(Vec3.ZERO, new Vec3(2, 10, -3), true));
        roundTrip(h, dev.xylonity.olympus.network.payload.SoulSalvationPayload.STREAM_CODEC, new dev.xylonity.olympus.network.payload.SoulSalvationPayload(17, 16, true));
        roundTrip(h, dev.xylonity.olympus.network.payload.LyreMusicPayload.STREAM_CODEC, new dev.xylonity.olympus.network.payload.LyreMusicPayload(17, true));
        roundTrip(h, dev.xylonity.olympus.network.payload.HermesJumpPayload.STREAM_CODEC, dev.xylonity.olympus.network.payload.HermesJumpPayload.INSTANCE);
        h.succeed();
    }

    private static void structureContents(GameTestHelper h) {
        var template = h.getLevel().getStructureTemplateManager().get(Olympus.of("celestial_parthenon")).orElseThrow();
        var settings = new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings();
        check(h, !template.filterBlocks(BlockPos.ZERO, settings, OlympusBlocks.PARTHENON_SPAWNER.get()).isEmpty(), "Parthenon template lost its spawner during data fixing");
        check(h, !template.filterBlocks(BlockPos.ZERO, settings, OlympusBlocks.LOCKED_CHEST.get()).isEmpty(), "Parthenon template lost locked chests during data fixing");
        h.succeed();
    }

    private static void structureSpacing(GameTestHelper h) {
        var registry = h.getLevel().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE_SET);
        int olympusSets = 0;
        for (var entry : registry.listElements().toList()) {
            if (!entry.key().identifier().getNamespace().equals(Olympus.MOD_ID)) {
                continue;
            }
            olympusSets++;
            var placement = entry.value().placement();
            check(h, placement instanceof dev.xylonity.olympus.common.worldgen.placement.OlympusSpacedPlacement,
                    "Expected OlympusSpacedPlacement on " + entry.key().identifier());
            var spaced = (dev.xylonity.olympus.common.worldgen.placement.OlympusSpacedPlacement) placement;
            check(h, spaced.minDistanceBlocks() == 300, "Expected 300-block minimum distance on " + entry.key().identifier());
            check(h, spaced.separation() >= 19, "Expected separation >= 19 chunks on " + entry.key().identifier());
            if (entry.key().identifier().getPath().equals("celestial_parthenon")) {
                check(h, spaced.spacing() == 24, "Expected celestial_parthenon spacing to stay 24");
            }
        }
        check(h, olympusSets == 9, "Expected 9 Olympus structure sets, found " + olympusSets);

        var state = h.getLevel().getChunkSource().getGeneratorState();
        var active = new java.util.ArrayList<net.minecraft.world.level.ChunkPos>();
        var activeNames = new java.util.ArrayList<String>();
        long seed = state.getLevelSeed();
        for (var holder : state.possibleStructureSets()) {
            if (!(holder.value().placement() instanceof dev.xylonity.olympus.common.worldgen.placement.OlympusSpacedPlacement spaced)) {
                continue;
            }
            String name = holder.unwrapKey().map(k -> k.identifier().toString()).orElse("unknown");
            int s = spaced.spacing();
            int cells = Math.floorDiv(160, s) + 1;
            for (int gx = -cells; gx <= cells; gx++) {
                for (int gz = -cells; gz <= cells; gz++) {
                    var pos = spaced.getPotentialStructureChunk(seed, gx * s, gz * s);
                    if (spaced.isStructureChunk(state, pos.x(), pos.z())) {
                        active.add(pos);
                        activeNames.add(name);
                    }
                }
            }
        }
        check(h, active.size() >= 10, "Expected multiple active Olympus structure placements in test scan, found " + active.size());
        for (int i = 0; i < active.size(); i++) {
            for (int j = i + 1; j < active.size(); j++) {
                long dx = (long) (active.get(i).x() - active.get(j).x()) * 16L;
                long dz = (long) (active.get(i).z() - active.get(j).z()) * 16L;
                long distSq = dx * dx + dz * dz;
                check(h, distSq >= 300L * 300L,
                        "Olympus structures too close (" + Math.sqrt(distSq) + " blocks): "
                                + activeNames.get(i) + " at " + active.get(i) + " vs " + activeNames.get(j) + " at " + active.get(j));
            }
        }
        h.succeed();
    }
}
