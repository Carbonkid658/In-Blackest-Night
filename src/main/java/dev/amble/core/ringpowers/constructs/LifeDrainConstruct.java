package dev.amble.core.ringpowers.constructs;

import dev.amble.blacklantern.BlackLantern;
import dev.amble.core.black.LifeDrain;
import dev.amble.core.ringpowers.LanternCorps;
import net.minecraft.server.level.ServerPlayer;

import java.util.EnumSet;

public class LifeDrainConstruct extends ConstructRingPower {
    private static final int USE_COST = 10;

    public LifeDrainConstruct() {
        super(BlackLantern.id("life_drain"), EnumSet.of(LanternCorps.BLACK));
    }

    @Override
    public int baseCost() {
        return USE_COST;
    }

    @Override
    public boolean sustained() {
        return true;
    }

    @Override
    public int cooldownTicks(int size) {
        return 12;
    }

    @Override
    public void fire(ServerPlayer player, int size, int color) {
        LifeDrain.start(player);
    }
}
