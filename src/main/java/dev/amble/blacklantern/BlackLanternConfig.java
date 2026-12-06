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
    public int heartRipCost = 110;
    @ValidatedInt.Restrict(min = 0, max = 5000)
    public int heartRipRefund = 550;
    @ValidatedInt.Restrict(min = 0, max = 1200)
    @ConfigGroup.Pop
    public int heartRipCooldownTicks = 160;

    public static BlackLanternConfig get() {
        return instance;
    }

    public static void load() {
        instance = ConfigApiJava.registerAndLoadConfig(BlackLanternConfig::new, RegisterType.BOTH);
    }
}
