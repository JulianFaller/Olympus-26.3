package dev.xylonity.olympus.test;

import com.mojang.authlib.GameProfile;
import dev.xylonity.olympus.Olympus;
import dev.xylonity.olympus.common.ascent.AscentView;
import dev.xylonity.olympus.common.event.BossReturns;
import dev.xylonity.olympus.common.event.DungeonLoot;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import dev.xylonity.olympus.common.event.OlympusServerEvents;
import dev.xylonity.olympus.common.event.AbilityTargets;
import dev.xylonity.olympus.network.payload.DamageNumberPayload;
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
import dev.xylonity.olympus.common.ascent.ZeusTrial;
import dev.xylonity.olympus.common.ascent.RegionTrials;
import dev.xylonity.olympus.common.ascent.ChapterRewards;
import dev.xylonity.olympus.common.tartaros.TartarosCycle;
import dev.xylonity.olympus.common.tartaros.TrialGate;
import dev.xylonity.olympus.common.block.TimeBridgeBlock;
import dev.xylonity.olympus.common.tartaros.PortalTravel;
import dev.xylonity.olympus.common.tartaros.TartarosWorld;
import dev.xylonity.olympus.common.tartaros.SoulRoad;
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
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import dev.xylonity.olympus.common.event.PersonalChest;
import dev.xylonity.olympus.common.event.StructureDiscoveries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.structures.DesertPyramidPiece;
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
        add("divine_armor", OlympusGameTests::divineArmor);
        add("armor_respawn", OlympusGameTests::armorRespawn);
        add("registered_content", OlympusGameTests::registeredContent);
        add("labyrinth", OlympusGameTests::labyrinth);
        add("gorgon_temple", OlympusGameTests::temple);
        add("hermes_waystation", h -> landmark(h, "hermes_waystation", 15, 14, 19));
        add("artemis_spring", h -> landmark(h, "artemis_spring", 19, 15, 21));
        add("hephaestus_forge", h -> landmark(h, "hephaestus_forge", 17, 18, 19));
        add("divine_excavation", OlympusGameTests::excavation);
        add("landmark_rewards", OlympusGameTests::landmarkRewards);
        add("four_thrones", OlympusGameTests::fourThrones);
        add("kronos_combat", OlympusGameTests::kronosCombat);
        add("kronos_prison", OlympusGameTests::kronosPrison);
        add("kronos_divine", OlympusGameTests::kronosDivine);
        add("thirteenth_hour", OlympusGameTests::thirteenthHour);
        add("tartaros_gate", OlympusGameTests::tartarosGate);
        add("after_hours_boss", BossTests::run);
        add("zeus_chains", OlympusGameTests::zeusChains);
        add("regional_trials", OlympusGameTests::regionalTrials);
        add("after_hours_rewards", OlympusGameTests::afterHoursRewards);
        add("after_hours_progress", OlympusGameTests::afterHoursProgress);
        add("ascent", OlympusGameTests::ascent);
        add("aegis", OlympusGameTests::aegis);
        add("phalanx", OlympusGameTests::phalanx);
        add("siren_song", OlympusGameTests::sirenSong);
        add("hydra_heads", OlympusGameTests::hydraHeads);
        add("hydra_lair", h -> guardedStructure(h, "hydra_lair", 41, 21, 41, new BlockPos(20, 4, 23), OlympusEntities.HYDRA.get()));
        add("sunken_temple", h -> guardedStructure(h, "sunken_temple", 23, 14, 27, new BlockPos(11, 3, 13), OlympusEntities.SIREN.get()));
        add("barracks_columns", OlympusGameTests::barracksColumns);
        add("spartan_barracks", h -> guardedStructure(h, "spartan_barracks", 27, 15, 29, new BlockPos(13, 3, 14), OlympusEntities.HOPLITE_CAPTAIN.get()));
        add("medusa_gaze", OlympusGameTests::gaze);
        add("gorgon_relics", OlympusGameTests::gorgonRelics);
        add("thunderbolt_pvp", OlympusGameTests::thunderboltPvp);
        add("eagle_eye_pvp", OlympusGameTests::eagleEyePvp);
        add("zeus_pvp_lightning", OlympusGameTests::zeusPvpLightning);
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
        add("structure_discoveries", OlympusGameTests::discoveries);
        add("siren_pair_keys", OlympusGameTests::sirenPairKeys);
        add("admin_dungeon_reset", OlympusGameTests::dungeonReset);
        add("boss_returns", OlympusGameTests::bossReturns);
        add("combat_options", OlympusGameTests::combatOptions);
        add("dungeon_artifacts", OlympusGameTests::dungeonArtifacts);
        add("personal_structure_loot", OlympusGameTests::personalStructureLoot);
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
                ResourceKey.create(Registries.TEST_FUNCTION, id(name)), new TestData<>(environment, id("platform"), name.equals("admin_dungeon_reset") ? 4000 : 400, 0, true))));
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
        var viewer = player(h);
        var menu = level.getBlockState(target).getMenuProvider(level, target).createMenu(1, viewer.getInventory(), viewer);
        check(h, menu instanceof PersonalChest && !menu.getSlot(0).container.isEmpty(), name + " personal chest loot");
        menu.removed(viewer);
        h.succeed();
    }

    private static void landmarkRewards(GameTestHelper h) {
        var level = h.getLevel();
        var visitor = player(h);
        var other = player(h);
        var rotation = net.minecraft.world.level.block.Rotation.CLOCKWISE_90;
        for (String name : List.of("hephaestus_forge", "artemis_spring")) {
            boolean forge = name.equals("hephaestus_forge");
            var target = h.absolutePos(new BlockPos(8, 3, 8));
            var base = target.subtract((forge ? new BlockPos(5, 3, 8) : new BlockPos(9, 1, 10)).rotate(rotation));
            var element = net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement.single("olympus:" + name)
                    .apply(net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool.Projection.RIGID);
            var box = element.getBoundingBox(level.getStructureTemplateManager(), base, rotation);
            var part = new net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece(level.getStructureTemplateManager(),
                    element, base, 0, rotation, box, net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings.APPLY_WATERLOGGING);
            var type = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getValue(Olympus.of(name));
            var origin = ChunkPos.containing(base);
            level.getChunkAt(base).setStartForStructure(type, new StructureStart(type, origin, 0, new PiecesContainer(List.of(part))));
            box.intersectingChunks().forEach(chunk -> level.getChunk(chunk.x(), chunk.z()).addReferenceForStructure(type, origin.pack()));
            String id = level.dimension().identifier() + "/" + Olympus.of(name) + "/" + origin.pack();
            visitor.setPos(Vec3.atCenterOf(target));
            if (forge) {
                var settings = new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings().setRotation(rotation);
                var markers = level.getStructureTemplateManager().get(Olympus.of(name)).orElseThrow()
                        .filterBlocks(base, settings, OlympusBlocks.DIVINE_ANVIL.get());
                check(h, markers.size() == 1 && markers.getFirst().pos().equals(target), "Forge template has one divine anvil");
                level.setBlockAndUpdate(target.below(), Blocks.STONE.defaultBlockState());
                level.setBlockAndUpdate(target, Blocks.DAMAGED_ANVIL.defaultBlockState());
                StructureDiscoveries.discover(visitor);
                check(h, level.getBlockState(target).is(OlympusBlocks.DIVINE_ANVIL), "Upgrade original anvil in rotated old forge");
                for (var user : List.of(visitor, other)) {
                    var pick = new ItemStack(Items.DIAMOND_PICKAXE);
                    pick.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.MENDING), 1);
                    user.setItemInHand(InteractionHand.MAIN_HAND, pick);
                    h.useBlock(new BlockPos(8, 3, 8), user);
                    check(h, dev.xylonity.olympus.common.event.DivineExcavation.enchanted(pick)
                            && pick.getEnchantments().size() == 2, "Personal forge preserves existing enchantments");
                }
                var next = new ItemStack(Items.IRON_PICKAXE);
                visitor.setItemInHand(InteractionHand.MAIN_HAND, next);
                h.useBlock(new BlockPos(8, 3, 8), visitor);
                check(h, !next.isEnchanted() && BossReturns.journal(visitor).getCompoundOrEmpty(id).getLongOr("ready", 0)
                        == level.getOverworldClockTime() + 120000, "Five-day cooldown belongs to this player and forge");
                visitor.getData(OlympusAttachments.LANDMARK_REWARDS).putLong(id, level.getOverworldClockTime());
                h.useBlock(new BlockPos(8, 3, 8), visitor);
                check(h, next.isEnchanted(), "Forge recharges");
            } else {
                level.setBlockAndUpdate(target, Blocks.WATER.defaultBlockState());
                StructureDiscoveries.discover(visitor);
                near(h, visitor.getMaxHealth(), 20, "Spring waits for sneaking");
                visitor.setShiftKeyDown(true);
                StructureDiscoveries.discover(visitor);
                StructureDiscoveries.discover(visitor);
                near(h, visitor.getMaxHealth(), 24, "Artemis grants two hearts only once");
                near(h, visitor.getAttributeValue(Attributes.MOVEMENT_SPEED), 0.105, "Artemis speed bonus");
                near(h, other.getMaxHealth(), 20, "Spring blessing is personal");
                check(h, BossReturns.journal(visitor).getCompoundOrEmpty(id).getBooleanOr("blessed", false), "Journal records blessing");
            }
        }
        h.succeed();
    }

    private static void excavation(GameTestHelper h) {
        var level = h.getLevel();
        var miner = player(h);
        var pick = new ItemStack(Items.DIAMOND_PICKAXE);
        pick.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(dev.xylonity.olympus.common.event.DivineExcavation.KEY), 1);
        miner.setItemInHand(InteractionHand.MAIN_HAND, pick);
        var center = h.absolutePos(new BlockPos(8, 4, 8));
        miner.setPos(Vec3.atCenterOf(center.north(3).below()));
        for (var face : List.of(Direction.NORTH, Direction.UP, Direction.WEST)) {
            for (var p : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(1, 1, 1))) {
                level.setBlockAndUpdate(p, Blocks.STONE.defaultBlockState());
            }
            var preview = dev.xylonity.olympus.common.event.DivineExcavation.previewTargets(level, miner, center, face);
            check(h, preview.size() == 8 && preview.stream().allMatch(p -> !p.equals(center) && p.get(face.getAxis()) == center.get(face.getAxis())),
                    "Preview highlights the eight surrounding blocks on " + face);
            int damage = pick.getDamageValue();
            miner.gameMode.handleBlockBreakAction(center, net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK,
                    face, level.getMaxY(), 0);
            miner.gameMode.destroyBlock(center);
            near(h, pick.getDamageValue() - damage, 9, "Nine blocks cost nine durability " + face);
            for (var p : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(1, 1, 1))) {
                check(h, level.isEmptyBlock(p) == (p.get(face.getAxis()) == center.get(face.getAxis())), "Only clicked plane is mined " + face);
            }
        }
        level.setBlockAndUpdate(center, Blocks.STONE.defaultBlockState());
        miner.setShiftKeyDown(true);
        check(h, dev.xylonity.olympus.common.event.DivineExcavation.previewTargets(level, miner, center, Direction.UP).isEmpty(),
                "Sneaking hides area mining preview");
        miner.gameMode.handleBlockBreakAction(center, net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK,
                Direction.UP, level.getMaxY(), 0);
        miner.gameMode.destroyBlock(center);
        check(h, level.isEmptyBlock(center) && level.getBlockState(center.east()).is(Blocks.STONE), "Sneaking mines only one block");
        miner.setShiftKeyDown(false);
        level.setBlockAndUpdate(center, Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(center.north(), Blocks.CHEST.defaultBlockState());
        level.setBlockAndUpdate(center.west(), Blocks.BEDROCK.defaultBlockState());
        level.setBlockAndUpdate(center.south(), Blocks.DIRT.defaultBlockState());
        var filtered = dev.xylonity.olympus.common.event.DivineExcavation.previewTargets(level, miner, center, Direction.UP);
        check(h, !filtered.contains(center.north()) && !filtered.contains(center.west())
                && !filtered.contains(center.south()) && filtered.contains(center.east()),
                "Preview excludes containers, unbreakable blocks and non-pickaxe blocks");
        miner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
        check(h, dev.xylonity.olympus.common.event.DivineExcavation.previewTargets(level, miner, center, Direction.UP).isEmpty(),
                "Unenchanted pickaxe shows no area mining preview");
        miner.setItemInHand(InteractionHand.MAIN_HAND, pick);
        miner.gameMode.handleBlockBreakAction(center, net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK,
                Direction.UP, level.getMaxY(), 0);
        miner.gameMode.destroyBlock(center);
        check(h, level.getBlockState(center.north()).is(Blocks.CHEST) && level.getBlockState(center.west()).is(Blocks.BEDROCK)
                && level.getBlockState(center.south()).is(Blocks.DIRT) && level.isEmptyBlock(center.east()),
                "Area mining leaves containers, unbreakable blocks and non-pickaxe blocks intact");
        h.succeed();
    }

    private static void temple(GameTestHelper h) {
        checkGeneration(h, "gorgon_temple", 41, 23, 45);
        var level = h.getLevel();
        var template = level.getStructureTemplateManager().get(Olympus.of("gorgon_temple")).orElseThrow();
        var settings = new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings();
        near(h, template.filterBlocks(BlockPos.ZERO, settings, OlympusBlocks.LOCKED_CHEST.get()).size(), 2, "Locked side chamber chests");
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
        var arenaTick = new net.neoforged.neoforge.event.tick.EntityTickEvent.Post(boss);
        dev.xylonity.olympus.common.event.BossArenas.tick(arenaTick);
        check(h, boss.hasHome(), "Template boss must have a home");
        var home = boss.position();
        boss.setPos(home.add(0, 15, 0));
        dev.xylonity.olympus.common.event.BossArenas.tick(arenaTick);
        check(h, boss.distanceToSqr(home) < 9 && level.noCollision(boss), "Medusa returns to clear ground");
        var obstruction = boss.blockPosition().above(3);
        var old = level.getBlockState(obstruction);
        level.setBlockAndUpdate(obstruction, Blocks.STONE.defaultBlockState());
        dev.xylonity.olympus.common.event.BossArenas.tick(arenaTick);
        check(h, level.noCollision(boss), "A blocked spawn must not trap Medusa");
        level.setBlockAndUpdate(obstruction, old);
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
        check(h, player.getData(OlympusAttachments.HUD_COMBAT_UNTIL) == level.getGameTime() + 100,
                "Incoming hit starts five seconds of HUD combat");
        player.removeData(OlympusAttachments.HUD_COMBAT_UNTIL);
        first.hurtServer(level, player.damageSources().playerAttack(player), 2);
        check(h, player.getData(OlympusAttachments.HUD_COMBAT_UNTIL) == level.getGameTime() + 100,
                "Outgoing hit starts five seconds of HUD combat");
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
                && override.spawns().unwrap().isEmpty(),
                "No ambient monsters compete with the siren waves");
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
        near(h, template.filterBlocks(BlockPos.ZERO, settings, OlympusBlocks.LOCKED_CHEST.get()).size(), 2, name + " locked treasure");
        var lootId = Olympus.of("chests/" + name);
        check(h, level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, lootId))
                != net.minecraft.world.level.storage.loot.LootTable.EMPTY, name + " loot table missing");
        var spawn = h.absolutePos(new BlockPos(8, 2, 8));
        settings.setBoundingBox(net.minecraft.world.level.levelgen.structure.BoundingBox.fromCorners(
                spawn.offset(-3, -1, -3), spawn.offset(3, 5, 3))).setFinalizeEntities(true);
        template.placeInWorld(level, spawn.subtract(localSpawn), spawn, settings, level.getRandom(), 2);
        if (name.equals("sunken_temple") || name.equals("spartan_barracks")) {
            near(h, template.filterBlocks(BlockPos.ZERO, new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings(),
                    OlympusBlocks.PARTHENON_SPAWNER.get()).size(), 1, "One wave spawner per dungeon");
            dungeonWaves(h, name, spawn);
            return;
        }
        var guardians = level.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(spawn).inflate(2), mob -> mob.getType() == type);
        near(h, guardians.size(), 1, name + " guardian");
        var guard = guardians.getFirst();
        check(h, (guard.isPersistenceRequired() || guard.requiresCustomPersistence()) && level.noCollision(guard), name + " guardian spawn");
        h.succeed();
    }

    private static void dungeonWaves(GameTestHelper h, String name, BlockPos home) {
        var level = h.getLevel();
        var area = new net.minecraft.world.phys.AABB(home).inflate(5);
        check(h, level.getBlockEntity(home) instanceof ParthenonSpawnerBlockEntity, "Missing " + name + " spawner");
        var spawner = (ParthenonSpawnerBlockEntity) level.getBlockEntity(home);
        check(h, level.getEntitiesOfClass(Mob.class, area).isEmpty(), "No static guards");
        discoveryFixture(level, home, name);
        var first = player(h);
        var second = player(h);
        first.setPos(Vec3.atCenterOf(home.above()));
        second.setPos(Vec3.atCenterOf(home.above(2)));
        check(h, StructureDiscoveries.discover(first), "Discover " + name);
        boolean water = name.equals("sunken_temple");
        var regular = water ? OlympusEntities.SIREN.get() : OlympusEntities.CURSED_HOPLITE.get();
        ParthenonSpawnerBlockEntity.serverTick(level, home, level.getBlockState(home), spawner);
        var guards = level.getEntitiesOfClass(Mob.class, area);
        check(h, guards.size() == 2 && guards.stream().allMatch(m -> m.getType() == regular
                && level.isWaterAt(m.blockPosition()) == water && m.isPersistenceRequired()), name + " first wave");
        for (var guard : guards) {
            guard.hurtServer(level, first.damageSources().playerAttack(first), 10000);
            guard.discard();
        }
        check(h, first.getInventory().countItem(OlympusItems.DUNGEON_KEY.get()) == 0, "No key between waves");
        ParthenonSpawnerBlockEntity.serverTick(level, home, level.getBlockState(home), spawner);
        // Reload the actual spawner NBT between waves, including its type and next action.
        var saved = spawner.saveWithFullMetadata(level.registryAccess());
        var restored = net.minecraft.world.level.block.entity.BlockEntity.loadStatic(home, level.getBlockState(home),
                saved, level.registryAccess());
        check(h, restored instanceof ParthenonSpawnerBlockEntity, "Restore wave spawner from save");
        level.removeBlockEntity(home);
        level.setBlockEntity(restored);
        h.runAfterDelay(42, () -> {
            var wave = level.getEntitiesOfClass(Mob.class, area);
            near(h, wave.size(), 3, name + " second wave");
            near(h, wave.stream().filter(m -> m.getType() == regular).count(), water ? 3 : 2, "Regular guards");
            near(h, wave.stream().filter(m -> m.getType() == OlympusEntities.HOPLITE_CAPTAIN.get()).count(),
                    water ? 0 : 1, "Captain only in final barracks wave");
            var beforeKills = BossReturns.journal(first);
            for (var guard : wave) {
                guard.hurtServer(level, second.damageSources().playerAttack(second), 10000);
                guard.discard();
            }
            check(h, BossReturns.journal(first).equals(beforeKills), "No separate cooldown for a wave mob");
            h.runAfterDelay(110, () -> {
                for (var fighter : List.of(first, second)) {
                    near(h, fighter.getInventory().countItem(OlympusItems.DUNGEON_KEY.get()), 1, "One key across both waves");
                    check(h, fighter.getInventory().countItem(water ? Items.PRISMARINE_CRYSTALS : Items.GOLD_INGOT) > 0,
                            "Personal wave loot for both participants");
                }
                var entry = BossReturns.journal(first).getCompoundOrEmpty(DungeonLoot.at(level, home).id());
                check(h, name.equals(entry.getStringOr("dungeon", "")), "Correct dungeon name in journal");
                long ready = entry.getLongOr("ready", 0);
                check(h, Math.abs(ready - level.getOverworldClockTime() - BossReturns.DELAY) < 20,
                        "Ten days until next wave challenge");
                var late = BossReturns.journal(player(h));
                check(h, late.keySet().stream().anyMatch(id -> {
                    var summary = late.getCompoundOrEmpty(id);
                    return name.equals(summary.getStringOr("dungeon", "")) && summary.getLongOr("ready", -1) == ready
                            && summary.size() == 2 && !summary.contains("home");
                }), "Late joiner sees the wave cooldown without coordinates");
                check(h, !BossReturns.wavesReady(level, home, name), "Cooldown prevents immediate replay");
                h.succeed();
            });
        });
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
            near(h, template.filterBlocks(BlockPos.ZERO, settings, OlympusBlocks.LOCKED_CHEST.get()).size(), 2, "Locked labyrinth chests");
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
        var enchantments = h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        var anvil = new net.minecraft.world.inventory.AnvilMenu(1, player.getInventory());
        for (var key : java.util.List.of(Enchantments.UNBREAKING, Enchantments.MENDING)) {
            var enchantment = enchantments.getOrThrow(key);
            var book = EnchantmentHelper.createBook(new EnchantmentInstance(enchantment, enchantment.value().getMaxLevel()));
            anvil.getSlot(0).set(wings);
            anvil.getSlot(1).set(book);
            anvil.createResult();
            wings = anvil.getSlot(2).getItem().copy();
            check(h, wings.is(OlympusItems.ICARUS_WINGS.get()), "Wings must accept " + key);
        }
        near(h, EnchantmentHelper.getItemEnchantmentLevel(enchantments.getOrThrow(Enchantments.UNBREAKING), wings), 3, "Unbreaking III");
        near(h, EnchantmentHelper.getItemEnchantmentLevel(enchantments.getOrThrow(Enchantments.MENDING), wings), 1, "Mending");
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
        int critical = OlympusConfig.INSTANCE.icarusHeatHeight.get();
        near(h, ArtifactSets.meltingSeconds(limit - 1, true, critical), 1, "Round final tick up");
        near(h, ArtifactSets.meltingSeconds(0, true, critical), limit / 20, "Full flight time at threshold");
        near(h, ArtifactSets.meltingSeconds(limit - 1, true, critical - 0.1), 0, "Hide warning below threshold");
        near(h, ArtifactSets.meltingSeconds(limit - 1, false, critical), 0, "Hide warning after landing");
        player.getPersistentData().putInt("olympus:icarus_heat", limit - 2);
        ArtifactSets.tick(tick);
        check(h, player.isFallFlying() && !wings.isEmpty(), "Wings must survive below 100%");
        near(h, ArtifactSets.heat(wings), limit - 1, "Heat migrates to the wings");
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(OlympusItems.ICARUS_WINGS.get()));
        ArtifactSets.tick(tick);
        near(h, ArtifactSets.heat(wings), limit - 1, "Unequipping cannot clear heat");
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, wings);
        player.startFallFlying();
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
        near(h, BidentMinionAbility.activeCount(player), 3, "Bident HUD count");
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
        near(h, OlympusItems.ITEMS.getEntries().size(), 75, "Item count");
        near(h, OlympusEntities.ENTITIES.getEntries().size(), 23, "Entity count");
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

    private static FakePlayer pvpPlayer(GameTestHelper h, String name) {
        // NeoForge's default FakePlayer refuses all PvP.
        return preparePlayer(h, new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), name)) {
            @Override
            public boolean canHarmPlayer(net.minecraft.world.entity.player.Player other) {
                return other != this;
            }
        });
    }

    private static void thunderboltPvp(GameTestHelper h) {
        var thrower = pvpPlayer(h, "Thrower");
        var protectedPlayer = player(h);
        var opponent = pvpPlayer(h, "Opponent");
        protectedPlayer.setPos(thrower.position().add(0, 0, 2));
        opponent.setPos(thrower.position().add(0, 0, 5));
        thrower.setYRot(0);
        thrower.setXRot(0);
        var stack = new ItemStack(OlympusItems.THUNDERBOLT.get());
        thrower.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var weapon = stack.getItem();
        check(h, weapon.releaseUsing(stack, h.getLevel(), thrower, weapon.getUseDuration(stack, thrower) - 10), "PvP throw");
        var bolt = h.getLevel().getEntitiesOfClass(dev.xylonity.olympus.common.entity.projectile.ThunderboltEntity.class,
                thrower.getBoundingBox().inflate(2)).getFirst();
        for (int i = 0; i < 5 && bolt.isAlive(); i++) bolt.tick();
        near(h, protectedPlayer.getHealth(), 20, "Thunderbolt skips PvP protection");
        near(h, opponent.getHealth(), 20 - OlympusConfig.INSTANCE.thunderboltPlayerDamage.get(), "Thunderbolt PvP damage");
        h.succeed();
    }

    private static void eagleEyePvp(GameTestHelper h) {
        var wearer = pvpPlayer(h, "Zeus");
        var opponent = pvpPlayer(h, "Opponent");
        var protectedPlayer = player(h);
        opponent.setPos(wearer.position().add(2, 0, 0));
        protectedPlayer.setPos(wearer.position().add(1, 0, 0));
        wearer.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OlympusItems.EAGLE_EYE_OF_ZEUS.get()));
        dev.xylonity.olympus.common.ascent.Powers.relic(
                new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickItem(wearer, InteractionHand.MAIN_HAND));
        check(h, opponent.hasEffect(MobEffects.GLOWING) && opponent.getEffect(MobEffects.GLOWING).getDuration() == 200,
                "Eagle Eye reveals PvP opponents for ten seconds");
        check(h, !wearer.hasEffect(MobEffects.GLOWING) && !protectedPlayer.hasEffect(MobEffects.GLOWING),
                "Eagle Eye skips wearer and protected players");
        h.succeed();
    }

    private static void zeusPvpLightning(GameTestHelper h) {
        var attacker = pvpPlayer(h, "Zeus");
        equip(h, attacker, "bracelet", OlympusItems.BRACERS_OF_ZEUS.get());
        var first = pvpPlayer(h, "First");
        first.setPos(attacker.position().add(1, 0, 0));
        var second = pvpPlayer(h, "Second");
        second.setPos(attacker.position().add(3, 0, 0));
        var protectedPlayer = player(h);
        protectedPlayer.setPos(attacker.position().add(2, 0, 0));
        first.hurtServer(h.getLevel(), h.getLevel().damageSources().playerAttack(attacker), 1);
        near(h, first.getHealth(), 15, "Player takes hit and lightning damage");
        near(h, second.getHealth(), 18, "Player takes chain damage");
        check(h, first.hasEffect(OlympusMobEffects.LIGHTNING_STUN) && second.hasEffect(OlympusMobEffects.LIGHTNING_STUN),
                "Lightning stuns both PvP targets");
        int stun = first.getEffect(OlympusMobEffects.LIGHTNING_STUN).getDuration();
        check(h, stun >= 10 && stun <= 20, "PvP stun duration");
        for (var safe : java.util.List.of(attacker, protectedPlayer)) {
            near(h, safe.getHealth(), 20, "Lightning skips wearer and protected players");
            check(h, !safe.hasEffect(OlympusMobEffects.LIGHTNING_STUN), "Protected players must not be stunned");
        }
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

    // A real structure reference with a movable test piece, without placing blocks in the flat world.
    static void discoveryFixture(ServerLevel level, BlockPos pos) {
        discoveryFixture(level, pos, "gorgon_temple");
    }

    static void discoveryFixture(ServerLevel level, BlockPos pos, String structure) {
        var type = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getValue(Olympus.of(structure));
        var piece = new DesertPyramidPiece(level.getRandom(), pos.getX(), pos.getZ());
        var center = piece.getBoundingBox().getCenter();
        piece.move(pos.getX() - center.getX(), pos.getY() - center.getY(), pos.getZ() - center.getZ());
        var origin = ChunkPos.containing(pos);
        var start = new StructureStart(type, origin, 0, new PiecesContainer(List.of(piece)));
        level.getChunkAt(pos).setStartForStructure(type, start);
        piece.getBoundingBox().intersectingChunks().forEach(chunk ->
                level.getChunk(chunk.x(), chunk.z()).addReferenceForStructure(type, origin.pack()));
    }

    private static void combatOptions(GameTestHelper h) {
        check(h, !OlympusServerEvents.crossesWarningThreshold(2000, 1799, 1800)
                && OlympusServerEvents.crossesWarningThreshold(2000, 1800, 1801)
                && !OlympusServerEvents.crossesWarningThreshold(2000, 1801, 1802)
                && !OlympusServerEvents.crossesWarningThreshold(2000, 0, 2000), "Warn once below ten percent");
        var first = pvpPlayer(h, "AllyOne");
        var second = pvpPlayer(h, "AllyTwo");
        var board = h.getLevel().getScoreboard();
        var team = board.addPlayerTeam("OlympusAllies");
        var config = OlympusConfig.INSTANCE;
        boolean original = config.bracersFriendlyFire.get();
        try {
            board.addPlayerToTeam(first.getScoreboardName(), team);
            board.addPlayerToTeam(second.getScoreboardName(), team);
            team.setAllowFriendlyFire(true);
            config.bracersFriendlyFire.set(true);
            check(h, AbilityTargets.allowed(first, second, config.bracersFriendlyFire), "Enabled allied lightning");
            check(h, !AbilityTargets.allowed(first, second, config.thunderboltFriendlyFire), "Independent ability rules");
            team.setAllowFriendlyFire(false);
            check(h, !AbilityTargets.allowed(first, second, config.bracersFriendlyFire), "Team veto");
        } finally {
            board.removePlayerTeam(team);
            config.bracersFriendlyFire.set(original);
        }
        h.succeed();
    }

    private static void sirenPairKeys(GameTestHelper h) {
        var level = h.getLevel();
        var pos = h.absolutePos(new BlockPos(6, 3, 6));
        discoveryFixture(level, pos, "sunken_temple");
        var first = player(h);
        var second = player(h);
        first.setPos(Vec3.atCenterOf(pos.south(4)));
        second.setPos(Vec3.atCenterOf(pos.south(5)));
        for (int i = 0; i < 36; i++) second.getInventory().setItem(i, new ItemStack(Items.STONE, 64));
        for (var home : List.of(pos, pos.east(3))) {
            level.setBlockAndUpdate(home, Blocks.WATER.defaultBlockState());
            var siren = OlympusEntities.SIREN.get().create(level, null, home, EntitySpawnReason.STRUCTURE, false, false);
            check(h, level.addFreshEntity(siren), "Spawn temple siren");
            var killer = home.equals(pos) ? first : second;
            siren.hurtServer(level, killer.damageSources().playerAttack(killer), 10000);
            siren.discard();
            if (home.equals(pos)) check(h, first.getMainHandItem().isEmpty(), "First guard alone awards no key");
        }
        check(h, first.getMainHandItem().is(OlympusItems.DUNGEON_KEY), "First guard contributor receives key");
        second.getInventory().clearContent();
        DungeonLoot.collect(second);
        DungeonLoot.collect(second);
        near(h, second.getInventory().countItem(OlympusItems.DUNGEON_KEY.get()), 1, "Exactly one deferred key");
        var area = new net.minecraft.world.phys.AABB(pos).inflate(5);
        level.getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, area).forEach(Entity::discard);
        var data = level.getDataStorage().computeIfAbsent(BossReturns.TYPE);
        data.process(level, level.getOverworldClockTime() + BossReturns.DELAY);
        near(h, level.getEntitiesOfClass(dev.xylonity.olympus.common.entity.SirenEntity.class, area).size(), 2,
                "Both sirens return underwater");
        h.succeed();
    }

    private static void dungeonReset(GameTestHelper h) {
        var level = h.getLevel();
        // This integration test must never issue a world-wide command in a user's save.
        if (!(level.getServer() instanceof GameTestServer)) {
            h.succeed();
            return;
        }
        var admin = player(h);
        check(h, adminCommand(admin, "dungeon reset confirm") == 0, "No reset without a preview");
        var origin = new BlockPos(145, 180, 96);
        var rotation = net.minecraft.world.level.block.Rotation.CLOCKWISE_90;
        var template = net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement.single("olympus:minotaur_labyrinth_2")
                .apply(net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool.Projection.RIGID);
        var box = template.getBoundingBox(level.getStructureTemplateManager(), origin, rotation);
        var piece = new net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece(level.getStructureTemplateManager(),
                template, origin, 0, rotation, box, net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings.APPLY_WATERLOGGING);
        var type = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getValue(Olympus.of("minotaur_labyrinth"));
        var startPos = ChunkPos.containing(origin);
        var start = new StructureStart(type, startPos, 0, new PiecesContainer(List.of(piece)));
        box.intersectingChunks().forEach(pos -> level.getChunk(pos.x(), pos.z()).addReferenceForStructure(type, startPos.pack()));
        level.getChunkAt(origin).setStartForStructure(type, start);
        // Stack independent starts at different heights in one origin chunk to exercise multi-start indexing.
        var checks = new java.util.ArrayList<BlockPos>();
        var waveSpawners = new java.util.HashMap<BlockPos, String>();
        var names = List.of("celestial_parthenon", "gorgon_temple", "hydra_lair", "sunken_temple", "spartan_barracks");
        for (int i = 0; i < names.size(); i++) {
            var name = names.get(i);
            var base = origin.below(34 * (i + 1));
            var element = net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement.single("olympus:" + name)
                    .apply(net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool.Projection.RIGID);
            var bounds = element.getBoundingBox(level.getStructureTemplateManager(), base, rotation);
            var part = new net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece(level.getStructureTemplateManager(),
                    element, base, 0, rotation, bounds, net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings.APPLY_WATERLOGGING);
            var structure = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getValue(Olympus.of(name));
            bounds.intersectingChunks().forEach(pos -> level.getChunk(pos.x(), pos.z()).addReferenceForStructure(structure, startPos.pack()));
            level.getChunkAt(base).setStartForStructure(structure, new StructureStart(structure, startPos, 0, new PiecesContainer(List.of(part))));
            var settings = new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings().setRotation(rotation);
            for (var wave : level.getStructureTemplateManager().get(Olympus.of(name)).orElseThrow()
                    .filterBlocks(base, settings, OlympusBlocks.PARTHENON_SPAWNER.get())) {
                waveSpawners.put(wave.pos(), name);
            }
            var markers = level.getStructureTemplateManager().get(Olympus.of(name)).orElseThrow()
                    .filterBlocks(base, settings, OlympusBlocks.LOCKED_CHEST.get());
            if (name.equals("hydra_lair")) {
                var spawn = base.offset(new BlockPos(20, 4, 23).rotate(rotation));
                var fighter = player(h);
                fighter.setPos(Vec3.atCenterOf(spawn));
                var boss = OlympusEntities.HYDRA.get().create(level, null, spawn, EntitySpawnReason.STRUCTURE, false, false);
                level.addFreshEntity(boss);
                for (int heads = boss.headCount(); heads > 0 && boss.isAlive(); heads--) {
                    boss.damageCooldownTime = 0;
                    boss.hurtServer(level, fighter.damageSources().playerAttack(fighter), 10000);
                }
                check(h, !boss.isAlive(), "Defeat all Hydra heads");
                boss.discard();
                var missing = markers.getFirst().pos();
                var occupied = markers.getLast().pos();
                level.setBlockAndUpdate(missing.below(), Blocks.STONE.defaultBlockState());
                level.setBlockAndUpdate(missing, Blocks.AIR.defaultBlockState());
                level.setBlockAndUpdate(missing.above(), Blocks.AIR.defaultBlockState());
                level.setBlockAndUpdate(occupied, Blocks.DIAMOND_BLOCK.defaultBlockState());
                DungeonLoot.collect(fighter);
                check(h, fighter.getMainHandItem().is(OlympusItems.DUNGEON_KEY), "Hydra victory key");
                check(h, level.getBlockState(missing).equals(markers.getFirst().state()), "Restore rotated Hydra chest");
                check(h, level.getBlockState(occupied).is(Blocks.DIAMOND_BLOCK), "Preserve occupied Hydra chest spot");
                check(h, PersonalChest.open(1, fighter, missing, DungeonLoot.at(level, missing)) != null, "Hydra key opens repaired chest");
                fighter.discard();
            }
            for (var marker : markers) {
                checks.add(marker.pos());
                level.setBlockAndUpdate(marker.pos(), Blocks.DIAMOND_BLOCK.defaultBlockState());
            }
        }
        var spawner = origin.below(34).offset(new BlockPos(18, 13, 15).rotate(rotation));
        level.setBlockAndUpdate(spawner, OlympusBlocks.PARTHENON_SPAWNER.get().defaultBlockState());
        var previousSpawner = level.getBlockEntity(spawner);
        var chest = origin.offset(new BlockPos(34, 1, 42).rotate(rotation));
        var home = origin.offset(new BlockPos(38, 1, 38).rotate(rotation));
        var outside = origin.above(26);
        level.setBlockAndUpdate(chest, Blocks.DIAMOND_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(outside, Blocks.EMERALD_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(home.below(), Blocks.STONE.defaultBlockState());
        var old = OlympusEntities.MINOTAUR.get().create(level, null, home, EntitySpawnReason.STRUCTURE, false, false);
        old.setNoAi(true);
        level.addFreshEntity(old);
        var oldId = old.getUUID();
        var drop = new net.minecraft.world.entity.item.ItemEntity(level, home.getX() + 0.5, home.getY(), home.getZ() + 0.5,
                new ItemStack(Items.STICK));
        drop.setNoGravity(true);
        drop.setDeltaMovement(Vec3.ZERO);
        level.addFreshEntity(drop);
        boolean[] confirmed = {false};
        var shortRegion = net.minecraft.world.level.dimension.DimensionType.getStorageFolder(level.dimension(),
                level.getServer().getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT))
                .resolve("region").resolve("r.9999.9999.mca");
        h.onEachTick(() -> {
            if (h.getTick() < 175) return;
            if (h.getTick() == 175) {
                try {
                    java.nio.file.Files.createDirectories(shortRegion.getParent());
                    java.nio.file.Files.write(shortRegion, new byte[128]);
                } catch (java.io.IOException error) {
                    throw new AssertionError(error);
                }
                BossReturns.wavesCleared(level, spawner, "celestial_parthenon", BossReturns.PARTHENON_DELAY);
                check(h, adminCommand(admin, "dungeon reset") == 1, "Start saved region scan");
                return;
            }
            if (h.getTick() % 25 != 0 && !confirmed[0]) return;
            if (!confirmed[0]) {
                confirmed[0] = adminCommand(admin, "dungeon reset confirm") == 1;
                if (confirmed[0]) {
                    try {
                        java.nio.file.Files.deleteIfExists(shortRegion);
                    } catch (java.io.IOException ignored) {}
                }
                return;
            }
            if (!level.hasChunkAt(chest) || !level.getBlockState(chest).is(OlympusBlocks.LOCKED_CHEST)) return;
            if (!checks.stream().allMatch(pos -> level.hasChunkAt(pos) && level.getBlockState(pos).is(OlympusBlocks.LOCKED_CHEST))) return;
            near(h, waveSpawners.size(), 3, "All three wave templates have a spawner");
            waveSpawners.forEach((pos, expected) -> {
                var block = level.getBlockEntity(pos);
                check(h, block instanceof ParthenonSpawnerBlockEntity && expected.equals(block.saveWithoutMetadata(level.registryAccess())
                        .getStringOr("wave_dungeon", "")), "Reset preserves encounter type " + expected);
            });
            check(h, level.getBlockEntity(spawner) instanceof ParthenonSpawnerBlockEntity
                    && level.getBlockEntity(spawner) != previousSpawner && BossReturns.wavesReady(level, spawner, "celestial_parthenon"),
                    "Fresh Parthenon spawner and cleared cooldown");
            check(h, level.getBlockState(outside).is(Blocks.EMERALD_BLOCK), "Outside terrain unchanged");
            check(h, level.getEntity(oldId) == null && level.getEntity(drop.getUUID()) == null, "Old boss and drops removed");
            var bosses = level.getEntitiesOfClass(dev.xylonity.olympus.common.entity.MinotaurEntity.class,
                    net.minecraft.world.phys.AABB.of(box));
            check(h, bosses.size() == 1 && bosses.getFirst().getSpawnType() == EntitySpawnReason.STRUCTURE,
                    "Exactly one new structure boss");
            h.succeed();
        });
    }

    private static void bossReturns(GameTestHelper h) {
        var level = h.getLevel();
        var home = h.absolutePos(new BlockPos(6, 3, 6));
        discoveryFixture(level, home);
        level.setBlockAndUpdate(home.below(), Blocks.STONE.defaultBlockState());
        // NeoForge's FakePlayer otherwise discards menu providers without ever invoking them.
        var visitor = preparePlayer(h, new FakePlayer(level, new GameProfile(UUID.randomUUID(), "LootTester")) {
            @Override
            public java.util.OptionalInt openMenu(net.minecraft.world.MenuProvider provider,
                    Consumer<net.minecraft.network.RegistryFriendlyByteBuf> writer) {
                var menu = provider.createMenu(1, getInventory(), this);
                if (menu == null) return java.util.OptionalInt.empty();
                containerMenu = menu;
                return java.util.OptionalInt.of(1);
            }
        });
        visitor.setPos(Vec3.atCenterOf(home));
        check(h, StructureDiscoveries.discover(visitor), "Arena discovery");
        var seen = visitor.getData(OlympusAttachments.DISCOVERIES);
        String legacy = level.dimension().identifier() + "/olympus:hermes_waystation/" + ChunkPos.containing(home).pack();
        seen.putBoolean(legacy, true);
        var landmark = BossReturns.journal(visitor).getCompoundOrEmpty(legacy);
        check(h, landmark.getBooleanOr("approximate", false) && !landmark.contains("ready"),
                "Legacy landmarks use origin chunk coordinates without a boss timer");
        level.getServer().getCommands().performPrefixedCommand(visitor.createCommandSourceStack(), "olympus forget " + legacy);
        check(h, !seen.contains(legacy) && !BossReturns.journal(visitor).contains(legacy),
                "Forgetting a location removes it from the player's journal");
        var staleMinion = OlympusEntities.ELITE_HARPY.get().create(level, EntitySpawnReason.MOB_SUMMONED);
        staleMinion.setPos(Vec3.atCenterOf(home));
        staleMinion.getPersistentData().putString("olympus:bident_owner", visitor.getStringUUID());
        staleMinion.getPersistentData().putBoolean("olympus:bident_slot_counted", true);
        check(h, !level.addFreshEntity(staleMinion), "Stale counted Bident minion is rejected before entering level");
        var corruptedMinion = OlympusEntities.HARPY.get().create(level, EntitySpawnReason.MOB_SUMMONED);
        corruptedMinion.setPos(Vec3.atCenterOf(home));
        corruptedMinion.getPersistentData().putString("olympus:bident_owner", visitor.getStringUUID());
        corruptedMinion.getPersistentData().putBoolean("olympus:bident_slot_counted", false);
        check(h, !level.addFreshEntity(corruptedMinion), "Previously corrupted uncounted Bident minion is rejected on load");
        var tempMinion = OlympusEntities.HARPY.get().create(level, EntitySpawnReason.MOB_SUMMONED);
        tempMinion.setPos(Vec3.atCenterOf(home));
        dev.xylonity.olympus.common.item.ability.BidentMinionAbility.bindTemporary(tempMinion, visitor, level.getGameTime() + 100);
        check(h, level.addFreshEntity(tempMinion), "Temporary Bident minion with expiry is allowed");
        tempMinion.discard();
        var boss = OlympusEntities.MEDUSA.get().create(level, null, home, EntitySpawnReason.STRUCTURE, false, false);
        check(h, level.addFreshEntity(boss), "Spawn arena boss");
        visitor.setPos(Vec3.atCenterOf(home.east(40)));
        boss.setTarget(visitor);
        check(h, boss.getTarget() == null && !boss.getPersistentData().contains("olympus:arena_warning"),
                "Outside-arena target blocked without warning");
        visitor.setPos(Vec3.atCenterOf(home.east(6)));
        boss.setTarget(visitor);
        check(h, boss.getTarget() == null, "Warning before targeting");
        boss.getPersistentData().putLong("olympus:arena_warning", level.getGameTime());
        boss.setTarget(visitor);
        check(h, boss.getTarget() == visitor, "Arena fight after warning");
        var ally = player(h);
        var spectator = player(h);
        var chestPos = home.north(2);
        level.setBlockAndUpdate(chestPos, OlympusBlocks.LOCKED_CHEST.get().defaultBlockState());
        var site = DungeonLoot.at(level, chestPos);
        check(h, site != null && PersonalChest.open(1, visitor, chestPos, site) == null, "Locked before victory");
        boss.hurtServer(level, visitor.damageSources().playerAttack(visitor), 4);
        boss.setInvulnerableTime(0);
        boss.hurtServer(level, ally.damageSources().playerAttack(ally), 10000);
        boss.discard();
        var key = visitor.getMainHandItem().copy();
        check(h, key.is(OlympusItems.DUNGEON_KEY) && ally.getMainHandItem().is(OlympusItems.DUNGEON_KEY),
                "Both attackers receive keys");
        check(h, visitor.getInventory().getNonEquipmentItems().stream().anyMatch(stack -> stack.is(OlympusItems.MEDUSA_HEAD))
                && ally.getInventory().getNonEquipmentItems().stream().anyMatch(stack -> stack.is(OlympusItems.MEDUSA_HEAD)),
                "Both participants receive the boss drop");
        spectator.setItemInHand(InteractionHand.MAIN_HAND, key.copy());
        check(h, PersonalChest.open(1, spectator, chestPos, site) == null, "A bystander cannot use a stolen key");
        h.useBlock(new BlockPos(6, 3, 4), visitor);
        var one = visitor.containerMenu;
        var two = PersonalChest.open(1, ally, chestPos, site);
        check(h, one instanceof PersonalChest && two != null && visitor.getMainHandItem().isEmpty() && ally.getMainHandItem().isEmpty(),
                "Consume one key per participant");
        check(h, !one.getSlot(0).container.isEmpty() && !two.getSlot(0).container.isEmpty(), "Both receive loot");
        for (int i = 0; i < 27; i++) one.getSlot(i).remove(64);
        visitor.closeContainer();
        var otherPos = chestPos.east();
        level.setBlockAndUpdate(otherPos, OlympusBlocks.LOCKED_CHEST.get().defaultBlockState());
        var other = PersonalChest.open(2, visitor, otherPos, site);
        check(h, other != null && !other.getSlot(0).container.isEmpty(), "One personal key opens both chests");
        var again = PersonalChest.open(2, visitor, chestPos, site);
        check(h, again.getSlot(0).container.isEmpty() && !two.getSlot(0).container.isEmpty(), "No reroll or shared inventory");
        long ready = level.getOverworldClockTime() + 240000;
        var entries = BossReturns.journal(visitor);
        var known = entries.getCompoundOrEmpty(site.id());
        check(h, known.getLongOr("ready", -1) == ready && known.contains("home"), "Ten days after victory");
        var newcomer = player(h);
        var shared = BossReturns.journal(newcomer);
        check(h, !shared.contains(site.id()) && shared.keySet().stream().anyMatch(id -> {
            var summary = shared.getCompoundOrEmpty(id);
            return summary.getLongOr("ready", -1) == ready && summary.size() == 2
                    && summary.getStringOr("dungeon", "").equals("gorgon_temple");
        }), "Late joiner sees the same boss timer without coordinates");
        String unknownId = shared.keySet().stream().filter(id -> id.startsWith("unknown/")
                && shared.getCompoundOrEmpty(id).getStringOr("dungeon", "").equals("gorgon_temple")
                && shared.getCompoundOrEmpty(id).getLongOr("ready", -1) == ready).findFirst().orElse("");
        check(h, !unknownId.isEmpty() && BossReturns.forget(newcomer, unknownId) == 1
                && !BossReturns.journal(newcomer).contains(unknownId),
                "Forgetting an undiscovered timer hides it from the player's journal");
        var remainingTimers = BossReturns.journal(newcomer).copy();
        newcomer.setPos(Vec3.atCenterOf(home));
        check(h, StructureDiscoveries.discover(newcomer) && BossReturns.journal(newcomer).getCompoundOrEmpty(site.id()).equals(known),
                "Discovery reveals the location without requiring combat");
        check(h, BossReturns.forget(newcomer, site.id()) == 1 && BossReturns.journal(newcomer).equals(remainingTimers),
                "Forgetting a discovered dungeon with an active timer does not leave an undiscovered entry behind");
        newcomer.setPos(visitor.position()); // Leave the boss spawn clear for the respawn checks.
        var data = level.getDataStorage().computeIfAbsent(BossReturns.TYPE);
        var codec = BossReturns.TYPE.codecFactory().create(level);
        var ops = net.minecraft.nbt.NbtOps.INSTANCE;
        var saved = codec.encodeStart(ops, data).getOrThrow();
        var restored = codec.parse(ops, saved).getOrThrow();
        var area = new net.minecraft.world.phys.AABB(home).inflate(2);
        level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, area).forEach(Entity::discard);
        level.getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, area).forEach(Entity::discard);
        restored.process(level, ready - 1);
        check(h, level.getEntitiesOfClass(MedusaEntity.class, area).isEmpty(), "No early return");
        level.setBlockAndUpdate(home, Blocks.STONE.defaultBlockState());
        restored.process(level, ready);
        check(h, level.getEntitiesOfClass(MedusaEntity.class, area).isEmpty(), "Obstructed arena");
        level.setBlockAndUpdate(home, Blocks.AIR.defaultBlockState());
        var previousDifficulty = level.getServer().getWorldData().getDifficulty();
        try {
            level.getServer().setDifficulty(net.minecraft.world.Difficulty.PEACEFUL, true);
            restored.process(level, ready);
            check(h, level.getEntitiesOfClass(MedusaEntity.class, area).isEmpty(), "Peaceful must not spawn or delete pending boss");
        } finally {
            level.getServer().setDifficulty(previousDifficulty, true);
        }
        restored.process(level, ready);
        restored.process(level, ready);
        var spawned = level.getEntitiesOfClass(MedusaEntity.class, area);
        near(h, spawned.size(), 1, "Exactly one return after Peaceful and reload");
        visitor.setItemInHand(InteractionHand.MAIN_HAND, key);
        check(h, PersonalChest.open(3, visitor, chestPos, site) == null, "Old key expires at respawn");
        var next = spawned.getFirst();
        next.hurtServer(level, visitor.damageSources().playerAttack(visitor), 10000);
        check(h, PersonalChest.open(4, visitor, chestPos, site) == null, "Old key cannot open a new round");
        for (int i = 1; i < 9; i++) {
            if (visitor.getInventory().getItem(i).is(OlympusItems.DUNGEON_KEY)) visitor.getInventory().setSelectedSlot(i);
        }
        var fresh = PersonalChest.open(5, visitor, chestPos, site);
        check(h, fresh != null && !fresh.getSlot(0).container.isEmpty(), "New victory rolls new loot");
        spawned.forEach(Entity::discard);
        level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, area).forEach(Entity::discard);
        level.getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, area).forEach(Entity::discard);
        var rewound = codec.parse(ops, saved).getOrThrow();
        long rewoundNow = ready - BossReturns.DELAY - 1000;
        rewound.process(level, rewoundNow);
        rewound.process(level, ready - 1001);
        check(h, level.getEntitiesOfClass(MedusaEntity.class, area).isEmpty(), "Rewound timer still waits ten days");
        rewound.process(level, ready - 1000);
        near(h, level.getEntitiesOfClass(MedusaEntity.class, area).size(), 1, "Rewound timer clamped to ten days");
        check(h, !AbilityTargets.allowed(visitor, visitor, OlympusConfig.INSTANCE.spearFriendlyFire), "No self hit");
        h.succeed();
    }

    private static void discoveries(GameTestHelper h) {
        var level = h.getLevel();
        var pos = new BlockPos(95, 220, 32);
        discoveryFixture(level, pos);
        discoveryFixture(level, pos.east(64));
        var visitor = player(h);
        visitor.setPos(Vec3.atCenterOf(pos.below(40)));
        check(h, !StructureDiscoveries.discover(visitor), "Passing underneath a landmark");
        visitor.setPos(Vec3.atCenterOf(pos));
        visitor.setGameMode(GameType.SPECTATOR);
        check(h, !StructureDiscoveries.discover(visitor), "Spectators must not consume discoveries");
        visitor.setGameMode(GameType.SURVIVAL);
        check(h, StructureDiscoveries.discover(visitor), "First visit");
        visitor.setPos(Vec3.atCenterOf(pos.east()));
        check(h, !StructureDiscoveries.discover(visitor), "Crossing a chunk boundary inside one landmark");
        var other = player(h);
        other.setPos(Vec3.atCenterOf(pos));
        check(h, StructureDiscoveries.discover(other), "Independent player discovery");

        var reporter = net.minecraft.util.ProblemReporter.DISCARDING;
        var save = net.minecraft.world.level.storage.TagValueOutput.createWithContext(reporter, level.registryAccess());
        visitor.saveWithoutId(save);
        var loaded = new FakePlayer(level, visitor.getGameProfile());
        loaded.load(net.minecraft.world.level.storage.TagValueInput.create(reporter, level.registryAccess(), save.buildResult()));
        loaded.setPos(Vec3.atCenterOf(pos));
        check(h, !StructureDiscoveries.discover(loaded), "Discovery saved with player");
        loaded.setPos(Vec3.atCenterOf(pos.east(64)));
        check(h, StructureDiscoveries.discover(loaded), "Second landmark of same kind");
        h.succeed();
    }

    static final BlockPos LOOT_FIXTURE = new BlockPos(32, 220, 32);
    static final GameProfile LOOT_PARTIAL = new GameProfile(new UUID(413, 78), "LootPartial");
    static final GameProfile LOOT_OWNER = new GameProfile(new UUID(413, 77), "LootOwner");

    private static void personalStructureLoot(GameTestHelper h) {
        var level = h.getLevel();
        var first = preparePlayer(h, new FakePlayer(level, LOOT_OWNER));
        var second = preparePlayer(h, new FakePlayer(level, LOOT_PARTIAL));
        var pos = LOOT_FIXTURE;
        // Outside the test structure so the copied world can verify this claim after a server restart.
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos, Blocks.CHEST.defaultBlockState());
        var chest = (ChestBlockEntity) level.getBlockEntity(pos);
        var key = ResourceKey.create(Registries.LOOT_TABLE, Olympus.of("chests/hydra_lair"));
        chest.setLootTable(key, 12345L);
        check(h, chest.isEmpty() && chest.getLootTable() == key && !chest.canPlaceItem(0, new ItemStack(Items.STICK)),
                "Automation must not generate or insert shared loot");
        var one = chest.createMenu(1, first.getInventory(), first);
        var two = chest.createMenu(2, second.getInventory(), second);
        check(h, one instanceof PersonalChest && two instanceof PersonalChest, "Personal menus");
        var a = one.getSlot(0).container;
        var b = two.getSlot(0).container;
        check(h, a != b && !a.isEmpty() && !b.isEmpty(), "Concurrent rolls are independent");
        check(h, !one.getSlot(0).mayPlace(new ItemStack(Items.STICK)), "Extraction only");
        int slot = 0;
        while (a.getItem(slot).isEmpty()) slot++;
        check(h, !one.quickMoveStack(first, slot).isEmpty(), "Shift-click loot");
        var partial = java.util.stream.IntStream.range(0, 27).mapToObj(i -> a.getItem(i).copy()).toList();
        one.removed(first);
        var again = chest.createMenu(3, first.getInventory(), first);
        for (int i = 0; i < 27; i++) {
            check(h, ItemStack.matches(partial.get(i), again.getSlot(i).getItem()), "Partial claim changed slot " + i);
            again.getSlot(i).remove(64);
        }
        again.removed(first);
        check(h, !b.isEmpty() && chest.isEmpty(), "Other viewer keeps their loot");
        check(h, chest.getDisplayName().equals(Component.translatable("container.olympus.personal_loot")), "Personal chest title");
        check(h, b.countItem(Items.FLINT_AND_STEEL) == 1, "Guaranteed Hydra tool");
        for (int i = 0; i < 27; i++) {
            if (b.getItem(i).is(Items.FLINT_AND_STEEL)) two.getSlot(i).remove(1);
        }
        check(h, !b.isEmpty() && b.countItem(Items.FLINT_AND_STEEL) == 0, "Partial fixture");
        two.removed(second);
        var empty = chest.createMenu(4, first.getInventory(), first);
        check(h, empty.getSlot(0).container.isEmpty(), "Empty claim rerolled");
        empty.removed(first);
        var ordinaryPos = new BlockPos(8, 2, 8);
        h.setBlock(ordinaryPos, Blocks.CHEST);
        var ordinary = (ChestBlockEntity) level.getBlockEntity(h.absolutePos(ordinaryPos));
        ordinary.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, Identifier.parse("minecraft:chests/simple_dungeon")), 99L);
        var vanilla = ordinary.createMenu(5, first.getInventory(), first);
        check(h, !(vanilla instanceof PersonalChest) && ordinary.getLootTable() == null, "Vanilla chest changed");
        vanilla.removed(first);
        ordinary.clearContent();
        ordinary.setLootTable(key, 12345L);
        var another = ordinary.createMenu(6, first.getInventory(), first);
        check(h, !another.getSlot(0).container.isEmpty(), "Same player can loot another chest");
        another.removed(first);
        var absLeft = h.absolutePos(ordinaryPos);
        var absRight = h.absolutePos(ordinaryPos.east());
        level.setBlockAndUpdate(absLeft, Blocks.CHEST.defaultBlockState()
                .setValue(ChestBlock.FACING, Direction.NORTH)
                .setValue(ChestBlock.TYPE, net.minecraft.world.level.block.state.properties.ChestType.LEFT));
        level.setBlockAndUpdate(absRight, Blocks.CHEST.defaultBlockState()
                .setValue(ChestBlock.FACING, Direction.NORTH)
                .setValue(ChestBlock.TYPE, net.minecraft.world.level.block.state.properties.ChestType.RIGHT));
        var leftChest = (ChestBlockEntity) level.getBlockEntity(absLeft);
        leftChest.setLootTable(key, 12345L);
        var leftContainer = ChestBlock.getContainer((ChestBlock) Blocks.CHEST, level.getBlockState(absLeft), level, absLeft, true);
        var rightContainer = ChestBlock.getContainer((ChestBlock) Blocks.CHEST, level.getBlockState(absRight), level, absRight, true);
        check(h, leftContainer == leftChest && !leftContainer.canPlaceItem(0, new ItemStack(Items.STICK)),
                "Adjacent normal chest must not bypass personal chest hopper lock");
        check(h, rightContainer == level.getBlockEntity(absRight) && rightContainer.canPlaceItem(0, new ItemStack(Items.STICK)),
                "Adjacent normal chest stays independently usable");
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
        check(h, PersonalChest.matches((ChestBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(pos))), "Personal Parthenon loot");
        h.succeed();
    }

    private static void spawnerWaves(GameTestHelper h) {
        var player = player(h);
        BlockPos pos = new BlockPos(8, 1, 8);
        h.setBlock(pos, OlympusBlocks.PARTHENON_SPAWNER.get());
        var home = h.absolutePos(pos);
        discoveryFixture(h.getLevel(), home, "celestial_parthenon");
        player.setPos(Vec3.atCenterOf(home.above()));
        check(h, StructureDiscoveries.discover(player), "Discover Parthenon");
        String site = DungeonLoot.at(h.getLevel(), home).id();
        var discovered = BossReturns.journal(player).getCompoundOrEmpty(site);
        check(h, discovered.getLongOr("ready", -1) == 0 && discovered.contains("home"),
                "Newly discovered Parthenon shows as ready");
        var spawner = h.getBlockEntity(pos, ParthenonSpawnerBlockEntity.class);
        ParthenonSpawnerBlockEntity.serverTick(h.getLevel(), h.absolutePos(pos), h.getBlockState(pos), spawner);
        var bounds = new net.minecraft.world.phys.AABB(h.absolutePos(pos)).inflate(10);
        var first = h.getLevel().getEntitiesOfClass(HarpyEntity.class, bounds);
        near(h, first.size(), 2, "First wave count");
        check(h, first.stream().noneMatch(HarpyEntity::isElite), "First wave elite");
        first.getFirst().hurtServer(h.getLevel(), player.damageSources().playerAttack(player), 4);
        first.forEach(Entity::discard);
        ParthenonSpawnerBlockEntity.serverTick(h.getLevel(), h.absolutePos(pos), h.getBlockState(pos), spawner);
        h.runAfterDelay(42, () -> {
            var second = h.getLevel().getEntitiesOfClass(HarpyEntity.class, bounds);
            near(h, second.size(), 3, "Second wave count");
            near(h, second.stream().filter(HarpyEntity::isElite).count(), 1, "Second wave elite count");
            second.forEach(Entity::discard);
            h.runAfterDelay(25, () -> {
                check(h, player.getMainHandItem().is(OlympusItems.PARTHENON_KEY), "First-wave contributor receives key");
                h.runAfterDelay(80, () -> {
                    var level = h.getLevel();
                    var entries = BossReturns.journal(player);
                    var entry = entries.getCompoundOrEmpty(site);
                    near(h, entries.keySet().stream().filter(id -> entries.getCompoundOrEmpty(id).contains("home")
                            && entries.getCompoundOrEmpty(id).getStringOr("dungeon", "").equals("celestial_parthenon")).count(),
                            1, "Wave cooldown updates the existing discovery");
                    long ready = entry.getLongOr("ready", -1);
                    check(h, entry.getStringOr("dungeon", "").equals("celestial_parthenon") && Math.abs(ready - level.getOverworldClockTime() - 72000L) < 10,
                            "Parthenon listed for three Overworld days");
                    check(h, !BossReturns.wavesReady(level, home, "celestial_parthenon"), "No early replay");
                    var returns = level.getDataStorage().computeIfAbsent(BossReturns.TYPE);
                    returns.process(level, ready - 1);
                    check(h, !BossReturns.wavesReady(level, home, "celestial_parthenon"), "Wait through last tick");
                    returns.process(level, ready);
                    check(h, BossReturns.wavesReady(level, home, "celestial_parthenon"), "Parthenon recharged");
                    var recharged = BossReturns.journal(player).getCompoundOrEmpty(site);
                    check(h, recharged.getLongOr("ready", -1) == 0 && recharged.contains("home"),
                            "Discovered Parthenon stays visible after cooldown");
                    player.setPos(Vec3.atCenterOf(home.above()));
                    ParthenonSpawnerBlockEntity.serverTick(level, home, h.getBlockState(pos), spawner);
                    ParthenonSpawnerBlockEntity.serverTick(level, home, h.getBlockState(pos), spawner);
                    near(h, level.getEntitiesOfClass(HarpyEntity.class, bounds).size(), 2, "First wave on replay");
                    // Expired wave cooldown clears on wavesReady() so process() cannot wipe a newly started wave's fighters.
                    BossReturns.wavesCleared(level, home, "celestial_parthenon", 0L);
                    check(h, BossReturns.wavesReady(level, home, "celestial_parthenon"), "Expired wave clears immediately on wavesReady");
                    DungeonLoot.startWaves(level, home, "celestial_parthenon");
                    var fighterMob = h.spawn(OlympusEntities.HARPY.get(), pos.above());
                    DungeonLoot.bindWaveMob(level, home, "celestial_parthenon", fighterMob);
                    fighterMob.hurtServer(level, player.damageSources().playerAttack(player), 4);
                    fighterMob.discard();
                    returns.process(level, level.getOverworldClockTime() + BossReturns.PARTHENON_DELAY);
                    check(h, DungeonLoot.wavesWon(level, home, "celestial_parthenon", List.of()),
                            "process() must not wipe fighters of newly started wave");
                    // wavesWon() with no fighters must return false and pop stored firstDrops at pos.above().
                    DungeonLoot.startWaves(level, home, "celestial_parthenon");
                    var dropMob = h.spawn(OlympusEntities.CURSED_HOPLITE.get(), pos.above());
                    DungeonLoot.bindWaveMob(level, home, "celestial_parthenon", dropMob);
                    var dropItem = new net.minecraft.world.entity.item.ItemEntity(level, home.getX() + 0.5, home.getY() + 1, home.getZ() + 0.5,
                            new ItemStack(Items.GOLD_INGOT));
                    DungeonLoot.drops(new net.neoforged.neoforge.event.entity.living.LivingDropsEvent(
                            dropMob, level.damageSources().generic(), new java.util.ArrayList<>(List.of(dropItem)), false));
                    dropMob.discard();
                    var dropArea = new net.minecraft.world.phys.AABB(home.above()).inflate(2);
                    level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, dropArea).forEach(Entity::discard);
                    check(h, !DungeonLoot.wavesWon(level, home, "celestial_parthenon", List.of()),
                            "wavesWon with no fighters returns false");
                    near(h, level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, dropArea,
                            item -> item.getItem().is(Items.GOLD_INGOT)).size(), 1,
                            "Stored firstDrops popped at spawner when no fighters recorded");
                    h.succeed();
                });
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

    private static void dungeonArtifacts(GameTestHelper h) {
        var level = h.getLevel();
        var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, player(h).position())
                .create(LootContextParamSets.CHEST);
        var artifacts = java.util.Set.of(OlympusItems.APHRODITE_LYRE.get(), OlympusItems.BOW_OF_ARTEMIS.get(),
                OlympusItems.HERMES_SANDALS.get(), OlympusItems.INSTRUMENTS_OF_HEPHAESTUS.get(),
                OlympusItems.PERSEPHONE_CUP.get(), OlympusItems.POPPY_OF_DEMETER.get());
        for (String name : List.of("gorgon_temple", "minotaur_labyrinth", "hydra_lair", "spartan_barracks",
                "sunken_temple", "parthenon_chest")) {
            var table = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Olympus.of("chests/" + name)));
            var loot = table.getRandomItems(params, 12345L);
            near(h, loot.stream().filter(stack -> artifacts.contains(stack.getItem())).count(), 1, name + " one artifact");
            if (name.equals("hydra_lair")) check(h, loot.stream().anyMatch(stack -> stack.is(Items.FLINT_AND_STEEL)), "Hydra keeps fire starter");
        }
        var pool = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Olympus.of("dungeon_artifacts")));
        var found = new java.util.HashSet<net.minecraft.world.item.Item>();
        for (int seed = 1; seed <= 128; seed++) found.add(pool.getRandomItems(params, seed).getFirst().getItem());
        check(h, found.equals(artifacts), "All six Parthenon artifacts available");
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
        var originalState = data.afterHours().copy();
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
                    var trident = player.getInventory().getNonEquipmentItems().stream()
                            .filter(s -> s.is(Items.TRIDENT)).findFirst().orElseThrow();
                    var enchantments = h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
                    near(h, EnchantmentHelper.getItemEnchantmentLevel(enchantments.getOrThrow(Enchantments.UNBREAKING), trident), 3, "Unbreaking III");
                    near(h, EnchantmentHelper.getItemEnchantmentLevel(enchantments.getOrThrow(Enchantments.MENDING), trident), 1, "Mending");
                    near(h, EnchantmentHelper.getItemEnchantmentLevel(enchantments.getOrThrow(Enchantments.RIPTIDE), trident), 3, "Riptide III");
                    check(h, god.reward(3).equals(Items.TRIDENT.getDefaultInstance().getHoverName()), "Journal reward");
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
            players.add(player(h)); // A fifth player without a seat can participate.
            for (int size = 1; size <= 5; size++) {
                for (int i = 1; i < players.size(); i++) players.get(i).setGameMode(i < size ? GameType.SURVIVAL : GameType.SPECTATOR);
                BossTests.invite(h, players, size);
                check(h, Kronos.summon(caller, true) == 0, "Second Kronos summoned");
                var bosses = h.getLevel().getEntitiesOfClass(Kronos.class, caller.getBoundingBox().inflate(10));
                check(h, bosses.size() == 1, "Kronos count");
                var boss = bosses.getFirst();
                if (size == 5) boss.hurtServer(h.getLevel(), boss.damageSources().genericKill(), 10000);
                boss.discard();
            }
            BossTests.strike(h);
            long now = h.getLevel().getOverworldClockTime();
            check(h, data.finale().getLongOr("nextSummon", 0) == now + 168000, "Seven days after victory");
            check(h, Kronos.summon(caller, false) == 0, "Cooldown ignored");
            data.finale().putLong("nextSummon", now + 1);
            check(h, Kronos.remainingDays(h.getLevel()) == 1 && Kronos.summon(caller, false) == 0, "Last cooldown tick");
            data.finale().putLong("nextSummon", now);
            BossTests.invite(h, players.subList(0, 1), 1);
            h.getLevel().getEntitiesOfClass(Kronos.class, caller.getBoundingBox().inflate(10)).forEach(Kronos::discard);
            data.release(God.ZEUS);
            data.finale().putLong("nextSummon", now + 168000);
            check(h, adminCommand(caller, "kronos summon") == 1, "Admin bypasses cooldown and ascension");
            check(h, adminCommand(caller, "kronos summon") == 0, "Admin cannot duplicate Kronos");
            var portal = data.afterHours().getCompoundOrEmpty("portal").copy();
            for (var boss : h.getLevel().getEntitiesOfClass(Kronos.class, caller.getBoundingBox().inflate(10))) {
                boss.hurtServer(h.getLevel(), boss.damageSources().genericKill(), 10000);
                boss.discard();
            }
            check(h, !data.afterHours().contains("victory") && !data.finale().contains("active")
                    && portal.equals(data.afterHours().getCompoundOrEmpty("portal")), "Admin kill leaves portal intact");
        } finally {
            PortalTravel.started(h.getLevel());
            for (var key : List.copyOf(data.afterHours().keySet())) data.afterHours().remove(key);
            data.afterHours().merge(originalState);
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
        for (int attempt = 0; attempt < 5; attempt++) {
            if (attempt > 2) {
                ally.discard();
                ally = player(h);
                captive.setHealth(20);
                captive.setInvulnerableTime(0);
            }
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
            } else if (attempt > 2) {
                if (attempt == 3) ally.setHealth(0);
                else ally.discard();
                boss.tick();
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

    private static void thirteenthHour(GameTestHelper h) {
        var tag = new net.minecraft.nbt.CompoundTag();
        var data = new Pantheon(tag);
        long first = TartarosCycle.epoch(data, 45000);
        long epoch = TartarosCycle.epoch(new Pantheon(tag.copy()), 55000);
        check(h, epoch == first && first == 45000, "Bridge clock survives a restart during reassembly");
        int[] times = {0, 9599, 9600, 10199, 10200, 11799, 11800, 11999, 12000};
        var expected = List.of("COLLAPSE", "COLLAPSE", "RISING", "RISING", "OPEN", "OPEN", "WARNING", "WARNING", "COLLAPSE");
        var level = h.getLevel();
        var pos = h.absolutePos(new BlockPos(1, 2, 1));
        var chest = pos.above();
        level.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
        var inventory = (net.minecraft.world.level.block.entity.ChestBlockEntity) level.getBlockEntity(chest);
        inventory.setItem(0, new ItemStack(net.minecraft.world.item.Items.GOLD_INGOT, 3));
        for (int i = 0; i < times.length; i++) {
            var effect = TartarosCycle.phaseAt(epoch, epoch + times[i], 12000, 200);
            check(h, effect.phase().name().equals(expected.get(i)), "Bridge phase at " + times[i]);
            roundTrip(h, dev.xylonity.olympus.network.payload.TimeEffectPayload.CODEC, effect);
            TartarosCycle.apply(level, pos, effect.phase());
            TartarosCycle.apply(level, chest, effect.phase());
            boolean solid = !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
            check(h, solid == (times[i] >= 10200 && times[i] < 12000), "Collision follows bridge at " + times[i]);
            check(h, inventory == level.getBlockEntity(chest) && inventory.getItem(0).getCount() == 3,
                    "No player storage reset during phase change");
        }
        check(h, TartarosCycle.phaseAt(epoch, epoch + 5970, 6000, 30).phase() == TartarosCycle.Phase.WARNING,
                "Custom cycle and warning length");
        h.succeed();
    }

    private static void tartarosGate(GameTestHelper h) {
        var level = h.getLevel();
        var server = level.getServer();
        var depths = server.getLevel(TartarosWorld.KEY);
        check(h, depths != null, "Tartaros dimension missing");
        TartarosWorld.ensureArrival(depths);
        check(h, PortalTravel.ARRIVAL.equals(PortalTravel.find(depths, PortalTravel.ARRIVAL, false)), "Unsafe arrival");
        for (var point : List.of(new BlockPos(64, 14, 26), new BlockPos(0, 95, -48), new BlockPos(0, 95, -67), new BlockPos(192, 95, 0),
                new BlockPos(-192, 95, 0), new BlockPos(0, 95, 192), new BlockPos(0, 95, -192))) {
            check(h, !depths.getBlockState(point).isAir(), "Disconnected path at " + point);
        }
        check(h, new java.util.HashSet<>(TartarosCycle.STONES).size() == TartarosCycle.STONES.size(),
                "Bridge sections must not overlap");
        for (var gate : TrialGate.ALL) {
            var face = gate.at(0, 113, 36);
            check(h, depths.getBlockState(face).is(Blocks.POLISHED_BLACKSTONE)
                    && depths.getBlockState(gate.at(0, 119, 36)).getLightEmission() > 0, "Clock dial " + gate);
            check(h, !depths.isEmptyBlock(gate.at(0, 126, 35)), "Missing crest " + gate);
            for (int d = 35; d <= 76; d++) {
                var feet = gate.at(0, 96, d);
                check(h, depths.isEmptyBlock(feet) && depths.isEmptyBlock(feet.above()), "Blocked arch " + gate + " " + d);
                if (d >= 49 && d <= 66) {
                    for (int offset = -2; offset <= 2; offset++) {
                        check(h, TartarosCycle.STONES.contains(gate.at(offset, 95, d)), "Deck gap " + gate);
                    }
                } else check(h, depths.getBlockState(feet.below()).isSolid(), "Missing landing " + gate + " " + d);
            }
            var edge = gate.at(2, 95, 55);
            TartarosCycle.apply(depths, edge, TartarosCycle.Phase.OPEN);
            check(h, depths.getBlockState(edge).getValue(TimeBridgeBlock.INLAY).name().equals(gate.name()), "Inlay " + gate);
            TartarosCycle.apply(depths, edge, TartarosCycle.Phase.WARNING);
            check(h, depths.getBlockState(edge).is(OlympusBlocks.TIME_BRIDGE_CRACKED.get()), "Warning " + gate);
            TartarosCycle.apply(depths, edge, TartarosCycle.Phase.COLLAPSE);
            check(h, depths.isEmptyBlock(edge), "Broken bridge collision " + gate);
        }
        var state = Pantheon.get(server).afterHours();
        var before = state.copy();
        // FakePlayerNetHandler drops the position packet. Apply its absolute destination
        // after the real dimension transfer so the test can also verify safe coordinates.
        java.util.function.Supplier<FakePlayer> createTraveler = () -> preparePlayer(h, new FakePlayer(level, new GameProfile(UUID.randomUUID(), "Traveler")) {
            @Override
            public boolean teleportTo(net.minecraft.server.level.ServerLevel destination, double x, double y, double z,
                    java.util.Set<net.minecraft.world.entity.Relative> relatives, float yaw, float pitch, boolean reset) {
                if (!super.teleportTo(destination, x, y, z, relatives, yaw, pitch, reset)) return false;
                setPos(x, y, z);
                return true;
            }
        });
        var traveler = createTraveler.get();
        var visitor = createTraveler.get();
        try {
            state.remove("portal");
            var first = h.absolutePos(new BlockPos(5, 3, 5));
            for (var floor : BlockPos.betweenClosed(first.offset(-3, -1, -3), first.offset(12, -1, 3))) {
                level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
            }
            level.setBlockAndUpdate(first, Blocks.CHEST.defaultBlockState());
            PortalTravel.won(level, first);
            var active = BlockPos.of(state.getCompoundOrEmpty("portal").getLongOr("pos", 0));
            check(h, !active.equals(first) && level.getBlockState(first).is(Blocks.CHEST)
                    && level.getBlockState(active).is(OlympusBlocks.TIME_GATE.get()), "Blocked center not preserved");
            // Recreate the generated arch and narrow return gate of existing alpha worlds.
            for (int x = -2; x <= 2; x++) {
                boolean pillar = Math.abs(x) == 2;
                depths.setBlockAndUpdate(PortalTravel.EXIT.offset(x, 4, 0), pillar
                        ? Blocks.OCHRE_FROGLIGHT.defaultBlockState() : OlympusBlocks.BRONZE_PLATE.get().defaultBlockState());
                if (pillar) {
                    for (int y = 0; y < 4; y++) depths.setBlockAndUpdate(PortalTravel.EXIT.offset(x, y, 0),
                            OlympusBlocks.PRISON_STONE.get().defaultBlockState());
                }
            }
            for (int y = 0; y < 3; y++) depths.setBlockAndUpdate(PortalTravel.EXIT.above(y),
                    OlympusBlocks.TIME_GATE.get().defaultBlockState());
            traveler.setPos(Vec3.atBottomCenterOf(active));
            check(h, PortalTravel.travel(traveler) && traveler.level() == depths, "Failed outbound trip");
            check(h, depths.getBlockState(PortalTravel.EXIT.above(10)).is(OlympusBlocks.TIME_GATE.get())
                    && depths.getBlockState(PortalTravel.EXIT.east(2)).is(OlympusBlocks.TIME_GATE.get()),
                    "Legacy return arch did not upgrade");
            visitor.setPos(Vec3.atBottomCenterOf(active));
            check(h, PortalTravel.travel(visitor) && visitor.level() == depths, "Simultaneous trip without a seat");
            visitor.setPos(Vec3.atBottomCenterOf(PortalTravel.EXIT.east(2).above(8)));
            traveler.setPos(Vec3.atBottomCenterOf(PortalTravel.EXIT));
            check(h, !PortalTravel.travel(traveler), "Gate cooldown bypassed");
            PortalTravel.started(level);
            check(h, !state.contains("portal") && level.getBlockState(active).isAir(), "Old gate remained");
            visitor.setPortalCooldown(0);
            check(h, PortalTravel.travel(visitor) && visitor.level() == server.overworld(), "Return while gate closed");
            PortalTravel.aborted(level);
            check(h, level.getBlockState(active).is(OlympusBlocks.TIME_GATE.get()), "Abort lost old gate");
            PortalTravel.started(level);
            var next = first.east(7);
            for (var cell : BlockPos.betweenClosed(next.offset(-5, 0, -1), next.offset(5, 11, 1))) {
                level.setBlockAndUpdate(cell, Blocks.AIR.defaultBlockState());
            }
            PortalTravel.won(level, next);
            var savedGate = state.getCompoundOrEmpty("portal").copy();
            PortalTravel.started(level);
            savedGate.remove("rift");
            savedGate.putBoolean("large", false);
            state.put("portal", savedGate);
            for (int x = -5; x <= 5; x++) level.setBlockAndUpdate(next.east(x), Blocks.SHORT_GRASS.defaultBlockState());
            for (int y = 0; y < 3; y++) level.setBlockAndUpdate(next.above(y), OlympusBlocks.TIME_GATE.get().defaultBlockState());
            PortalTravel.maintain(server);
            check(h, state.getCompoundOrEmpty("portal").getBooleanOr("large", false)
                    && level.getBlockState(next.east(4)).isCollisionShapeFullBlock(level, next.east(4)),
                    "Gate missing solid pillars");
            visitor.setPortalCooldown(0);
            visitor.setPos(Vec3.atBottomCenterOf(next.east(2).above(8)));
            check(h, PortalTravel.travel(visitor) && visitor.level() == depths, "Upper edge of vortex inactive");
            check(h, level.getBlockState(active).isAir() && level.getBlockState(next).is(OlympusBlocks.TIME_GATE.get()),
                    "Relocation left duplicate gates");
            traveler.setPortalCooldown(0);
            check(h, PortalTravel.travel(traveler), "Gate rejected return trip");
            check(h, traveler.level() == level, "Return dimension");
            check(h, next.closerToCenterThan(traveler.position(), 3), "Return location " + traveler.position());
            level.setBlockAndUpdate(next.east(4), Blocks.CHEST.defaultBlockState());
            PortalTravel.started(level);
            check(h, level.getBlockState(next.east(4)).is(Blocks.CHEST) && level.getBlockState(next.above(10)).isAir(),
                    "Gate cleanup damaged replacement or left crown");

            // High above the fixture there is no ambient terrain hiding a failed search.
            var sky = first.above(80);
            var ridge = sky.east(13);
            for (var base : List.of(ridge, sky.west(17))) {
                for (var floor : BlockPos.betweenClosed(base.offset(-1, -1, -1), base.offset(1, -1, 1))) {
                    level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
                }
            }
            level.setBlockAndUpdate(sky, Blocks.CHEST.defaultBlockState());
            PortalTravel.won(level, sky);
            check(h, state.getCompoundOrEmpty("portal").getLongOr("pos", 0) == ridge.asLong()
                    && level.getBlockState(sky).is(Blocks.CHEST) && !state.contains("pendingPortal"),
                    "Missed nearest safe landing beyond eight blocks");
            PortalTravel.started(level);
            for (var base : List.of(ridge, sky.west(17))) {
                for (var floor : BlockPos.betweenClosed(base.offset(-1, -1, -1), base.offset(1, -1, 1))) {
                    level.setBlockAndUpdate(floor, Blocks.AIR.defaultBlockState());
                }
            }
            PortalTravel.won(level, sky);
            var floating = state.getCompoundOrEmpty("portal");
            var landing = BlockPos.of(floating.getLongOr("pos", 0));
            check(h, floating.getBooleanOr("platform", false) && landing.distSqr(sky) <= 4
                    && level.getBlockState(sky).is(Blocks.CHEST)
                    && level.getBlockState(landing).is(OlympusBlocks.TIME_GATE.get())
                    && level.getBlockState(landing.below()).isCollisionShapeFullBlock(level, landing.below())
                    && PortalTravel.find(level, landing, false) != null, "Missing emergency gate or return space");
            PortalTravel.maintain(server);
            check(h, floating.equals(state.getCompoundOrEmpty("portal")), "Emergency gate moved during maintenance");
            PortalTravel.started(level);
            check(h, level.isEmptyBlock(landing) && level.isEmptyBlock(landing.below())
                    && level.getBlockState(sky).is(Blocks.CHEST), "Emergency platform leaked or erased protected block");
            level.setBlockAndUpdate(sky, Blocks.AIR.defaultBlockState());
        } finally {
            visitor.discard();
            traveler.discard();
            for (var key : List.copyOf(state.keySet())) state.remove(key);
            state.merge(before);
        }
        h.succeed();
    }

    private static void soulTribute(GameTestHelper h, FakePlayer p, net.minecraft.nbt.CompoundTag seat) {
        var world = p.level();
        var area = new net.minecraft.world.phys.AABB(-14, 94, 146, 14, 103, 200);
        for (int z = 198; z <= 332; z++) {
            var point = SoulRoad.point(z);
            world.getChunkAt(point);
            check(h, world.getBlockState(point.below()).isSolid() && world.isEmptyBlock(point.above()),
                    "Broken soul road at " + point);
        }
        check(h, world.getBlockState(SoulRoad.GATE.south(2).below()).is(Blocks.LODESTONE), "Gate return");
        for (int x : new int[]{-1, 0}) {
            for (int z = 9; z <= 12; z++) world.getChunk(x, z);
        }
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.setPermanentlyInvulnerable(false); // NeoForge fake players otherwise cannot be targeted.
        p.setPos(-5.5, 96, 190.5);
        RegionTrials.tick(p, God.HADES, seat);
        var prisoners = world.getEntitiesOfClass(net.minecraft.world.entity.npc.villager.Villager.class, area);
        check(h, prisoners.size() == 3 && prisoners.stream().allMatch(v -> v.getZ() > 193 && !v.shouldBeSaved()),
                "Three real prisoners behind bars");
        var first = prisoners.stream().filter(v -> v.getX() < -3).findFirst().orElseThrow();
        RegionTrials.touch(p, RegionTrials.CELLS.getFirst());
        check(h, first.getZ() > 198 && Pantheon.step(seat) == 15, "Unlock alone must not count");
        first.hurtServer(world, world.damageSources().generic(), 1);
        RegionTrials.tick(p, God.HADES, seat);
        check(h, first.isRemoved() && world.getEntitiesOfClass(net.minecraft.world.entity.npc.villager.Villager.class,
                area, v -> v.getX() < -3 && v.getZ() > 193).size() == 1, "Injured prisoner returned to cell");

        for (int i = 0; i < 3; i++) {
            var cell = RegionTrials.CELLS.get(i);
            p.setPos(Vec3.atCenterOf(cell).add(0, -0.5, -2));
            RegionTrials.tick(p, God.HADES, seat);
            var inCell = world.getEntitiesOfClass(net.minecraft.world.entity.npc.villager.Villager.class, area,
                    v -> v.getBlockX() == cell.getX() && v.getZ() > 193);
            check(h, inCell.size() == 1, "Cell " + i + " missing before release");
            var walker = inCell.getFirst();
            RegionTrials.touch(p, cell);
            check(h, walker.getZ() > 198, "Cell " + i + " did not open");
            // The test has no chunk tickets from a real player. Observe both flanks at spawn,
            // including entities in chunks not yet visible to level entity queries.
            var attackers = new java.util.ArrayList<Mob>();
            Consumer<net.neoforged.neoforge.event.entity.EntityJoinLevelEvent> observe = event -> {
                if (event.getLevel() == world && event.getEntity() instanceof Mob mob
                        && (mob.getTarget() == p || mob.getTarget() == walker)) attackers.add(mob);
            };
            var bus = net.neoforged.neoforge.common.NeoForge.EVENT_BUS;
            bus.addListener(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent.class, observe);
            try {
                p.setPos(cell.getX() + 0.5, 96, 204.5);
                for (int tick = 0; tick < 45; tick++) {
                    RegionTrials.tick(p, God.HADES, seat);
                    walker.tick();
                }
                check(h, walker.getZ() > 200 && seat.getIntOr("progress", 0) == i, "Southbound walk");
                if (i == 0) {
                    // Let vanilla pathfinding negotiate every stair and turn. Only combat is accelerated.
                    for (int tick = 0; tick < 2200 && walker.isAlive() && walker.getZ() < 325; tick++) {
                        int z = walker.getBlockZ() + 5;
                        p.setPos(Vec3.atBottomCenterOf(SoulRoad.point(z)));
                        RegionTrials.tick(p, God.HADES, seat);
                        walker.tick();
                        for (var enemy : attackers) if (enemy.isAlive()) enemy.setHealth(0);
                    }
                    check(h, walker.isAlive() && walker.getZ() >= 325, "Soul could not traverse road at " + walker.position());
                } else for (int stage = 0; stage < SoulRoad.BATTLES; stage++) {
                    var point = SoulRoad.point(SoulRoad.arena(stage) - 5);
                    walker.setPos(Vec3.atBottomCenterOf(point));
                    p.setPos(Vec3.atBottomCenterOf(point.south(2)));
                    for (int tick = 0; tick < 48; tick++) RegionTrials.tick(p, God.HADES, seat);
                    check(h, attackers.size() == (stage + 1) * OlympusConfig.INSTANCE.escortWaveSize.get(),
                            "Ambush " + stage + " at " + point + " got " + attackers.size());
                    check(h, walker.getNavigation().isDone(), "Soul must wait during battle");
                    for (var enemy : attackers) enemy.setHealth(0);
                }
            } finally {
                bus.unregister(observe);
            }
            double healthFactor = 1 + i * OlympusConfig.INSTANCE.soulHealthPercent.get() / 100.0;
            double damageFactor = 1 + i * OlympusConfig.INSTANCE.soulDamagePercent.get() / 100.0;
            check(h, attackers.size() == SoulRoad.BATTLES * OlympusConfig.INSTANCE.escortWaveSize.get()
                    && attackers.stream().anyMatch(m -> m.getType() == EntityTypes.WITHER_SKELETON
                            && Math.abs(m.getMaxHealth() - 52 * healthFactor) < 0.01)
                    && attackers.stream().anyMatch(m -> m.getType() == EntityTypes.ZOMBIE
                            && Math.abs(m.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)
                            - 3 * damageFactor) < 0.01)
                    && attackers.stream().anyMatch(m -> m.getType() == EntityTypes.ZOMBIE && m.getTarget() == p)
                    && attackers.stream().anyMatch(m -> m.getType() == EntityTypes.SKELETON && m.getMainHandItem().is(Items.BOW))
                    && attackers.stream().anyMatch(m -> m.getType() == EntityTypes.HUSK && m.getTarget() == walker)
                    && attackers.stream().anyMatch(m -> m.getType() == EntityTypes.STRAY), "Missing undead ambush " + attackers);
            walker.setPos(0.5, 96, 156.5);
            p.setPos(0.5, 96, 155.5);
            RegionTrials.tick(p, God.HADES, seat);
            check(h, seat.contains("soul") && !walker.isRemoved(), "Northern refuge still counts");
            walker.setPos(Vec3.atBottomCenterOf(SoulRoad.GATE));
            p.setPos(Vec3.atBottomCenterOf(SoulRoad.GATE.north()));
            RegionTrials.tick(p, God.HADES, seat);
            check(h, walker.isRemoved(), "Gate did not claim soul");
            attackers.forEach(Mob::discard);
            if (i < 2) {
                check(h, Pantheon.step(seat) == 16 && seat.getIntOr("progress", 0) == i + 1, "Soul not counted");
                RegionTrials.reset(p, God.HADES, seat);
                p.setPos(Vec3.atCenterOf(cell).add(0, 0, -1));
                RegionTrials.touch(p, cell);
                check(h, seat.getIntOr("progress", 0) == i + 1 && !seat.contains("soul"), "Duplicate soul");
            }
        }
        p.setPermanentlyInvulnerable(true);
        check(h, Pantheon.step(seat) == 17, "Three souls claimed");
    }

    private static void soulReturn(GameTestHelper h, FakePlayer p, net.minecraft.nbt.CompoundTag seat) {
        var world = p.level();
        p.setPermanentlyInvulnerable(false);
        var hunters = new java.util.ArrayList<Mob>();
        Consumer<net.neoforged.neoforge.event.entity.EntityJoinLevelEvent> observe = event -> {
            if (event.getLevel() == world && event.getEntity() instanceof Mob mob && mob.getTarget() == p) hunters.add(mob);
        };
        var bus = net.neoforged.neoforge.common.NeoForge.EVENT_BUS;
        bus.addListener(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent.class, observe);
        try {
            p.setPos(Vec3.atBottomCenterOf(SoulRoad.START.north()));
            RegionTrials.tick(p, God.HADES, seat);
            check(h, Pantheon.step(seat) == 17 && !seat.contains("soulReturn"), "Missing souls counted");
            p.setPos(Vec3.atBottomCenterOf(SoulRoad.GATE));
            RegionTrials.touch(p, SoulRoad.LANTERN);
            check(h, seat.getIntOr("soulReturn", -1) == 0, "No lantern pickup");
            RegionTrials.reset(p, God.HADES, seat);
            check(h, !seat.contains("soulReturn") && seat.getIntOr("rescued", 0) == 7, "Death lost deliveries");
            RegionTrials.touch(p, SoulRoad.LANTERN);
            RegionTrials.touch(p, SoulRoad.GATE.south(2).below());
            p.setPos(Vec3.atBottomCenterOf(SoulRoad.START.north()));
            RegionTrials.tick(p, God.HADES, seat);
            check(h, Pantheon.step(seat) == 17, "Shortcut bypassed ascent");
            for (int i = 0; i < SoulRoad.BATTLES; i++) {
                var point = SoulRoad.point(SoulRoad.arena(SoulRoad.BATTLES - i - 1));
                p.setPos(Vec3.atBottomCenterOf(point));
                for (int j = 0; j < 25; j++) RegionTrials.tick(p, God.HADES, seat);
                check(h, seat.getIntOr("soulReturn", -1) == i + 1
                        && hunters.size() == (i + 1) * OlympusConfig.INSTANCE.escortWaveSize.get(), "Uphill ambush " + i);
            }
            double health = 52 * (1 + 3 * OlympusConfig.INSTANCE.soulHealthPercent.get() / 100.0);
            check(h, hunters.stream().anyMatch(m -> m.hasCustomName() && Math.abs(m.getMaxHealth() - health) < 0.01),
                    "Final Soul Thief did not scale");
            p.setPos(Vec3.atBottomCenterOf(SoulRoad.START.north()));
            RegionTrials.tick(p, God.HADES, seat);
            check(h, hunters.stream().allMatch(Mob::isRemoved) && !seat.contains("soulReturn")
                    && !seat.contains("rescued") && !seat.contains("army"), "Return cleanup");
        } finally {
            bus.unregister(observe);
            p.setPermanentlyInvulnerable(true);
        }
    }

    private static void outpostRaid(GameTestHelper h, FakePlayer p, net.minecraft.nbt.CompoundTag seat) {
        var world = p.level();
        var start = RegionTrials.start(God.ARES);
        p.setPermanentlyInvulnerable(false);
        var gate = new BlockPos(-185, 96, 7);
        var villagers = new java.util.ArrayList<Mob>();
        var attackers = new java.util.ArrayList<Mob>();
        Consumer<net.neoforged.neoforge.event.entity.EntityJoinLevelEvent> observe = event -> {
            if (event.getLevel() != world || !(event.getEntity() instanceof Mob mob)) return;
            if (mob instanceof net.minecraft.world.entity.npc.villager.Villager) villagers.add(mob);
            else if (mob.getTarget() == p || villagers.contains(mob.getTarget())) attackers.add(mob);
        };
        var bus = net.neoforged.neoforge.common.NeoForge.EVENT_BUS;
        bus.addListener(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent.class, observe);
        try {
            for (int x = -13; x <= -11; x++) for (int z = -1; z <= 1; z++) world.getChunk(x, z);
            RegionTrials.touch(p, start);
            RegionTrials.touch(p, start);
            check(h, villagers.size() == 3 && villagers.stream().noneMatch(Mob::shouldBeSaved), "Outpost occupants");
            p.setPos(-185, 96, 5);
            RegionTrials.touch(p, gate.east());
            check(h, world.getBlockState(gate).is(OlympusBlocks.BARRICADE.get()), "First barricade");
            villagers.getFirst().setHealth(0);
            RegionTrials.tick(p, God.ARES, seat);
            check(h, villagers.stream().allMatch(Mob::isRemoved) && world.isEmptyBlock(gate)
                    && Pantheon.step(seat) == 15, "Casualty must reset the raid");
            villagers.clear();
            p.setPos(Vec3.atCenterOf(start).add(0, 0, 1));
            RegionTrials.touch(p, start);
            p.setPos(-185, 96, 5);
            RegionTrials.touch(p, gate.west());
            RegionTrials.touch(p, gate.east());
            check(h, world.getBlockState(gate.above()).is(OlympusBlocks.BARRICADE.get()), "Second course");
            var cfg = OlympusConfig.INSTANCE;
            for (int wave = 0; wave < 5; wave++) {
                int delay = wave == 0 ? cfg.raidBuildSeconds.get() : cfg.raidRepairSeconds.get();
                for (int i = 0; i < delay * 20; i++) RegionTrials.tick(p, God.ARES, seat);
                check(h, Pantheon.step(seat) == 15 && attackers.size() == 4 + wave * 2
                        && attackers.stream().noneMatch(Mob::shouldBeSaved), "Wrong attackers in wave " + wave + ": " + attackers.size());
                if (wave == 0) {
                    p.setPos(-180, 96, 6);
                    attackers.getFirst().setPos(-184.5, 96, 6.5);
                    for (int tick = 0; tick < cfg.raidWallHits.get() * 22; tick++) RegionTrials.tick(p, God.ARES, seat);
                    check(h, world.isEmptyBlock(gate.above()) && !world.isEmptyBlock(gate), "Breach one layer");
                }
                if (wave == 4) check(h, attackers.stream().anyMatch(m -> m.hasCustomName() && m.getMaxHealth() == 48), "Captain missing");
                attackers.forEach(m -> m.setHealth(0));
                RegionTrials.tick(p, God.ARES, seat);
                attackers.forEach(Mob::discard);
                attackers.clear();
            }
            check(h, villagers.size() == 3 && villagers.stream().allMatch(Mob::isRemoved) && world.isEmptyBlock(gate), "Outpost cleanup");
        } finally {
            bus.unregister(observe);
            p.setPermanentlyInvulnerable(true);
        }
    }

    private static void regionalTrials(GameTestHelper h) {
        var world = h.getLevel().getServer().getLevel(TartarosWorld.KEY);
        var p = new FakePlayer(world, new GameProfile(UUID.randomUUID(), "Pilgrim"));
        var data = Pantheon.of(p);
        boolean won = data.defeated();
        try {
            for (God god : List.of(God.POSEIDON, God.HADES, God.ARES)) {
                check(h, data.claim(god, p.getUUID(), "Pilgrim"), "Occupied seat");
                var seat = data.seat(god);
                seat.putInt("step", 15);
                data.afterHours().putBoolean("kronosDefeated", false);
                var start = RegionTrials.start(god);
                p.setPos(Vec3.atCenterOf(start).add(0, 0, 1));
                RegionTrials.touch(p, start);
                check(h, !seat.contains("attempt") && Pantheon.step(seat) == 15, "Skipped Kronos");
                data.afterHours().putBoolean("kronosDefeated", true);
                if (god == God.POSEIDON) {
                    RegionTrials.touch(p, start);
                    check(h, Pantheon.step(seat) == 16, "Anchor");
                    p.setPos(197.5, 102, 0.5);
                    RegionTrials.tick(p, god, seat);
                    check(h, Pantheon.step(seat) == 16, "Skipped first wreck");
                    p.setPos(190.5, 99, 0.5);
                    RegionTrials.tick(p, god, seat);
                    check(h, seat.getIntOr("progress", 0) == 1, "First wreck");
                    seat.putLong("attempt", world.getGameTime() - 1);
                    RegionTrials.tick(p, god, seat);
                    check(h, seat.getIntOr("progress", 0) == 0, "Expired tide");
                    p.setPos(Vec3.atCenterOf(start).add(0, 0, 1));
                    RegionTrials.touch(p, start);
                    p.setPos(190.5, 99, 0.5);
                    RegionTrials.tick(p, god, seat);
                    p.setPos(197.5, 102, 0.5);
                    RegionTrials.tick(p, god, seat);
                    var gates = dev.xylonity.olympus.common.tartaros.TideCourse.HATCHES;
                    check(h, Pantheon.step(seat) == 16 && gates.size() == 9, "Old course ended the trial");
                    p.setPos(201, 105, 0);
                    RegionTrials.touch(p, new BlockPos(202, 105, 0));
                    check(h, Pantheon.step(seat) == 16, "Legacy bell shortcut");
                    p.setPos(209.5, 102, 0.5);
                    var hunters = new java.util.ArrayList<net.minecraft.world.entity.monster.ElderGuardian>();
                    var shots = new java.util.ArrayList<net.minecraft.world.entity.projectile.arrow.ThrownTrident>();
                    Consumer<net.neoforged.neoforge.event.entity.EntityJoinLevelEvent> observe = event -> {
                        if (event.getLevel() == world && event.getEntity() instanceof net.minecraft.world.entity.monster.ElderGuardian hunter) hunters.add(hunter);
                        if (event.getLevel() == world && event.getEntity() instanceof net.minecraft.world.entity.projectile.arrow.ThrownTrident shot) shots.add(shot);
                    };
                    var bus = net.neoforged.neoforge.common.NeoForge.EVENT_BUS;
                    bus.addListener(observe);
                    try {
                        for (int tick = 0; tick < 9; tick++) RegionTrials.tick(p, god, seat);
                        check(h, shots.isEmpty(), "Fired before the warning ended");
                        check(h, hunters.size() == 1 && !hunters.getFirst().shouldBeSaved()
                                && hunters.getFirst().getX() == 206.5, "Head start before the guardian moves");
                        RegionTrials.tick(p, god, seat);
                        check(h, shots.size() == 1 && !shots.getFirst().shouldBeSaved()
                                && shots.getFirst().getDeltaMovement().z > 0, "North trident");
                        for (int tick = 0; tick < 36; tick++) RegionTrials.tick(p, god, seat);
                        check(h, shots.size() == 2 && shots.getLast().getDeltaMovement().z < 0, "South trident");
                    } finally {
                        bus.unregister(observe);
                    }
                    check(h, hunters.getFirst().getX() > 206.5, "The guardian must pursue");
                    for (int tick = 0; tick < 25; tick++) RegionTrials.tick(p, god, seat);
                    check(h, hunters.getFirst().isRemoved() && !seat.contains("attempt")
                            && seat.getIntOr("progress", -1) == 0 && shots.stream().allMatch(shot -> shot.isRemoved()),
                            "Overtaken swimmer must restart without lingering attacks");
                    p.setPos(Vec3.atCenterOf(start).add(0, 0, 1));
                    RegionTrials.touch(p, start);
                    for (int i = 0; i < 2; i++) {
                        p.setPos(Vec3.atCenterOf(gates.get(i)));
                        RegionTrials.tick(p, god, seat);
                    }
                    p.setPos(215.5, 101, 0.5);
                    RegionTrials.tick(p, god, seat);
                    check(h, seat.getIntOr("progress", 0) == 2, "Missed offset hatch");
                    for (int i = 2; i < gates.size(); i++) {
                        var opening = gates.get(i);
                        check(h, world.getBlockState(opening).is(Blocks.WATER)
                                && world.getBlockState(opening.offset(0, 0, 2)).is(Blocks.SEA_LANTERN), "Unlit opening " + i);
                        p.setPos(Vec3.atCenterOf(opening));
                        RegionTrials.tick(p, god, seat);
                    }
                    check(h, Pantheon.step(seat) == 17, "Final wreck");
                    seat.putLong("attempt", world.getGameTime() - 1);
                    RegionTrials.tick(p, god, seat);
                    check(h, shots.stream().allMatch(shot -> shot.isRemoved()), "Stray trident after timeout");
                    check(h, !seat.contains("attempt"), "Standing in the hatch renewed the tide");
                    p.setPos(293, 106, 0);
                    RegionTrials.tick(p, god, seat);
                    RegionTrials.touch(p, RegionTrials.BELL);
                    check(h, Pantheon.step(seat) == 17, "Bell outside tide");
                    p.setPos(Vec3.atCenterOf(gates.getLast()));
                    RegionTrials.tick(p, god, seat);
                    p.setPos(286, 103, 0);
                    for (int tick = 0; tick < 140; tick++) RegionTrials.tick(p, god, seat);
                    check(h, Pantheon.step(seat) == 17 && !seat.contains("attempt"), "Caught before the bell keeps checkpoint");
                    p.setPos(Vec3.atCenterOf(gates.getLast()));
                    RegionTrials.tick(p, god, seat);
                    p.setPos(293, 106, 0);
                    RegionTrials.tick(p, god, seat);
                    RegionTrials.touch(p, RegionTrials.BELL);
                } else if (god == God.HADES) {
                    soulTribute(h, p, seat);
                    soulReturn(h, p, seat);
                } else {
                    world.getChunk(-13, 0);
                    world.getChunk(-13, -1);
                    RegionTrials.touch(p, RegionTrials.FLAG);
                    check(h, Pantheon.step(seat) == 15, "Skipped battle");
                    outpostRaid(h, p, seat);
                    p.setPos(-184, 96, 0);
                    check(h, Pantheon.step(seat) == 16, "Five waves held");
                    RegionTrials.touch(p, RegionTrials.FLAG);
                    p.setPos(-192, 96, 0);
                    p.setYRot(90);
                    seat.putLong("attempt", world.getGameTime());
                    RegionTrials.tick(p, god, seat);
                    check(h, Pantheon.step(seat) == 16, "Unblocked thrust");
                    dev.xylonity.olympus.common.ascent.Relics.issue(p, god, 1);
                    p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, p.getInventory().removeItemNoUpdate(0));
                    p.startUsingItem(net.minecraft.world.InteractionHand.OFF_HAND);
                    for (int j = 0; j < 7; j++) p.doTick();
                    p.setPos(-192, 96, 0);
                    p.setYRot(90);
                    seat.putLong("attempt", world.getGameTime());
                    RegionTrials.tick(p, god, seat);
                    check(h, Pantheon.step(seat) == 17, "Shield counter");
                    p.stopUsingItem();
                    var leader = world.getEntity(seat.getIntOr("leader", -1));
                    check(h, leader != null, "Missing leader " + seat);
                    p.setPos(leader.position().add(1, 0, 0));
                    RegionTrials.strike(p, leader);
                    check(h, !seat.contains("hold"), "Bare hand counter");
                    dev.xylonity.olympus.common.ascent.Relics.issue(p, god, 0);
                    RegionTrials.strike(p, leader);
                    check(h, seat.contains("hold") && Pantheon.step(seat) == 17, "Hold started");
                    var hoplite = world.getEntity(seat.getIntOr("raider0", -1));
                    check(h, leader.isRemoved() && hoplite != null, "Counter wave");
                    seat.putLong("hold", world.getGameTime());
                    p.setPos(-184, 96, 0);
                    RegionTrials.tick(p, god, seat);
                    check(h, hoplite.isRemoved(), "Lingering hoplite");
                }
                check(h, Pantheon.step(seat) == 18 && seat.getBooleanOr("issued6", false), "Missing boots " + god);
                RegionTrials.touch(p, start);
                check(h, Pantheon.step(seat) == 18 && !seat.contains("attempt"), "Repeated VI counted");
                p.getInventory().clearContent();
                data.release(god);
            }
        } finally {
            var god = data.god(p.getUUID());
            if (god != null) data.release(god);
            data.afterHours().putBoolean("kronosDefeated", won);
            p.discard();
        }
        h.succeed();
    }

    private static void zeusChains(GameTestHelper h) {
        var world = h.getLevel().getServer().getLevel(TartarosWorld.KEY);
        var owner = new FakePlayer(world, new GameProfile(UUID.randomUUID(), "Storm"));
        var helper = new FakePlayer(world, new GameProfile(UUID.randomUUID(), "Friend"));
        var data = Pantheon.of(owner);
        boolean won = data.defeated();
        try {
            check(h, data.claim(God.ZEUS, owner.getUUID(), "Storm"), "Seat occupied");
            var seat = data.seat(God.ZEUS);
            seat.putInt("step", 15);
            data.afterHours().putBoolean("kronosDefeated", true);
            var outside = new FakePlayer(h.getLevel(), owner.getGameProfile());
            outside.setPos(0.5, 96, -184);
            ZeusTrial.scan(outside);
            ZeusTrial.hit(outside, ZeusTrial.A);
            check(h, !seat.contains("stormUntil") && Pantheon.step(seat) == 15, "Overworld scan");
            outside.discard();
            var anchor = ZeusTrial.anchor(world);
            owner.setPos(Vec3.atCenterOf(anchor).add(0, 0, 1));
            helper.setPos(owner.position());
            owner.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
            ZeusTrial.scan(owner);
            check(h, !seat.contains("stormUntil"), "Spectator activated anchor");
            owner.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            ZeusTrial.hit(owner, ZeusTrial.A);
            ZeusTrial.touch(owner, anchor);
            check(h, Pantheon.step(seat) == 15, "Skipped Eagle Eye");
            ZeusTrial.scan(owner);
            seat.putLong("stormUntil", world.getGameTime() - 1);
            ZeusTrial.touch(owner, anchor);
            check(h, Pantheon.step(seat) == 15, "Expired Eagle Eye counted");
            ZeusTrial.scan(owner);
            ZeusTrial.touch(owner, ZeusTrial.ANCHORS.stream().filter(p -> !p.equals(anchor)).findFirst().orElseThrow());
            check(h, Pantheon.step(seat) == 15, "Uncharged anchor");
            ZeusTrial.touch(owner, anchor);
            check(h, Pantheon.step(seat) == 16, "Anchor ignored");
            var reconnected = new FakePlayer(world, owner.getGameProfile());
            reconnected.setPos(owner.position());
            ZeusTrial.hit(reconnected, ZeusTrial.A);
            check(h, seat.getIntOr("progress", 0) == 1, "New session lost anchor");
            ZeusTrial.hit(reconnected, ZeusTrial.C);
            reconnected.discard();
            ZeusTrial.hit(helper, ZeusTrial.A);
            check(h, seat.getIntOr("progress", 0) == 0, "Helper stole progress");
            ZeusTrial.hit(owner, ZeusTrial.A);
            ZeusTrial.hit(owner, ZeusTrial.C);
            check(h, Pantheon.step(seat) == 16 && seat.getIntOr("progress", 0) == 0, "Wrong sequence");
            owner.setPos(0.5, 96, -186.5);
            Relics.issue(owner, God.ZEUS, 2);
            var thunderbolt = owner.getInventory().getNonEquipmentItems().stream()
                    .filter(item -> item.is(OlympusItems.THUNDERBOLT.get())).findFirst().orElseThrow();
            java.util.function.Consumer<BlockPos> shoot = target -> {
                var shot = new dev.xylonity.olympus.common.entity.projectile.ThunderboltEntity(world, owner, thunderbolt.copy());
                var aim = Vec3.atCenterOf(target).subtract(shot.position());
                shot.setDeltaMovement(aim.add(0, aim.lengthSqr() * 0.0026, 0).normalize().scale(2.5));
                for (int tick = 0; tick < 15 && !shot.isRemoved(); tick++) shot.tick();
                check(h, shot.isRemoved(), "Missed " + target);
            };
            shoot.accept(ZeusTrial.A);
            var codec = Pantheon.TYPE.codecFactory().create(world);
            var ops = net.minecraft.nbt.NbtOps.INSTANCE;
            var saved = codec.parse(ops, codec.encodeStart(ops, data).getOrThrow()).getOrThrow();
            check(h, saved.seat(God.ZEUS).getIntOr("progress", 0) == 1, "Reload lost A");
            shoot.accept(ZeusTrial.B);
            shoot.accept(ZeusTrial.C);
            check(h, Pantheon.step(seat) == 17, "C did not charge tower");
            seat.putLong("stormUntil", world.getGameTime() - 1);
            ZeusTrial.hit(owner, ZeusTrial.TIP);
            check(h, !seat.contains("stormArrival"), "Expired charge");
            ZeusTrial.hit(owner, ZeusTrial.C);
            shoot.accept(ZeusTrial.TIP);
            check(h, seat.contains("stormArrival") && Pantheon.step(seat) == 17, "Instant completion");
            var inv = owner.getInventory();
            for (int i = 0; i < 36; i++) inv.setItem(i, new ItemStack(Items.STONE, 64));
            seat.putLong("stormArrival", world.getGameTime());
            ZeusTrial.tick(owner, seat);
            check(h, Pantheon.step(seat) == 18 && seat.contains("pending6"), "No pending boots");
            var pending = codec.parse(ops, codec.encodeStart(ops, data).getOrThrow()).getOrThrow();
            check(h, pending.seat(God.ZEUS).getStringOr("pending6", "").equals(seat.getStringOr("assignment", "") + "/6"),
                    "Pending reward lost its owner on save");
            inv.setItem(1, ItemStack.EMPTY);
            ChapterRewards.deliver(owner);
            inv.setItem(2, ItemStack.EMPTY);
            ZeusTrial.hit(owner, ZeusTrial.TIP);
            ChapterRewards.deliver(owner);
            check(h, inv.getItem(1).is(OlympusItems.ZEUS_BOOTS.get()) && inv.getItem(2).isEmpty()
                    && seat.getBooleanOr("issued6", false), "Boot delivery");
            var boots = inv.getItem(1);
            check(h, boots.getMaxDamage() == 505, "Incorrect durability");
            owner.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, boots);
            inv.setItem(1, ItemStack.EMPTY);
            helper.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, boots.copy());
            dev.xylonity.olympus.common.ascent.DivineArmor.update(owner);
            dev.xylonity.olympus.common.ascent.DivineArmor.update(helper);
            check(h, owner.getArmorValue() == 3 && helper.getArmorValue() == 0, "Owner-only armor");
            owner.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, ItemStack.EMPTY);
            dev.xylonity.olympus.common.ascent.DivineArmor.update(owner);
            check(h, owner.getArmorValue() == 0, "Armor lingered after removal");
            owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LODESTONE));
            check(h, adminCommand(owner, "recall 5") == 1, "Boot recall failed");
            owner.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, boots);
            dev.xylonity.olympus.common.ascent.DivineArmor.update(owner);
            check(h, owner.getArmorValue() == 0, "Recalled seal still grants armor");
        } finally {
            data.afterHours().putBoolean("kronosDefeated", won);
            data.release(God.ZEUS);
            owner.discard();
            helper.discard();
        }
        h.succeed();
    }

    private static void armorRespawn(GameTestHelper h) {
        var owner = player(h);
        var other = player(h);
        var data = Pantheon.of(owner);
        check(h, data.claim(God.ZEUS, owner.getUUID(), "Armorer"), "Armor respawn seat");
        try {
            var seat = data.seat(God.ZEUS);
            seat.putInt("step", 18);
            seat.putString("pending6", seat.getStringOr("assignment", "") + "/6");
            dev.xylonity.olympus.common.ascent.ChapterRewards.deliver(owner);
            var boots = owner.getInventory().getItem(0);
            check(h, boots.is(God.ZEUS.armor(6)), "Missing sealed boots");
            owner.getInventory().setItem(0, ItemStack.EMPTY);
            owner.setItemSlot(God.ZEUS.armor(6).type.getSlot(), boots);
            for (int i = 7; i <= 9; i++) {
                var armor = God.ARES.armor(i);
                owner.setItemSlot(armor.type.getSlot(), new ItemStack(armor));
            }
            owner.doTick();
            var chest = God.ARES.armor(8);
            var equipped = owner.getItemBySlot(chest.type.getSlot()).copy();
            check(h, chest.belongsTo(owner, equipped) && !chest.belongsTo(other, equipped)
                    && !God.ZEUS.armor(6).belongsTo(other, boots), "Armor ownership");
            other.setItemSlot(chest.type.getSlot(), equipped.copy());
            other.doTick();
            check(h, other.getArmorValue() == 0, "Borrowed armor granted protection");
            owner.getInventory().add(new ItemStack(God.HADES.armor(8)));
            owner.getInventory().add(new ItemStack(Items.STONE));
            var source = owner.damageSources().generic();
            OlympusServerEvents.rememberWornArmor(new net.neoforged.neoforge.event.entity.living.LivingDeathEvent(owner, source));
            owner.captureDrops(new java.util.ArrayList<>());
            owner.getInventory().dropAll();
            var drops = owner.captureDrops(null);
            OlympusServerEvents.onPlayerDrops(new net.neoforged.neoforge.event.entity.living.LivingDropsEvent(owner, source, drops, false));
            check(h, drops.size() == 1 && drops.iterator().next().getItem().is(Items.STONE), "Incorrect armor death drops");
            var revived = new FakePlayer(h.getLevel(), owner.getGameProfile());
            var clone = new net.neoforged.neoforge.event.entity.player.PlayerEvent.Clone(revived, owner, true);
            OlympusServerEvents.onPlayerClone(clone);
            OlympusServerEvents.onPlayerClone(clone);
            revived.doTick();
            check(h, revived.getArmorValue() == 20 && ItemStack.matches(equipped, revived.getItemBySlot(chest.type.getSlot()))
                    && ItemStack.matches(boots, revived.getItemBySlot(God.ZEUS.armor(6).type.getSlot())), "Equipped armor after death");
            check(h, revived.getInventory().getItem(0).is(God.HADES.armor(8))
                    && revived.getInventory().getFreeSlot() == 1, "Spare armor or duplicate on respawn");
        } finally {
            data.release(God.ZEUS);
            owner.discard();
            other.discard();
        }
        h.succeed();
    }

    private static void divineArmor(GameTestHelper h) {
        var owner = player(h);
        var data = Pantheon.of(owner);
        var inv = owner.getInventory();
        var unique = new java.util.HashSet<net.minecraft.world.item.Item>();
        for (var god : God.values()) {
            inv.clearContent();
            for (int chapter = 6; chapter <= 9; chapter++) {
                var piece = god.armor(chapter);
                owner.setItemSlot(piece.type.getSlot(), new ItemStack(piece));
                owner.doTick();
                check(h, owner.getArmorValue() == switch (chapter) {
                    case 6 -> 3;
                    case 7 -> 9;
                    case 8 -> 17;
                    default -> 20;
                }, "Unsealed armor " + piece);
            }
            near(h, owner.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR_TOUGHNESS), 14, "Unsealed toughness");
            near(h, owner.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE), .4, "Unsealed knockback");
            inv.clearContent();
            owner.doTick();
            check(h, owner.getArmorValue() == 0, "Unsealed armor lingered");
            check(h, data.claim(god, owner.getUUID(), "Armorer"), "Armor seat " + god);
            try {
                var seat = data.seat(god);
                inv.clearContent();
                while (inv.getFreeSlot() >= 0) inv.setItem(inv.getFreeSlot(), new ItemStack(Items.STONE, 64));
                for (int chapter = 6; chapter <= 9; chapter++) {
                    seat.putInt("step", 3 * chapter);
                    var piece = god.armor(chapter);
                    var testStack = new ItemStack(piece);
                    testStack.hurtAndBreak(5000, owner, piece.type.getSlot());
                    check(h, testStack.is(net.minecraft.tags.TagKey.create(Registries.ITEM, Olympus.of("keep_on_death")))
                            && !testStack.isDamageableItem() && testStack.has(DataComponents.UNBREAKABLE)
                            && testStack.getDamageValue() == 0, "Death protection and durability " + piece);
                    check(h, unique.add(piece) && piece.god.equals(god.id()), "Unique armor " + piece);
                    var id = seat.getStringOr("assignment", "") + "/" + chapter;
                    seat.putString("pending" + chapter, id);
                    dev.xylonity.olympus.common.ascent.ChapterRewards.deliver(owner);
                    check(h, seat.contains("pending" + chapter), "Lost pending armor");
                    inv.setItem(1, ItemStack.EMPTY);
                    dev.xylonity.olympus.common.ascent.ChapterRewards.deliver(owner);
                    var stack = inv.getItem(1);
                    check(h, stack.is(piece) && stack.getMaxDamage() == Math.round(piece.type.getDurability(37) * 1.05F)
                            && seat.getBooleanOr("issued" + chapter, false), "Wrong armor delivery " + piece);
                    inv.setItem(1, ItemStack.EMPTY);
                    owner.setItemSlot(piece.type.getSlot(), stack);
                    seat.putString("pending" + chapter, id);
                    dev.xylonity.olympus.common.ascent.ChapterRewards.deliver(owner);
                    check(h, inv.getItem(1).isEmpty(), "Duplicate armor delivery");
                    inv.setItem(1, new ItemStack(Items.STONE, 64));
                }
                dev.xylonity.olympus.common.ascent.DivineArmor.update(owner);
                check(h, owner.getArmorValue() == 20, "Full defense " + god);
                near(h, owner.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR_TOUGHNESS), 14, "Toughness");
                near(h, owner.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE), .4, "Knockback resistance");
            } finally {
                data.release(god);
            }
            dev.xylonity.olympus.common.ascent.DivineArmor.update(owner);
            check(h, owner.getArmorValue() == 0, "Released set still active");
        }
        owner.discard();
        h.succeed();
    }

    private static void afterHoursRewards(GameTestHelper h) {
        var owner = player(h);
        var data = Pantheon.of(owner);
        var inv = owner.getInventory();
        try {
            check(h, data.claim(God.ZEUS, owner.getUUID(), "Test"), "Reward holder unavailable");
            var seat = data.seat(God.ZEUS);
            while (inv.getFreeSlot() >= 0) inv.setItem(inv.getFreeSlot(), new ItemStack(Items.STONE, 64));
            for (int i = 0; i < 6; i++) Trials.advance(owner, true);
            check(h, seat.contains("pending2") && !seat.contains("seal0"), "Full inventory must defer delivery");
            String id = seat.getStringOr("pending2", "");
            inv.setItem(1, ItemStack.EMPTY);
            dev.xylonity.olympus.common.ascent.ChapterRewards.deliver(owner);
            check(h, Relics.allowed(owner, inv.getItem(1)) && !seat.contains("pending2"), "Deferred relic unsealed");
            String seal = seat.getStringOr("seal0", "");
            seat.putString("pending2", id);
            seat.remove("issued2");
            inv.setItem(2, ItemStack.EMPTY);
            dev.xylonity.olympus.common.ascent.ChapterRewards.deliver(owner);
            check(h, inv.getItem(2).isEmpty() && seal.equals(seat.getStringOr("seal0", ""))
                    && !seat.contains("pending2"), "Retry duplicated or invalidated relic");
            seat.putInt("step", 17);
            Trials.advance(owner, true);
            check(h, adminCommand(owner, "quest completeall") == 0 && Pantheon.step(seat) == 17
                    && Relics.allowed(owner, inv.getItem(1)), "Pending trial granted rewards or lost existing seals");
            seat.putString("pending3", id);
            data.reset(God.ZEUS);
            check(h, !data.seat(God.ZEUS).contains("pending3") && !Relics.allowed(owner, inv.getItem(1)),
                    "New assignment inherited old rewards");
        } finally {
            data.release(God.ZEUS);
            owner.discard();
        }
        h.succeed();
    }

    private static void afterHoursProgress(GameTestHelper h) {
        var ops = net.minecraft.nbt.NbtOps.INSTANCE;
        var codec = Pantheon.TYPE.codecFactory().create(h.getLevel());
        var root = new net.minecraft.nbt.CompoundTag();
        var legacy = new net.minecraft.nbt.CompoundTag();
        root.put("finale", legacy);
        check(h, !new Pantheon(root.copy()).defeated(), "Missing cooldown counted as victory");
        var late = new Pantheon(root.copy());
        late.claim(God.HADES, java.util.UUID.randomUUID(), "Hades");
        late.seat(God.HADES).putInt("step", 15);
        check(h, !late.unlocked(God.HADES), "Personal V alone unlocked VI");
        late.afterHours().putBoolean("kronosDefeated", true);
        check(h, late.unlocked(God.HADES), "World victory after personal V");
        legacy.putLong("won", 10);
        check(h, new Pantheon(root.copy()).defeated(), "Legacy win ignored");
        legacy.remove("won");
        legacy.putLong("nextSummon", 100);
        var data = new Pantheon(root);
        var ids = new java.util.HashSet<String>();
        for (God god : God.values()) {
            data.claim(god, java.util.UUID.randomUUID(), god.name());
            for (int i = 0; i < 30; i++) {
                check(h, ids.add(god.trialId(i)), "Duplicate trial ID");
                if (i >= 18) check(h, !god.trials.get(i).implemented() && god.rewardStack(i / 3).isEmpty() == (i >= 27), "Armor preview or locked chapter");
            }
            for (int step : new int[]{14, 15, 17, 18, 27, 29, 30}) {
                data.seat(god).putInt("step", step);
                data.seat(god).putInt("progress", 2);
                data = codec.parse(ops, codec.encodeStart(ops, data).getOrThrow()).getOrThrow();
                check(h, data.defeated() && data.unlocked(god) == (step >= 15)
                        && Pantheon.complete(data.seat(god)) == (step == 30)
                        && data.seat(god).getIntOr("progress", 0) == 2, "Progress lost at " + step);
            }
        }
        data.reset(God.ZEUS);
        check(h, !data.unlocked(God.ZEUS) && data.unlocked(God.ARES), "Reset affected other paths");
        h.succeed();
    }

    private static void ascent(GameTestHelper h) {
        var owner = player(h);
        var other = player(h);
        var data = Pantheon.of(owner);
        try {
            check(h, data.claim(God.ZEUS, owner.getUUID(), "First"), "First claim");
            check(h, !data.claim(God.ZEUS, other.getUUID(), "Second"), "Seat claimed twice");
            var toggle = OlympusConfig.INSTANCE.creativeRelics;
            boolean initialBypass = toggle.get();
            try {
                owner.setGameMode(GameType.CREATIVE);
                toggle.set(false);
                check(h, !Relics.allowed(owner, new ItemStack(OlympusItems.THUNDERBOLT.get())), "Creative bypass disabled");
                toggle.set(true);
                for (God path : God.values()) {
                    for (var item : path.relics) check(h, Relics.allowed(owner, new ItemStack(item.get())), "Creative relic access");
                }
                owner.setGameMode(GameType.SURVIVAL);
                check(h, !Relics.allowed(owner, new ItemStack(OlympusItems.THUNDERBOLT.get())), "Creative access leaked to survival");
            } finally {
                toggle.set(initialBypass);
            }
            check(h, !data.claim(God.ARES, owner.getUUID(), "First"), "Two gods for one player");
            for (God god : God.values()) check(h, god.trials.size() == 30, "Incomplete path");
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
            near(h, AscentView.armyCount(other, data.seat(God.HADES)), army.size(), "Live guard count");
            long expectedExpiry = castTime + OlympusConfig.INSTANCE.hadesArmySeconds.get() * 20L;
            check(h, army.stream().allMatch(z -> z.getPersistentData().getLongOr("olympus:expires", 0L) == expectedExpiry),
                    "Hades baby zombies expire after 20 seconds");
            for (var z : army) {
                z.getPersistentData().putLong("olympus:expires", castTime);
                BidentMinionAbility.tickMinion(z);
            }
            check(h, army.stream().allMatch(net.minecraft.world.entity.Entity::isRemoved),
                    "Hades baby zombies despawn on expiry");
            near(h, AscentView.armyCount(other, data.seat(God.HADES)), 0, "Expired guards excluded");
        } finally {
            data.release(God.ZEUS);
            data.release(God.HADES);
        }
        h.succeed();
    }

    private static void networkCodecs(GameTestHelper h) {
        var state = new net.minecraft.nbt.CompoundTag();
        state.putString("god", "ARES");
        var data = new Pantheon(new net.minecraft.nbt.CompoundTag());
        data.claim(God.ARES, java.util.UUID.randomUUID(), "OfflinePlayer");
        data.seat(God.ARES).putInt("step", 15);
        data.seat(God.ARES).putString("seal0", "private");
        var roster = AscentView.roster(data, h.getLevel().getServer().getPlayerList());
        var entry = roster.getCompoundOrEmpty("ares");
        check(h, !roster.contains("zeus") && entry.getStringOr("name", "").equals("OfflinePlayer")
                && !entry.getBooleanOr("online", true) && entry.getIntOr("step", 0) == 15
                && !entry.contains("owner") && !entry.contains("seal0"), "Journal exposes only public seat details");
        state.put("roster", roster);
        roundTrip(h, AscentView.CODEC, new AscentView(state));
        for (var kind : DamageNumberPayload.Kind.values()) {
            roundTrip(h, DamageNumberPayload.CODEC, new DamageNumberPayload(4.5f, true, kind));
        }
        var invalidKindBuf = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),
                h.getLevel().registryAccess(), net.neoforged.neoforge.network.connection.ConnectionType.NEOFORGE);
        try {
            invalidKindBuf.writeFloat(3.5f);
            invalidKindBuf.writeBoolean(true);
            invalidKindBuf.writeVarInt(99);
            var decoded = DamageNumberPayload.CODEC.decode(invalidKindBuf);
            check(h, decoded.kind() == DamageNumberPayload.Kind.NORMAL, "Out-of-range DamageNumberPayload ordinal falls back to NORMAL");
        } finally {
            invalidKindBuf.release();
        }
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
