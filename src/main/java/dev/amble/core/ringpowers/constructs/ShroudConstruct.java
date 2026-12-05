package dev.amble.core.ringpowers.constructs;

import dev.amble.blacklantern.BlackLantern;
import dev.amble.core.black.BlackCooldowns;
import dev.amble.core.black.Shroud;
import dev.amble.core.items.PowerRingItem;
import dev.amble.core.ringpowers.LanternCorps;
import net.minecraft.server.level.ServerPlayer;

import java.util.EnumSet;

public class ShroudConstruct extends ConstructRingPower {
    private static final int USE_COST = 120;
    private static final int CHARGE_TICKS = 8;

    public ShroudConstruct() {
        super(BlackLantern.id("shroud"), EnumSet.of(LanternCorps.BLACK));
    }

    @Override
    public int baseCost() {
        return USE_COST;
    }

    @Override
    public int chargeTicks() {
        return CHARGE_TICKS;
    }

    @Override
    public void fire(ServerPlayer player, int size, int color) {
        if (Shroud.active(player) || !BlackCooldowns.ready(player, Shroud.COOLDOWN)) {
            PowerRingItem.refund(player, this.cost(size));
            return;
        }
        Shroud.raise(player);
    }
}
