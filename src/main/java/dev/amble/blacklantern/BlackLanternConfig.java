package dev.amble.blacklantern;

import me.fzzyhmstrs.fzzy_config.api.ConfigApiJava;
import me.fzzyhmstrs.fzzy_config.api.RegisterType;
import me.fzzyhmstrs.fzzy_config.config.Config;
import me.fzzyhmstrs.fzzy_config.config.ConfigGroup;
import me.fzzyhmstrs.fzzy_config.validation.number.ValidatedDouble;
import me.fzzyhmstrs.fzzy_config.validation.number.ValidatedInt;

public class BlackLanternConfig extends Config {
    private static BlackLanternConfig instance;

    public BlackLanternConfig() {
        super(BlackLantern.id("server"), "", BlackLantern.MOD_ID, "server");
    }

    public ConfigGroup black = new ConfigGroup("black");
    @ValidatedInt.Restrict(min = 1, max = 100)
    public int blackCap = 6;
    @ValidatedInt.Restrict(min = 1, max = 64)
    public int blackSculkPerShard = 2;
    @ValidatedDouble.Restrict(min = 4.0, max = 48.0)
    public double blackFeedRadius = 16.0;
    @ValidatedInt.Restrict(min = 20, max = 1200)
    public int blackFeedIntervalTicks = 100;
    public boolean blackFeedDrains = false;
    @ValidatedInt.Restrict(min = 1, max = 8)
    public int blackUnitedSpectrum = 4;
    @ValidatedInt.Restrict(min = 0, max = 1000)
    public int blackMobKillCharge = 500;
    @ValidatedInt.Restrict(min = 0, max = 5000)
    public int blackPlayerKillCharge = 1000;
    @ValidatedInt.Restrict(min = 1, max = 500)
    public int blackPaidMobKills = 50;
    @ValidatedInt.Restrict(min = 0, max = 3600)
    public int blackKillCooldownSeconds = 120;
    @ValidatedInt.Restrict(min = 0, max = 100)
    public int blackCheatDeathPercentPerRank = 2;
    @ValidatedInt.Restrict(min = 0, max = 86400)
    public int blackCheatDeathCooldownSeconds = 600;
    @ValidatedDouble.Restrict(min = 1.0, max = 100.0)
    public double blackReviveHealth = 6.0;
    public boolean blackWhiteWeakness = true;
    @ValidatedInt.Restrict(min = 0, max = 1000)
    public int blackWhiteDamagePercent = 200;
    public boolean blackBlueWeakness = true;
    @ValidatedInt.Restrict(min = 0, max = 1000)
    public int blackBlueDamagePercent = 150;
    @ValidatedDouble.Restrict(min = 0.0, max = 256.0)
    public double blackFeedParticleRange = 48.0;
    @ValidatedDouble.Restrict(min = 0.0, max = 128.0)
    public double blackKinshipRange = 24.0;
    @ValidatedInt.Restrict(min = 0, max = 1000)
    public int blackGraveHungerSteal = 5;
    @ValidatedDouble.Restrict(min = 0.0, max = 200.0)
    @ConfigGroup.Pop
    public double heartWoundDamage = 12.0;

    public ConfigGroup souls = new ConfigGroup("souls");
    @ValidatedInt.Restrict(min = 10, max = 1000)
    public int soulsMax = 100;
    @ValidatedInt.Restrict(min = 0, max = 1000)
    public int soulsAwaken = 30;
    @ValidatedInt.Restrict(min = 0, max = 1000)
    public int soulsEmpower = 50;
    @ValidatedDouble.Restrict(min = 1.0, max = 10.0)
    public double soulsEmpoweredDamage = 1.5;
    @ValidatedInt.Restrict(min = 0, max = 10)
    public int soulsEmpoweredWither = 1;
    @ValidatedInt.Restrict(min = 0, max = 1000)
    public int soulsPerMobKill = 10;
    @ValidatedInt.Restrict(min = 0, max = 1000)
    public int soulsPerPlayerKill = 25;
    @ValidatedInt.Restrict(min = 0, max = 100)
    public int soulsFireCost = 1;
    @ValidatedInt.Restrict(min = 0, max = 100)
    public int soulsDrainPerSecond = 1;
    @ValidatedInt.Restrict(min = 0, max = 72000)
    @ConfigGroup.Pop
    public int soulsIdleTicks = 6000;

    public ConfigGroup thralls = new ConfigGroup("thralls");
    @ValidatedInt.Restrict(min = 0, max = 20)
    public int thrallsPerRank = 2;
    @ValidatedInt.Restrict(min = 0, max = 20)
    public int thrallsEmpoweredExtra = 2;
    @ValidatedDouble.Restrict(min = 2.0, max = 32.0)
    public double thrallFollowDistance = 6.0;
    @ValidatedDouble.Restrict(min = 8.0, max = 256.0)
    public double thrallCrumbleDistance = 48.0;
    @ValidatedDouble.Restrict(min = 2.0, max = 64.0)
    @ConfigGroup.Pop
    public double thrallHuntRange = 16.0;

    public ConfigGroup risen = new ConfigGroup("risen");
    @ValidatedInt.Restrict(min = 1, max = 50)
    public int risenMaxStored = 9;
    @ValidatedInt.Restrict(min = 0, max = 20)
    public int risenMaxRingless = 3;
    @ValidatedDouble.Restrict(min = 1.0, max = 1024.0)
    public double risenHealth = 20.0;
    @ValidatedDouble.Restrict(min = 0.1, max = 5.0)
    public double risenSpeed = 1.0;
    @ValidatedInt.Restrict(min = 20, max = 2400)
    public int risenPowerIntervalTicks = 120;
    @ValidatedInt.Restrict(min = 0, max = 2400)
    public int risenSapphireExtraTicks = 100;
    @ValidatedDouble.Restrict(min = 1.0, max = 64.0)
    public double risenRedRange = 8.0;
    @ValidatedInt.Restrict(min = 20, max = 2400)
    public int risenRedStrengthTicks = 160;
    @ValidatedDouble.Restrict(min = 1.0, max = 64.0)
    public double risenOrangeRange = 8.0;
    @ValidatedDouble.Restrict(min = 1.0, max = 64.0)
    public double risenYellowRange = 8.0;
    @ValidatedDouble.Restrict(min = 0.0, max = 200.0)
    public double risenYellowDamage = 5.0;
    @ValidatedDouble.Restrict(min = 1.0, max = 64.0)
    public double risenGreenRange = 16.0;
    @ValidatedDouble.Restrict(min = 0.0, max = 200.0)
    public double risenGreenDamage = 4.0;
    @ValidatedDouble.Restrict(min = 1.0, max = 64.0)
    public double risenBlueRange = 12.0;
    @ValidatedDouble.Restrict(min = 0.0, max = 100.0)
    public double risenBlueHeal = 4.0;
    @ValidatedDouble.Restrict(min = 1.0, max = 32.0)
    public double risenBlueFollowDistance = 3.0;
    public boolean risenFlight = true;
    public boolean risenFlightGlow = true;
    public boolean risenContrails = true;
    @ValidatedDouble.Restrict(min = 0.1, max = 3.0)
    public double risenFlySpeed = 0.5;
    @ValidatedInt.Restrict(min = 5, max = 600)
    public int risenReturnSeconds = 60;
    @ValidatedDouble.Restrict(min = 0.0, max = 64.0)
    public double risenIndigoBlinkMin = 4.0;
    @ValidatedDouble.Restrict(min = 4.0, max = 128.0)
    public double risenIndigoBlinkHome = 20.0;
    @ValidatedDouble.Restrict(min = 1.0, max = 64.0)
    @ConfigGroup.Pop
    public double risenSapphireRange = 12.0;

    public ConfigGroup constructs = new ConfigGroup("constructs");
    @ValidatedInt.Restrict(min = 0, max = 5000)
    public int riseCost = 150;
    @ValidatedDouble.Restrict(min = 2.0, max = 32.0)
    public double riseRadius = 7.0;
    @ValidatedInt.Restrict(min = 0, max = 100)
    public int riseUpkeepPerMinion = 1;
    @ValidatedInt.Restrict(min = 0, max = 5000)
    public int heartRipCost = 110;
    @ValidatedInt.Restrict(min = 0, max = 5000)
    public int heartRipRefund = 550;
    @ValidatedInt.Restrict(min = 0, max = 1200)
    public int heartRipCooldownTicks = 160;
    @ValidatedInt.Restrict(min = 0, max = 5000)
    public int deathBoltCost = 60;
    @ValidatedInt.Restrict(min = 0, max = 1200)
    public int deathBoltCooldownTicks = 60;
    @ValidatedDouble.Restrict(min = 4.0, max = 128.0)
    public double deathBoltRange = 48.0;
    @ValidatedDouble.Restrict(min = 0.0, max = 200.0)
    public double deathBoltDamage = 6.0;
    @ValidatedInt.Restrict(min = 0, max = 1200)
    public int deathBoltWitherTicks = 40;
    @ValidatedInt.Restrict(min = 0, max = 10)
    public int deathBoltWitherLevel = 1;
    @ValidatedDouble.Restrict(min = 1.0, max = 16.0)
    public double heartRipRange = 4.5;
    @ValidatedDouble.Restrict(min = 0.0, max = 200.0)
    public double heartRipDamage = 8.0;
    @ValidatedDouble.Restrict(min = 0.0, max = 1.0)
    public double heartRipExecuteBelow = 0.25;
    @ValidatedDouble.Restrict(min = 0.0, max = 1.0)
    public double heartRipExecuteBelowEmpowered = 0.35;
    @ValidatedInt.Restrict(min = 0, max = 1200)
    public int heartRipWitherTicks = 40;
    @ValidatedInt.Restrict(min = 0, max = 10)
    public int heartRipWitherLevel = 1;
    @ValidatedDouble.Restrict(min = 0.0, max = 1.0)
    public double heartRipPlayerDrain = 0.1;
    @ValidatedInt.Restrict(min = 0, max = 5000)
    public int lifeDrainCost = 10;
    @ValidatedInt.Restrict(min = 0, max = 1000)
    public int lifeDrainCostPerSecond = 10;
    @ValidatedDouble.Restrict(min = 0.0, max = 200.0)
    public double lifeDrainDamage = 2.0;
    @ValidatedInt.Restrict(min = 1, max = 40)
    public int lifeDrainHitIntervalTicks = 5;
    @ValidatedInt.Restrict(min = 0, max = 1200)
    public int lifeDrainWitherTicks = 60;
    @ValidatedInt.Restrict(min = 0, max = 10)
    public int lifeDrainWitherLevel = 0;
    @ValidatedInt.Restrict(min = 0, max = 100)
    public int lifeDrainChargePerDamage = 2;
    @ValidatedInt.Restrict(min = 0, max = 1000)
    public int lifeDrainBearerDrain = 5;
    @ValidatedInt.Restrict(min = 0, max = 5000)
    public int shroudCost = 120;
    @ValidatedInt.Restrict(min = 1, max = 50)
    public int shroudHits = 3;
    @ValidatedInt.Restrict(min = 0, max = 50)
    public int shroudEmpoweredExtraHits = 2;
    @ValidatedInt.Restrict(min = 20, max = 2400)
    public int shroudDurationTicks = 120;
    @ValidatedInt.Restrict(min = 0, max = 2400)
    public int shroudCooldownTicks = 300;
    @ValidatedInt.Restrict(min = 0, max = 5000)
    public int swarmCost = 150;
    @ValidatedInt.Restrict(min = 0, max = 2400)
    public int swarmCooldownTicks = 240;
    @ValidatedInt.Restrict(min = 1, max = 30)
    public int swarmDarts = 5;
    @ValidatedInt.Restrict(min = 0, max = 1200)
    public int swarmWitherTicks = 60;
    @ValidatedDouble.Restrict(min = 1.0, max = 64.0)
    public double swarmRetargetRange = 10.0;
    @ValidatedInt.Restrict(min = 0, max = 5000)
    public int areaScanCost = 40;
    @ValidatedInt.Restrict(min = 0, max = 2400)
    public int areaScanCooldownTicks = 300;
    @ValidatedDouble.Restrict(min = 4.0, max = 128.0)
    public double areaScanRadius = 24.0;
    @ValidatedDouble.Restrict(min = 4.0, max = 128.0)
    public double areaScanEmpoweredRadius = 36.0;
    @ValidatedInt.Restrict(min = 20, max = 2400)
    public int areaScanGlowTicks = 200;
    @ValidatedInt.Restrict(min = 0, max = 2400)
    public int riseCooldownTicks = 0;
    @ValidatedInt.Restrict(min = 0, max = 2400)
    public int lifeDrainCooldownTicks = 12;
    @ValidatedInt.Restrict(min = 0, max = 200)
    public int riseChargeTicks = 20;
    @ValidatedInt.Restrict(min = 0, max = 200)
    public int deathBoltChargeTicks = 6;
    @ValidatedInt.Restrict(min = 0, max = 200)
    public int heartRipChargeTicks = 8;
    @ValidatedInt.Restrict(min = 0, max = 200)
    public int shroudChargeTicks = 8;
    @ValidatedInt.Restrict(min = 0, max = 200)
    public int swarmChargeTicks = 10;
    @ValidatedInt.Restrict(min = 0, max = 200)
    @ConfigGroup.Pop
    public int areaScanChargeTicks = 10;

    public ConfigGroup battery = new ConfigGroup("battery");
    @ValidatedInt.Restrict(min = 0, max = 10000)
    public int batteryOfferingCharge = 500;
    @ValidatedInt.Restrict(min = 0, max = 1000)
    public int batteryOfferingHeal = 20;
    @ValidatedInt.Restrict(min = 20, max = 12000)
    public int batteryCeremonyTicks = 600;
    @ValidatedDouble.Restrict(min = 1.0, max = 64.0)
    public double batteryDeathRadius = 8.0;
    @ValidatedInt.Restrict(min = 0, max = 1000)
    @ConfigGroup.Pop
    public int batteryKillHeal = 4;

    public static BlackLanternConfig get() {
        return instance;
    }

    public static void load() {
        instance = ConfigApiJava.registerAndLoadConfig(BlackLanternConfig::new, RegisterType.BOTH);
    }
}
