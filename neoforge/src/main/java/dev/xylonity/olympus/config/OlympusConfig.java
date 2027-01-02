package dev.xylonity.olympus.config;

import net.neoforged.neoforge.common.ModConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

public final class OlympusConfig {

    public static final OlympusConfig INSTANCE;
    public static final ModConfigSpec SPEC;

    public final ModConfigSpec.DoubleValue aphroditeLyreCooldownSeconds;
    public final ModConfigSpec.DoubleValue aphroditeLyreBreedingRadius;

    public final ModConfigSpec.DoubleValue artemisBowProjectileSpeedMultiplier;
    public final ModConfigSpec.IntValue artemisBowLootingBonus;
    public final ModConfigSpec.DoubleValue artemisBowTamedHealingMultiplier;

    public final ModConfigSpec.DoubleValue zeusBracersDamage;
    public final ModConfigSpec.DoubleValue zeusBracersCooldownSeconds;
    public final ModConfigSpec.IntValue zeusBracersChainJumps;
    public final ModConfigSpec.DoubleValue zeusBracersChainRange;
    public final ModConfigSpec.DoubleValue zeusBracersChainDamageMultiplier;
    public final ModConfigSpec.DoubleValue zeusBracersMinimumStunSeconds;
    public final ModConfigSpec.DoubleValue zeusBracersMaximumStunSeconds;

    public final ModConfigSpec.DoubleValue persephoneCupRegenerationSeconds;
    public final ModConfigSpec.BooleanValue persephoneCupDamageAppliesToWeapons;
    public final ModConfigSpec.DoubleValue persephoneCupDamagePerSoul;
    public final ModConfigSpec.DoubleValue persephoneCupRestoredHealthPercentage;
    public final ModConfigSpec.IntValue persephoneCupDeathProtectionChargeCost;

    public final ModConfigSpec.DoubleValue helmetOfHadesCooldownSeconds;
    public final ModConfigSpec.DoubleValue helmetOfHadesArmor;
    public final ModConfigSpec.DoubleValue helmetOfHadesRestoredHealthPercentage;
    public final ModConfigSpec.DoubleValue helmetOfHadesInvisibilitySeconds;
    public final ModConfigSpec.DoubleValue helmetOfHadesLavaMovementSpeedBonus;
    public final ModConfigSpec.BooleanValue helmetOfHadesFireResistanceEnabled;
    public final ModConfigSpec.BooleanValue helmetOfHadesFallImmunityEnabled;
    public final ModConfigSpec.BooleanValue helmetOfHadesNetherMobsIgnoreEnabled;
    public final ModConfigSpec.DoubleValue helmetOfHadesBonusHealth;
    public final ModConfigSpec.BooleanValue helmetOfHadesRegenerationEnabled;
    public final ModConfigSpec.IntValue helmetOfHadesRegenerationLevel;
    public final ModConfigSpec.BooleanValue helmetOfHadesStrengthEnabled;
    public final ModConfigSpec.IntValue helmetOfHadesStrengthLevel;

    public final ModConfigSpec.DoubleValue hermesSandalsArmor;
    public final ModConfigSpec.DoubleValue hermesSandalsMovementSpeedBonus;

    public final ModConfigSpec.IntValue hephaestusInstrumentsRepairAmount;
    public final ModConfigSpec.DoubleValue hephaestusInstrumentsRepairCooldownSeconds;
    public final ModConfigSpec.DoubleValue hephaestusInstrumentsKillCooldownReductionSeconds;

    public final ModConfigSpec.DoubleValue poseidonTridentAttackDamageBonus;
    public final ModConfigSpec.DoubleValue poseidonTridentSwimSpeedBonus;
    public final ModConfigSpec.DoubleValue poseidonTridentProjectileDamage;
    public final ModConfigSpec.DoubleValue poseidonTridentSplashDamage;
    public final ModConfigSpec.DoubleValue poseidonTridentSplashRadius;

    public final ModConfigSpec.BooleanValue poseidonCrownSeaMobsIgnoreEnabled;
    public final ModConfigSpec.BooleanValue poseidonCrownMiningFatigueImmunityEnabled;
    public final ModConfigSpec.BooleanValue poseidonCrownWaterBreathingEnabled;
    public final ModConfigSpec.BooleanValue poseidonCrownDolphinsGraceEnabled;
    public final ModConfigSpec.BooleanValue poseidonCrownRegenerationEnabled;
    public final ModConfigSpec.IntValue poseidonCrownRegenerationLevel;
    public final ModConfigSpec.BooleanValue poseidonCrownStrengthEnabled;
    public final ModConfigSpec.IntValue poseidonCrownStrengthLevel;
    public final ModConfigSpec.BooleanValue poseidonCrownSaturationEnabled;
    public final ModConfigSpec.BooleanValue poseidonCrownFallImmunityEnabled;
    public final ModConfigSpec.DoubleValue poseidonCrownBonusHealth;
    public final ModConfigSpec.DoubleValue poseidonCrownSubmergedMiningSpeedBonus;
    public final ModConfigSpec.DoubleValue poseidonCrownWaterBoostMinUpward;
    public final ModConfigSpec.DoubleValue poseidonCrownWaterBoostMaxUpward;
    public final ModConfigSpec.DoubleValue poseidonCrownWaterBoostMinChargeSeconds;
    public final ModConfigSpec.DoubleValue poseidonCrownWaterBoostMaxChargeSeconds;

    public final ModConfigSpec.BooleanValue aresHelmetRegenerationEnabled;
    public final ModConfigSpec.IntValue aresHelmetRegenerationLevel;
    public final ModConfigSpec.BooleanValue aresHelmetStrengthEnabled;
    public final ModConfigSpec.IntValue aresHelmetStrengthLevel;
    public final ModConfigSpec.BooleanValue aresHelmetSpeedEnabled;
    public final ModConfigSpec.IntValue aresHelmetSpeedLevel;
    public final ModConfigSpec.BooleanValue aresHelmetJumpBoostEnabled;
    public final ModConfigSpec.IntValue aresHelmetJumpBoostLevel;
    public final ModConfigSpec.DoubleValue aresHelmetLaunchMinChargeSeconds;
    public final ModConfigSpec.DoubleValue aresHelmetLaunchMaxChargeSeconds;
    public final ModConfigSpec.DoubleValue aresHelmetLaunchMinUpwardBoost;
    public final ModConfigSpec.DoubleValue aresHelmetLaunchMaxUpwardBoost;
    public final ModConfigSpec.DoubleValue aresHelmetLaunchMinForwardBoost;
    public final ModConfigSpec.DoubleValue aresHelmetLaunchMaxForwardBoost;
    public final ModConfigSpec.DoubleValue aresShieldStrengthSeconds;
    public final ModConfigSpec.IntValue aresShieldStrengthLevel;
    public final ModConfigSpec.DoubleValue aresShieldTotemHealth;

    public final ModConfigSpec.DoubleValue aresSpearAttackDamageBonus;
    public final ModConfigSpec.DoubleValue aresSpearProjectileDamage;
    public final ModConfigSpec.DoubleValue aresSpearWallImpactDamage;
    public final ModConfigSpec.DoubleValue aresSpearPinnedEntityDistance;
    public final ModConfigSpec.DoubleValue aresSpearWallSlownessSeconds;
    public final ModConfigSpec.DoubleValue aresSpearThrowCooldownSeconds;
    public final ModConfigSpec.DoubleValue aresSpearAbilityCooldownSeconds;
    public final ModConfigSpec.DoubleValue aresSpearAbilityMinimumFallDistance;
    public final ModConfigSpec.DoubleValue aresSpearAbilityDamage;
    public final ModConfigSpec.DoubleValue aresSpearAbilityRadius;

    public final ModConfigSpec.DoubleValue amuletOfHadesChannelSeconds;
    public final ModConfigSpec.DoubleValue amuletOfHadesCooldownSeconds;
    public final ModConfigSpec.DoubleValue hadesBidentSummonChargeSeconds;
    public final ModConfigSpec.IntValue hadesBidentMaximumMinions;
    public final ModConfigSpec.DoubleValue hadesBidentManualAttackDamage;

    public final ModConfigSpec.IntValue demeterPoppyRadius;
    public final ModConfigSpec.DoubleValue demeterPoppyGrowthIntervalSeconds;
    public final ModConfigSpec.IntValue demeterPoppyGrowthsPerTarget;

    public final ModConfigSpec.BooleanValue synergiesEnabled;
    public final ModConfigSpec.IntValue bloodlustSeconds;
    public final ModConfigSpec.BooleanValue bracersFriendlyFire;
    public final ModConfigSpec.BooleanValue thunderboltFriendlyFire;
    public final ModConfigSpec.BooleanValue stormFriendlyFire;
    public final ModConfigSpec.BooleanValue tridentFriendlyFire;
    public final ModConfigSpec.BooleanValue splashFriendlyFire;
    public final ModConfigSpec.BooleanValue channelingFriendlyFire;
    public final ModConfigSpec.BooleanValue tsunamiFriendlyFire;
    public final ModConfigSpec.BooleanValue spearFriendlyFire;
    public final ModConfigSpec.BooleanValue groundSpearsFriendlyFire;
    public final ModConfigSpec.BooleanValue medusaHeadFriendlyFire;
    public final ModConfigSpec.BooleanValue aegisFriendlyFire;
    public final ModConfigSpec.BooleanValue bidentFriendlyFire;
    public final ModConfigSpec.BooleanValue armyFriendlyFire;
    public final ModConfigSpec.IntValue armySize;
    public final ModConfigSpec.DoubleValue hermesBoost;
    public final ModConfigSpec.DoubleValue icarusSpeed;
    public final ModConfigSpec.IntValue icarusHeatHeight;
    public final ModConfigSpec.IntValue icarusHeatSeconds;
    public final ModConfigSpec.DoubleValue pegasusSpeed;
    public final ModConfigSpec.IntValue minotaurHealth;
    public final ModConfigSpec.IntValue minotaurChargeDamage;
    public final ModConfigSpec.BooleanValue minotaurBreakWalls;

    public final ModConfigSpec.IntValue hopliteHealth;
    public final ModConfigSpec.IntValue hopliteDamage;
    public final ModConfigSpec.IntValue captainHealth;
    public final ModConfigSpec.IntValue captainDamage;
    public final ModConfigSpec.IntValue phalanxReduction;

    public final ModConfigSpec.IntValue hydraHealth;
    public final ModConfigSpec.IntValue hydraArmor;
    public final ModConfigSpec.IntValue hydraDamage;
    public final ModConfigSpec.IntValue hydraRange;
    public final ModConfigSpec.IntValue hydraRegrowTicks;
    public final ModConfigSpec.IntValue hydraRegrowHeal;
    public final ModConfigSpec.IntValue hydraVenomDamage;
    public final ModConfigSpec.IntValue hydraAttackInterval;

    public final ModConfigSpec.IntValue sirenHealth;
    public final ModConfigSpec.IntValue sirenDamage;
    public final ModConfigSpec.IntValue sirenSongRange;
    public final ModConfigSpec.IntValue sirenSongTicks;
    public final ModConfigSpec.IntValue sirenSongCooldown;
    public final ModConfigSpec.DoubleValue sirenPull;
    public final ModConfigSpec.IntValue sirenTempleMaxCount;

    public final ModConfigSpec.IntValue aegisPetrifyTicks;
    public final ModConfigSpec.IntValue aegisCooldownSeconds;

    public final ModConfigSpec.IntValue medusaHealth;
    public final ModConfigSpec.IntValue medusaArmor;
    public final ModConfigSpec.IntValue medusaDamage;
    public final ModConfigSpec.IntValue medusaRange;
    public final ModConfigSpec.IntValue gazeWarningTicks;
    public final ModConfigSpec.IntValue petrifyTicks;
    public final ModConfigSpec.IntValue volleyDamage;
    public final ModConfigSpec.IntValue poisonTicks;
    public final ModConfigSpec.IntValue tailDamage;
    public final ModConfigSpec.IntValue tailRadius;
    public final ModConfigSpec.IntValue broodSize;
    public final ModConfigSpec.IntValue snakeDamage;
    public final ModConfigSpec.IntValue attackIntervalTicks;
    public final ModConfigSpec.IntValue headCooldownSeconds;
    public final ModConfigSpec.IntValue headRange;
    public final ModConfigSpec.IntValue headPetrifyTicks;

    public final ModConfigSpec.IntValue ultimateCooldown;
    public final ModConfigSpec.IntValue zeusStormRadius;
    public final ModConfigSpec.IntValue zeusStormSeconds;
    public final ModConfigSpec.IntValue hadesArmyCount;
    public final ModConfigSpec.IntValue hadesArmySeconds;
    public final ModConfigSpec.IntValue ultimateDuration;
    public final ModConfigSpec.IntValue ultimateRadius;
    public final ModConfigSpec.IntValue ultimateDamage;
    public final ModConfigSpec.IntValue anchorSeconds;
    public final ModConfigSpec.IntValue conductorSeconds;
    public final ModConfigSpec.IntValue spireSeconds;
    public final ModConfigSpec.IntValue soulHealthPercent;
    public final ModConfigSpec.IntValue soulDamagePercent;
    public final ModConfigSpec.IntValue escortRange;
    public final ModConfigSpec.IntValue escortSeconds;
    public final ModConfigSpec.IntValue escortWaveSize;
    public final ModConfigSpec.IntValue tideSeconds;
    public final ModConfigSpec.DoubleValue tideHunterSpeed;
    public final ModConfigSpec.IntValue tideHeadStartTicks;
    public final ModConfigSpec.IntValue tideShotTicks;
    public final ModConfigSpec.IntValue tideShotDamage;
    public final ModConfigSpec.IntValue bellSeconds;
    public final ModConfigSpec.IntValue holdSeconds;
    public final ModConfigSpec.IntValue raidBuildSeconds;
    public final ModConfigSpec.IntValue raidRepairSeconds;
    public final ModConfigSpec.IntValue raidWallHits;
    public final ModConfigSpec.IntValue chargeSeconds;
    public final ModConfigSpec.IntValue divineBootsDefense;
    public final ModConfigSpec.IntValue divineLeggingsDefense;
    public final ModConfigSpec.IntValue divineChestDefense;
    public final ModConfigSpec.IntValue divineHelmetDefense;
    public final ModConfigSpec.DoubleValue divineToughness;
    public final ModConfigSpec.IntValue relicCooldown;
    public final ModConfigSpec.IntValue thunderboltCooldown;
    public final ModConfigSpec.BooleanValue creativeRelics;
    public final ModConfigSpec.IntValue thunderboltPlayerDamage;
    public final ModConfigSpec.DoubleValue bracersPlayerDamage;
    public final ModConfigSpec.DoubleValue bracersPlayerMinStun;
    public final ModConfigSpec.DoubleValue bracersPlayerMaxStun;
    public final ModConfigSpec.IntValue thunderboltDamage;
    public final ModConfigSpec.IntValue eagleEyeRadius;
    public final ModConfigSpec.IntValue relicRange;
    public final ModConfigSpec.IntValue blessingCooldown;
    public final ModConfigSpec.IntValue kronosHealth;
    public final ModConfigSpec.IntValue kronosDamage;
    public final ModConfigSpec.IntValue kronosRecoveryTicks;
    public final ModConfigSpec.IntValue kronosEnragedRecoveryTicks;
    public final ModConfigSpec.DoubleValue kronosEnragedDamageMultiplier;
    public final ModConfigSpec.IntValue kronosPrisonSeconds;
    public final ModConfigSpec.IntValue kronosPrisonDamage;
    public final ModConfigSpec.IntValue kronosAuraRadius;
    public final ModConfigSpec.IntValue kronosAuraDamage;
    public final ModConfigSpec.IntValue kronosAuraIntervalTicks;
    public final ModConfigSpec.IntValue kronosSoulHealCap;
    public final ModConfigSpec.IntValue kronosStasisTicks;
    public final ModConfigSpec.DoubleValue kronosStormDamageMultiplier;

    public final ModConfigSpec.IntValue forgeCooldownDays;
    public final ModConfigSpec.IntValue springHearts;
    public final ModConfigSpec.IntValue springSpeedPercent;

    public final ModConfigSpec.DoubleValue bossHealthPerPlayer;
    public final ModConfigSpec.DoubleValue bossDamagePerPlayer;
    public final ModConfigSpec.DoubleValue bossDamageCap;
    public final ModConfigSpec.IntValue bossGraceSeconds;
    public final ModConfigSpec.IntValue bossParticipationRadius;
    public final ModConfigSpec.IntValue kronosInvitationSeconds;
    public final ModConfigSpec.IntValue kronosInvitationRadius;

    public final ModConfigSpec.IntValue tartarosCycleTicks;
    public final ModConfigSpec.IntValue tartarosWarningTicks;
    public final ModConfigSpec.BooleanValue showTrialDirections;

    public final ModConfigSpec.IntValue keeperHealth, diverHealth, shadeHealth, ashGuardHealth;
    public final ModConfigSpec.IntValue keeperStrike, diverPull, shadeStrike, ashGuardStrike;
    public final ModConfigSpec.IntValue tartarosRegionCap, tartarosSpawnInterval;

    public final ModConfigSpec.IntValue gateCooldownTicks, gateSearchRadius, abyssDamage;

    private OlympusConfig(final ModConfigSpec.Builder builder) {
        builder.push("tartarosTravel");
        gateSearchRadius = builder.defineInRange("gateSearchRadius", 32, 9, 48);
        gateCooldownTicks = builder.defineInRange("gateCooldownTicks", 60, 10, 1200);
        abyssDamage = builder.defineInRange("abyssDamage", 4, 0, 100);
        builder.pop();

        builder.push("tartarosEncounters");
        keeperHealth = builder.defineInRange("keeperHealth", 32, 1, 1000);
        diverHealth = builder.defineInRange("diverHealth", 26, 1, 1000);
        shadeHealth = builder.defineInRange("shadeHealth", 24, 1, 1000);
        ashGuardHealth = builder.defineInRange("ashGuardHealth", 36, 1, 1000);
        keeperStrike = builder.defineInRange("keeperStrike", 6, 1, 100);
        diverPull = builder.defineInRange("diverPullBlocks", 4, 1, 8);
        shadeStrike = builder.defineInRange("shadeStrike", 5, 1, 100);
        ashGuardStrike = builder.defineInRange("ashGuardStrike", 7, 1, 100);
        tartarosRegionCap = builder.defineInRange("regionPopulationCap", 6, 0, 32);
        tartarosSpawnInterval = builder.defineInRange("spawnIntervalTicks", 180, 40, 12000);
        builder.pop();

        builder.push("zeusTrial");
        anchorSeconds = builder.defineInRange("anchorSeconds", 10, 1, 600);
        conductorSeconds = builder.defineInRange("conductorSeconds", 18, 1, 600);
        spireSeconds = builder.defineInRange("spireSeconds", 12, 1, 600);
        divineBootsDefense = builder.defineInRange("bootsDefense", 3, 0, 20);
        divineToughness = builder.defineInRange("armorToughness", 3.5D, 0D, 20D);
        builder.pop();

        builder.push("regionalTrials");
        soulHealthPercent = builder.defineInRange("soulHealthPercent", 20, 0, 100);
        soulDamagePercent = builder.defineInRange("soulDamagePercent", 10, 0, 100);
        escortRange = builder.defineInRange("escortRange", 12, 6, 24);
        escortSeconds = builder.defineInRange("escortSeconds", 240, 30, 600);
        escortWaveSize = builder.defineInRange("escortWaveSize", 3, 2, 6);
        tideHunterSpeed = builder.comment("Guardian speed in blocks per second before late-course acceleration.")
                .defineInRange("tideHunterSpeed", 4.5, 1.0, 12.0);
        tideHeadStartTicks = builder.defineInRange("tideHeadStartTicks", 40, 10, 200);
        tideShotTicks = builder.comment("Ticks between tridents in the final channel. The first section adds 10 ticks.")
                .defineInRange("tideShotTicks", 26, 12, 200);
        tideShotDamage = builder.defineInRange("tideShotDamage", 5, 1, 40);
        tideSeconds = builder.defineInRange("tideSeconds", 30, 5, 600);
        bellSeconds = builder.defineInRange("bellSeconds", 12, 3, 600);
        holdSeconds = builder.defineInRange("holdSeconds", 10, 1, 600);
        raidBuildSeconds = builder.defineInRange("raidBuildSeconds", 25, 5, 120);
        raidRepairSeconds = builder.defineInRange("raidRepairSeconds", 12, 3, 90);
        raidWallHits = builder.defineInRange("raidWallHits", 5, 1, 25);
        chargeSeconds = builder.defineInRange("chargeSeconds", 8, 3, 60);
        builder.pop();

        builder.push("divineArmor");
        divineLeggingsDefense = builder.defineInRange("leggingsDefense", 6, 0, 20);
        divineChestDefense = builder.defineInRange("chestDefense", 8, 0, 20);
        divineHelmetDefense = builder.defineInRange("helmetDefense", 3, 0, 20);
        builder.pop();

        builder.push("thirteenthHour");
        showTrialDirections = builder.define("showTrialDirections", true);
        tartarosCycleTicks = builder.comment("Full bridge cycle in server ticks. Rising starts at 80%, crossing at 85%.")
                .defineInRange("cycleTicks", 12000, 1200, 1200000);
        tartarosWarningTicks = builder.comment("Final warning in ticks, capped at half the crossing window.")
                .defineInRange("warningTicks", 200, 20, 60000);
        builder.pop();

        builder.push("encounters");
        bossHealthPerPlayer = builder.defineInRange("healthPerExtraPlayer", 0.65D, 0D, 10D);
        bossDamagePerPlayer = builder.defineInRange("damagePerExtraPlayer", 0.08D, 0D, 10D);
        bossDamageCap = builder.defineInRange("maxDamageBonus", 0.40D, 0D, 10D);
        bossGraceSeconds = builder.defineInRange("graceSeconds", 30, 0, 3600);
        bossParticipationRadius = builder.defineInRange("participationRadius", 48, 16, 256);
        kronosInvitationSeconds = builder.defineInRange("invitationSeconds", 120, 10, 3600);
        kronosInvitationRadius = builder.defineInRange("invitationRadius", 16, 6, 48);
        builder.pop();

        builder.push("landmarks");
        forgeCooldownDays = builder.comment("Minecraft days between enchantments per player and forge.")
                .defineInRange("forgeCooldownDays", 5, 0, 365);
        springHearts = builder.defineInRange("springHearts", 2, 0, 50);
        springSpeedPercent = builder.defineInRange("springSpeedPercent", 5, 0, 100);
        builder.pop();

        builder.push("ascent");
        creativeRelics = builder.comment("Allow Creative players to use relics without a seal or quest progress.")
                .define("creativeRelics", false);
        thunderboltPlayerDamage = builder.defineInRange("thunderboltPlayerDamage", 8, 0, 64);
        bracersPlayerDamage = builder.defineInRange("bracersPlayerDamage", 4.0D, 0.0D, 1000.0D);
        bracersPlayerMinStun = builder.defineInRange("bracersPlayerMinStunSeconds", 0.5D, 0.0D, 60.0D);
        bracersPlayerMaxStun = builder.defineInRange("bracersPlayerMaxStunSeconds", 1.0D, 0.0D, 60.0D);
        ultimateCooldown = builder.defineInRange("ultimateCooldown", 180, 1, 3600);
        zeusStormRadius = builder.defineInRange("zeusStormRadius", 10, 1, 64);
        zeusStormSeconds = builder.defineInRange("zeusStormSeconds", 5, 1, 64);
        hadesArmyCount = builder.defineInRange("hadesArmyCount", 20, 1, 64);
        hadesArmySeconds = builder.defineInRange("hadesArmySeconds", 20, 1, 120);
        ultimateDuration = builder.defineInRange("ultimateDuration", 12, 1, 64);
        ultimateRadius = builder.defineInRange("ultimateRadius", 14, 1, 64);
        ultimateDamage = builder.defineInRange("ultimateDamage", 12, 1, 64);
        relicCooldown = builder.defineInRange("relicCooldown", 25, 1, 3600);
        thunderboltCooldown = builder.defineInRange("thunderboltCooldown", 3, 1, 3600);
        thunderboltDamage = builder.defineInRange("thunderboltDamage", 16, 1, 64);
        eagleEyeRadius = builder.defineInRange("eagleEyeRadius", 100, 1, 128);
        relicRange = builder.defineInRange("relicRange", 32, 1, 64);
        blessingCooldown = builder.defineInRange("blessingCooldown", 60, 1, 3600);
        kronosHealth = builder.defineInRange("kronosHealth", 600, 1, 1024);
        kronosDamage = builder.defineInRange("kronosDamage", 12, 1, 64);
        kronosPrisonSeconds = builder.defineInRange("kronosPrisonSeconds", 8, 3, 30);
        kronosPrisonDamage = builder.defineInRange("kronosPrisonDamage", 16, 1, 64);
        kronosAuraRadius = builder.defineInRange("kronosAuraRadius", 8, 2, 16);
        kronosAuraDamage = builder.defineInRange("kronosAuraDamage", 8, 1, 64);
        kronosAuraIntervalTicks = builder.defineInRange("kronosAuraIntervalTicks", 40, 20, 200);
        kronosSoulHealCap = builder.defineInRange("kronosSoulHealCap", 10, 0, 100);
        kronosStasisTicks = builder.defineInRange("kronosStasisTicks", 40, 1, 200);
        kronosStormDamageMultiplier = builder.defineInRange("kronosStormDamageMultiplier", 0.75, 0.1, 4.0);
        kronosRecoveryTicks = builder.defineInRange("kronosRecoveryTicks", 14, 1, 200);
        kronosEnragedRecoveryTicks = builder.defineInRange("kronosEnragedRecoveryTicks", 6, 1, 200);
        kronosEnragedDamageMultiplier = builder.defineInRange("kronosEnragedDamageMultiplier", 1.25, 1.0, 4.0);
        builder.pop();
        builder.push("hoplites");
        hopliteHealth = builder.defineInRange("hopliteHealth", 36, 1, 1000);
        hopliteDamage = builder.defineInRange("hopliteDamage", 7, 1, 100);
        captainHealth = builder.defineInRange("captainHealth", 84, 1, 2000);
        captainDamage = builder.defineInRange("captainDamage", 11, 1, 100);
        phalanxReduction = builder.defineInRange("phalanxReduction", 65, 0, 90);
        builder.pop();

        builder.push("hydra");
        hydraHealth = builder.defineInRange("hydraHealth", 360, 10, 5000);
        hydraArmor = builder.defineInRange("hydraArmor", 12, 0, 30);
        hydraDamage = builder.defineInRange("hydraDamage", 15, 1, 100);
        hydraRange = builder.defineInRange("hydraRange", 36, 8, 64);
        hydraRegrowTicks = builder.defineInRange("hydraRegrowTicks", 100, 20, 600);
        hydraRegrowHeal = builder.defineInRange("hydraRegrowHeal", 24, 0, 500);
        hydraVenomDamage = builder.defineInRange("hydraVenomDamage", 10, 1, 100);
        hydraAttackInterval = builder.defineInRange("hydraAttackInterval", 60, 10, 600);
        builder.pop();

        builder.push("siren");
        sirenHealth = builder.defineInRange("sirenHealth", 38, 1, 1000);
        sirenDamage = builder.defineInRange("sirenDamage", 7, 1, 100);
        sirenSongRange = builder.defineInRange("sirenSongRange", 22, 6, 48);
        sirenSongTicks = builder.defineInRange("sirenSongTicks", 60, 10, 200);
        sirenSongCooldown = builder.defineInRange("sirenSongCooldown", 150, 20, 1200);
        sirenPull = builder.defineInRange("sirenPull", 0.075D, 0.01D, 0.25D);
        sirenTempleMaxCount = builder.defineInRange("sirenTempleMaxCount", 10, 1, 50);
        builder.pop();

        builder.push("aegis");
        aegisPetrifyTicks = builder.defineInRange("aegisPetrifyTicks", 50, 5, 200);
        aegisCooldownSeconds = builder.defineInRange("aegisCooldownSeconds", 10, 1, 300);
        builder.pop();

        builder.push("medusa");
        medusaHealth = builder.defineInRange("medusaHealth", 300, 10, 5000);
        medusaArmor = builder.defineInRange("medusaArmor", 12, 0, 30);
        medusaDamage = builder.defineInRange("medusaDamage", 14, 1, 100);
        medusaRange = builder.defineInRange("medusaRange", 32, 8, 64);
        gazeWarningTicks = builder.defineInRange("gazeWarningTicks", 40, 10, 200);
        petrifyTicks = builder.defineInRange("petrifyTicks", 50, 5, 200);
        volleyDamage = builder.defineInRange("volleyDamage", 8, 1, 50);
        poisonTicks = builder.defineInRange("poisonTicks", 80, 10, 400);
        tailDamage = builder.defineInRange("tailDamage", 12, 1, 100);
        tailRadius = builder.defineInRange("tailRadius", 5, 2, 10);
        broodSize = builder.defineInRange("broodSize", 3, 0, 6);
        snakeDamage = builder.defineInRange("snakeDamage", 4, 1, 30);
        attackIntervalTicks = builder.defineInRange("attackIntervalTicks", 65, 20, 200);
        headCooldownSeconds = builder.defineInRange("headCooldownSeconds", 25, 1, 300);
        headRange = builder.defineInRange("headRange", 14, 2, 32);
        headPetrifyTicks = builder.defineInRange("headPetrifyTicks", 60, 5, 200);
        builder.pop();

        builder.comment("Allow hits on scoreboard allies per ability. Server PvP/team rules and pet/minion protection always take precedence.")
                .push("friendlyFire");
        bracersFriendlyFire = builder.define("bracers", false);
        thunderboltFriendlyFire = builder.define("thunderbolt", false);
        stormFriendlyFire = builder.define("storm", false);
        tridentFriendlyFire = builder.define("trident", false);
        splashFriendlyFire = builder.define("splash", false);
        channelingFriendlyFire = builder.define("channeling", false);
        tsunamiFriendlyFire = builder.define("tsunami", false);
        spearFriendlyFire = builder.define("spear", false);
        groundSpearsFriendlyFire = builder.define("groundSpears", false);
        medusaHeadFriendlyFire = builder.define("medusaHead", false);
        aegisFriendlyFire = builder.define("aegis", false);
        bidentFriendlyFire = builder.define("bident", false);
        armyFriendlyFire = builder.define("army", false);
        builder.pop();

        builder.push("mythology");
        synergiesEnabled = builder.define("synergiesEnabled", true);
        bloodlustSeconds = builder.defineInRange("bloodlustSeconds", 8, 1, 120);
        armySize = builder.defineInRange("armySize", 3, 1, 10);
        hermesBoost = builder.defineInRange("hermesBoost", 1.45D, 1D, 2D);
        icarusSpeed = builder.defineInRange("icarusSpeed", 1.25D, 0.2D, 2D);
        icarusHeatHeight = builder.defineInRange("icarusHeatHeight", 200, -64, 1024);
        icarusHeatSeconds = builder.defineInRange("icarusHeatSeconds", 12, 1, 120);
        pegasusSpeed = builder.defineInRange("pegasusSpeed", 0.8D, 0.2D, 2D);
        minotaurHealth = builder.defineInRange("minotaurHealth", 160, 10, 2000);
        minotaurChargeDamage = builder.defineInRange("minotaurChargeDamage", 12, 1, 100);
        minotaurBreakWalls = builder.define("minotaurBreakWalls", true);
        builder.pop();

        builder.push("aphroditeLyre");
        aphroditeLyreCooldownSeconds = builder
                .comment("Cooldown (in seconds) after playing Aphrodite's Lyre")
                .defineInRange("cooldownSeconds", 5.0D, 0.0D, 3600.0D);
        aphroditeLyreBreedingRadius = builder
                .comment("Radius in which Aphrodite's Lyre puts animals in breeding (love mode)")
                .defineInRange("breedingRadius", 8.0D, 0.0D, 64.0D);
        builder.pop();

        builder.push("bowOfArtemis");
        artemisBowProjectileSpeedMultiplier = builder
                .comment("Arrow speed multiplier for the Bow of Artemis")
                .defineInRange("projectileSpeedMultiplier", 1.2D, 0.1D, 10.0D);
        artemisBowLootingBonus = builder
                .comment("Extra Looting levels applied to kills made with the Bow of Artemis")
                .defineInRange("lootingBonus", 1, 0, 100);
        artemisBowTamedHealingMultiplier = builder
                .comment("Fraction of the arrow's damage restored as health when hitting one of the shooter's tamed animals (0.35 = 35%)")
                .defineInRange("tamedHealingMultiplier", 0.5D, 0.0D, 100.0D);
        builder.pop();

        builder.push("bracersOfZeus");
        zeusBracersDamage = builder
                .comment("Additional lightning damage dealt by the Bracers of Zeus")
                .defineInRange("additionalLightningDamage", 8.0D, 0.0D, 1000.0D);
        zeusBracersCooldownSeconds = builder
                .comment("Cooldown (in seconds) of the Bracers of Zeus")
                .defineInRange("cooldownSeconds", 10, 0.0D, 3600.0D);
        zeusBracersChainJumps = builder
                .comment("Maximum number of additional targets hit by chained lightning")
                .defineInRange("chainJumps", 3, 0, 100);
        zeusBracersChainRange = builder
                .comment("Search range around the current chained lightning target")
                .defineInRange("chainRange", 8.0D, 0.0D, 128.0D);
        zeusBracersChainDamageMultiplier = builder
                .comment("Damage multiplier applied to chained lightning after the first target")
                .defineInRange("chainDamageMultiplier", 0.5D, 0.0D, 100.0D);
        zeusBracersMinimumStunSeconds = builder
                .comment("Minimum duration (in seconds) of the lightning stun")
                .defineInRange("minimumStunSeconds", 1.5D, 0.0D, 60.0D);
        zeusBracersMaximumStunSeconds = builder
                .comment("Maximum duration (in seconds) of the lightning stun")
                .defineInRange("maximumStunSeconds", 3.5D, 0.0D, 60.0D);
        builder.pop();

        builder.push("persephoneCup");
        persephoneCupRegenerationSeconds = builder
                .comment("Duration (in seconds) of the Regeneration II effect granted by Persephone's Cup")
                .defineInRange("regenerationSeconds", 20.0D, 0.0D, 3600.0D);
        persephoneCupDamageAppliesToWeapons = builder
                .comment("Whether Persephone's Cup damage bonus applies to every player weapon attack, including melee and ranged attacks")
                .define("damageAppliesToWeapons", false);
        persephoneCupDamagePerSoul = builder
                .comment("Additional attack damage granted per stored soul")
                .defineInRange("damagePerSoul", 0.2D, 0.0D, 100.0D);
        persephoneCupRestoredHealthPercentage = builder
                .comment("Percentage of maximum health restored by the Cup's death protection (0.3 = 30%)")
                .defineInRange("restoredHealthPercentage", 0.3D, 0.01D, 1.0D);
        persephoneCupDeathProtectionChargeCost = builder
                .comment("Soul charges consumed when the Cup prevents death")
                .defineInRange("deathProtectionChargeCost", 20, 0, 40);
        builder.pop();

        builder.push("helmetOfHades");
        helmetOfHadesCooldownSeconds = builder
                .comment("Cooldown (in seconds) of the Helmet of Hades death protection")
                .defineInRange("cooldownSeconds", 80.0D, 0.0D, 3600.0D);
        helmetOfHadesArmor = builder
                .comment("Armor points granted by the Helmet of Hades")
                .defineInRange("armor", 2.0D, 0.0D, 100.0D);
        helmetOfHadesRestoredHealthPercentage = builder
                .comment("Percentage of maximum health restored by the Helmet's death protection (0.5 = 50%)")
                .defineInRange("restoredHealthPercentage", 0.5D, 0.01D, 1.0D);
        helmetOfHadesInvisibilitySeconds = builder
                .comment("Duration (in seconds) of the Helmet's invisibility after preventing death")
                .defineInRange("invisibilitySeconds", 30.0D, 0.0D, 3600.0D);
        helmetOfHadesLavaMovementSpeedBonus = builder
                .comment("Movement speed bonus in lava while wearing the Helmet of Hades (2.0 = 200% faster)")
                .defineInRange("lavaMovementSpeedBonus", 2.0D, 0.0D, 10.0D);
        helmetOfHadesFireResistanceEnabled = builder.define("fireResistanceEnabled", true);
        helmetOfHadesFallImmunityEnabled = builder.define("fallImmunityEnabled", true);
        helmetOfHadesNetherMobsIgnoreEnabled = builder.define("netherMobsIgnoreEnabled", true);
        helmetOfHadesBonusHealth = builder.defineInRange("bonusHealth", 20.0D, 0.0D, 1000.0D);
        helmetOfHadesRegenerationEnabled = builder.define("regenerationEnabled", true);
        helmetOfHadesRegenerationLevel = builder.defineInRange("regenerationLevel", 2, 1, 255);
        helmetOfHadesStrengthEnabled = builder.define("strengthEnabled", true);
        helmetOfHadesStrengthLevel = builder.defineInRange("strengthLevel", 2, 1, 255);
        builder.pop();

        builder.push("hermesSandals");
        hermesSandalsArmor = builder
                .comment("Armor points granted by Hermes' Sandals")
                .defineInRange("armor", 1.0D, 0.0D, 100.0D);
        hermesSandalsMovementSpeedBonus = builder
                .comment("Movement speed bonus granted by Hermes' Sandals (0.1 = 10% of base speed)")
                .defineInRange("movementSpeedBonus", 0.1D, 0.0D, 10.0D);
        // Doesn't work with this stack config
        // hermesSandalsExtraJumps = builder
        //         .comment("Number of extra mid-air jumps granted by Hermes' Sandals")
        //         .defineInRange("extraJumps", 3, 0, 100);
        builder.pop();

        builder.push("instrumentsOfHephaestus");
        hephaestusInstrumentsRepairAmount = builder
                .comment("Durability restored each time the Instruments repair an item")
                .defineInRange("repairAmount", 30, 1, 100000);
        hephaestusInstrumentsRepairCooldownSeconds = builder
                .comment("Cooldown (in seconds) between automatic repairs")
                .defineInRange("repairCooldownSeconds", 50.0D, 0.0D, 36000.0D);
        hephaestusInstrumentsKillCooldownReductionSeconds = builder
                .comment("Repair cooldown reduction (in seconds) after a kill")
                .defineInRange("killCooldownReductionSeconds", 5.0D, 0.0D, 36000.0D);
        builder.pop();

        builder.push("poseidonTrident");
        poseidonTridentAttackDamageBonus = builder
                .comment("Melee attack damage added by Poseidon's Trident")
                .defineInRange("attackDamageBonus", 9.0D, 0.0D, 1000.0D);
        poseidonTridentSwimSpeedBonus = builder
                .comment("Swim speed multiplier bonus while holding Poseidon's Trident (0.4 = 40%)")
                .defineInRange("swimSpeedBonus", 0.4D, 0.0D, 10.0D);
        poseidonTridentProjectileDamage = builder
                .comment("Damage dealt to the entity directly hit by a thrown Poseidon's Trident")
                .defineInRange("projectileDamage", 10.0D, 0.0D, 1000.0D);
        poseidonTridentSplashDamage = builder
                .comment("Damage dealt by the thrown trident's splash")
                .defineInRange("splashDamage", 10.0D, 0.0D, 1000.0D);
        poseidonTridentSplashRadius = builder
                .comment("Radius of the thrown trident's damaging splash")
                .defineInRange("splashRadius", 3.5D, 0.1D, 128.0D);
        builder.pop();

        builder.push("poseidonCrown");
        poseidonCrownSeaMobsIgnoreEnabled = builder.define("seaMobsIgnoreEnabled", true);
        poseidonCrownMiningFatigueImmunityEnabled = builder.define("miningFatigueImmunityEnabled", true);
        poseidonCrownWaterBreathingEnabled = builder.define("waterBreathingEnabled", true);
        poseidonCrownDolphinsGraceEnabled = builder.define("dolphinsGraceEnabled", true);
        poseidonCrownRegenerationEnabled = builder.define("regenerationEnabled", true);
        poseidonCrownRegenerationLevel = builder.defineInRange("regenerationLevel", 2, 1, 255);
        poseidonCrownStrengthEnabled = builder.define("strengthEnabled", true);
        poseidonCrownStrengthLevel = builder.defineInRange("strengthLevel", 2, 1, 255);
        poseidonCrownSaturationEnabled = builder.define("saturationEnabled", true);
        poseidonCrownFallImmunityEnabled = builder.define("fallImmunityEnabled", true);
        poseidonCrownBonusHealth = builder.defineInRange("bonusHealth", 20.0D, 0.0D, 1000.0D);
        poseidonCrownSubmergedMiningSpeedBonus = builder
                .comment("Submerged mining speed added by Poseidon's Crown (0.8 brings vanilla speed to 1.0)")
                .defineInRange("submergedMiningSpeedBonus", 0.8D, 0.0D, 100.0D);
        poseidonCrownWaterBoostMinUpward = builder.defineInRange("waterBoostMinUpward", 0.9D, 0.0D, 100.0D);
        poseidonCrownWaterBoostMaxUpward = builder.defineInRange("waterBoostMaxUpward", 1.7D, 0.0D, 100.0D);
        poseidonCrownWaterBoostMinChargeSeconds = builder.defineInRange("waterBoostMinChargeSeconds", 0.5D, 0.0D, 60.0D);
        poseidonCrownWaterBoostMaxChargeSeconds = builder.defineInRange("waterBoostMaxChargeSeconds", 2.0D, 0.01D, 60.0D);
        builder.pop();

        builder.push("aresHelmet");
        aresHelmetRegenerationEnabled = builder.define("regenerationEnabled", true);
        aresHelmetRegenerationLevel = builder.defineInRange("regenerationLevel", 1, 1, 255);
        aresHelmetStrengthEnabled = builder.define("strengthEnabled", true);
        aresHelmetStrengthLevel = builder.defineInRange("strengthLevel", 1, 1, 255);
        aresHelmetSpeedEnabled = builder.define("speedEnabled", true);
        aresHelmetSpeedLevel = builder.defineInRange("speedLevel", 1, 1, 255);
        aresHelmetJumpBoostEnabled = builder.define("jumpBoostEnabled", true);
        aresHelmetJumpBoostLevel = builder.defineInRange("jumpBoostLevel", 1, 1, 255);
        aresHelmetLaunchMinChargeSeconds = builder.defineInRange("launchMinChargeSeconds", 0.5D, 0.0D, 60.0D);
        aresHelmetLaunchMaxChargeSeconds = builder.defineInRange("launchMaxChargeSeconds", 2.0D, 0.01D, 60.0D);
        aresHelmetLaunchMinUpwardBoost = builder.defineInRange("launchMinUpwardBoost", 0.9D, 0.0D, 100.0D);
        aresHelmetLaunchMaxUpwardBoost = builder.defineInRange("launchMaxUpwardBoost", 1.7D, 0.0D, 100.0D);
        aresHelmetLaunchMinForwardBoost = builder.defineInRange("launchMinForwardBoost", 0.55D, 0.0D, 100.0D);
        aresHelmetLaunchMaxForwardBoost = builder.defineInRange("launchMaxForwardBoost", 1.1D, 0.0D, 100.0D);
        aresShieldStrengthSeconds = builder.defineInRange("shieldStrengthSeconds", 10.0D, 0.0D, 3600.0D);
        aresShieldStrengthLevel = builder.defineInRange("shieldStrengthLevel", 2, 1, 255);
        aresShieldTotemHealth = builder.defineInRange("shieldTotemHealth", 6.0D, 0.5D, 1000.0D);
        builder.pop();

        builder.push("spearOfAres");
        aresSpearAttackDamageBonus = builder
                .comment("Melee attack damage added by the Spear of Ares")
                .defineInRange("attackDamageBonus", 8.0D, 0.0D, 1000.0D);
        aresSpearProjectileDamage = builder
                .comment("Damage dealt when the thrown Spear of Ares hits an entity")
                .defineInRange("projectileDamage", 8.0D, 0.0D, 1000.0D);
        aresSpearWallImpactDamage = builder
                .comment("Damage dealt to pinned entities when the Spear of Ares hits a wall")
                .defineInRange("wallImpactDamage", 6.0D, 0.0D, 1000.0D);
        aresSpearPinnedEntityDistance = builder
                .comment("Maximum distance entities can be carried by a thrown Spear of Ares")
                .defineInRange("pinnedEntityDistance", 10.0D, 0.0D, 128.0D);
        aresSpearWallSlownessSeconds = builder
                .comment("Duration (in seconds) of Slowness after a pinned entity hits a wall")
                .defineInRange("wallSlownessSeconds", 3.0D, 0.0D, 3600.0D);
        aresSpearThrowCooldownSeconds = builder
                .comment("Cooldown (in seconds) after throwing the Spear of Ares")
                .defineInRange("throwCooldownSeconds", 2.5D, 0.0D, 3600.0D);
        aresSpearAbilityCooldownSeconds = builder
                .comment("Cooldown (in seconds) of the Spear of Ares ground ability")
                .defineInRange("abilityCooldownSeconds", 6.0D, 0.0D, 3600.0D);
        aresSpearAbilityMinimumFallDistance = builder
                .comment("Minimum fall distance required to activate the Spear of Ares ground ability")
                .defineInRange("abilityMinimumFallDistance", 3.0D, 0.0D, 256.0D);
        aresSpearAbilityDamage = builder
                .comment("Damage dealt by the summoned spears from the ground ability")
                .defineInRange("abilityDamage", 15.0D, 0.0D, 1000.0D);
        aresSpearAbilityRadius = builder
                .comment("Radius of the Spear of Ares ground ability")
                .defineInRange("abilityRadius", 3.0D, 0.1D, 128.0D);
        builder.pop();

        builder.push("poppyOfDemeter");
        demeterPoppyRadius = builder
                .comment("Radius in which the Poppy of Demeter searches for growable blocks")
                .defineInRange("growthRadius", 5, 1, 32);
        demeterPoppyGrowthIntervalSeconds = builder
                .comment("Time (in seconds) between growth accelerations")
                .defineInRange("growthIntervalSeconds", 2.0D, 0.2D, 3600.0D);
        demeterPoppyGrowthsPerTarget = builder
                .comment("Number of growth accelerations before the Poppy chooses a different block")
                .defineInRange("growthsPerTarget", 3, 1, 1000);
        builder.pop();

        builder.push("amuletOfHades");
        amuletOfHadesChannelSeconds = builder.defineInRange("channelSeconds", 10.0D, 0.0D, 3600.0D);
        amuletOfHadesCooldownSeconds = builder.defineInRange("cooldownSeconds", 300.0D, 0.0D, 86400.0D);
        builder.pop();

        builder.push("hadesBident");
        hadesBidentSummonChargeSeconds = builder.defineInRange("summonChargeSeconds", 5.0D, 0.0D, 60.0D);
        hadesBidentMaximumMinions = builder.defineInRange("maximumMinions", 3, 1, 100);
        hadesBidentManualAttackDamage = builder.defineInRange("manualAttackDamage", 2.0D, 0.0D, 1000.0D);
        builder.pop();
    }

    public static int secondsToTicks(final double seconds) {
        return Math.max(0, (int) Math.round(seconds * 20.0D));
    }

    static {
        final Pair<OlympusConfig, ModConfigSpec> pair = new ModConfigSpec.Builder().configure(OlympusConfig::new);
        INSTANCE = pair.getLeft();
        SPEC = pair.getRight();
    }

}
