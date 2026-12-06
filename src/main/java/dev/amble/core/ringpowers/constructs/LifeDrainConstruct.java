package dev.amble.core.ringpowers.constructs;

import dev.amble.blacklantern.BlackLanternConfig;
import dev.amble.blacklantern.BlackLantern;
import dev.amble.core.black.LifeDrain;
import dev.amble.core.ringpowers.LanternCorps;
import net.minecraft.server.level.ServerPlayer;

import java.util.EnumSet;

public class LifeDrainConstruct extends ConstructRingPower {

    public LifeDrainConstruct() {
        super(BlackLantern.id("life_drain"), EnumSet.of(LanternCorps.BLACK));
    }

    @Override
    public int baseCost() {
        return BlackLanternConfig.get().lifeDrainCost;
    }

    @Override
    public boolean sustained() {
        return true;
    }

    @Override
    public int cooldownTicks(int size) {
        return BlackLanternConfig.get().lifeDrainCooldownTicks;
    }

    @Override
    public void fire(ServerPlayer player, int size, int color) {
        LifeDrain.start(player);
    }
}
