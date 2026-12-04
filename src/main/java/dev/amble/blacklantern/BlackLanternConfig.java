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
    public int blackSculkPerShard = 8;
    public boolean blackSculkSpread = false;
    @ValidatedInt.Restrict(min = 1, max = 1000)
    public int blackSculkCharge = 20;
    @ValidatedInt.Restrict(min = 1, max = 16)
    public int blackSculkBranches = 4;
    @ValidatedInt.Restrict(min = 8, max = 512)
    public int blackSculkRange = 100;
    @ValidatedDouble.Restrict(min = 4.0, max = 48.0)
    public double blackFeedRadius = 16.0;
    @ValidatedInt.Restrict(min = 20, max = 1200)
    public int blackFeedIntervalTicks = 100;
    public boolean blackFeedDrains = false;
    @ValidatedInt.Restrict(min = 0, max = 1000)
    public int blackMobKillCharge = 10;
    @ValidatedInt.Restrict(min = 0, max = 5000)
    public int blackPlayerKillCharge = 100;
    @ValidatedInt.Restrict(min = 1, max = 100)
    public int blackPaidMobKills = 10;
    @ValidatedInt.Restrict(min = 0, max = 3600)
    public int blackKillCooldownSeconds = 300;
    @ValidatedInt.Restrict(min = 0, max = 100)
    @ConfigGroup.Pop
    public int blackCheatDeathPercentPerRank = 2;

    public ConfigGroup constructs = new ConfigGroup("constructs");
    @ValidatedInt.Restrict(min = 0, max = 5000)
    public int riseCost = 150;
    @ValidatedDouble.Restrict(min = 2.0, max = 32.0)
    public double riseRadius = 7.0;
    @ValidatedInt.Restrict(min = 0, max = 100)
    public int riseUpkeepPerMinion = 1;
    @ValidatedInt.Restrict(min = 0, max = 5000)
    public int heartRipCost = 100;
    @ValidatedInt.Restrict(min = 0, max = 5000)
    public int heartRipRefund = 200;
    @ValidatedInt.Restrict(min = 0, max = 1200)
    public int heartRipCooldownTicks = 160;
    @ValidatedInt.Restrict(min = 0, max = 5000)
    public int shadowStepCost = 200;
    @ValidatedDouble.Restrict(min = 4.0, max = 128.0)
    public double shadowStepRange = 32.0;
    @ValidatedInt.Restrict(min = 0, max = 1200)
    @ConfigGroup.Pop
    public int shadowStepCooldownTicks = 100;

    public static BlackLanternConfig get() {
        return instance;
    }

    public static void load() {
        instance = ConfigApiJava.registerAndLoadConfig(BlackLanternConfig::new, RegisterType.BOTH);
    }
}
