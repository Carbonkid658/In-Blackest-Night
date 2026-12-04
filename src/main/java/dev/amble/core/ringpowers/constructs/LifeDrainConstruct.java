package dev.amble.core.ringpowers.constructs;

import dev.amble.blacklantern.BlackLantern;
import dev.amble.core.black.BlackThralls;
import dev.amble.core.black.LifeDrain;
import dev.amble.core.items.PowerRingItem;
import dev.amble.core.ringpowers.LanternCorps;
import dev.amble.core.team.RingTargets;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.EnumSet;

public class LifeDrainConstruct extends ConstructRingPower {
    private static final int USE_COST = 10;
    private static final int CHARGE_TICKS = 6;

    public LifeDrainConstruct() {
        super(BlackLantern.id("life_drain"), EnumSet.of(LanternCorps.BLACK));
    }

    @Override
    public int useCost() {
        return USE_COST;
    }

    @Override
    public int chargeTicks() {
        return CHARGE_TICKS;
    }

    @Override
    public boolean sustained() {
        return true;
    }

    @Override
    public void fire(ServerPlayer player, int size, int color) {
        if (!(aim(player, LifeDrain.RANGE).entity() instanceof LivingEntity target) || !RingTargets.isTarget(player, target)) {
            PowerRingItem.refund(player, this.cost(size));
            player.sendOverlayMessage(Component.translatable("message.brightestday.life_drain.no_target").withColor(LanternCorps.BLACK.color()));
            return;
        }
        if (BlackThralls.isUndead(target)) {
            PowerRingItem.refund(player, this.cost(size));
            player.sendOverlayMessage(Component.translatable("message.brightestday.life_drain.lifeless").withColor(LanternCorps.BLACK.color()));
            return;
        }
        LifeDrain.start(player, target);
    }
}
