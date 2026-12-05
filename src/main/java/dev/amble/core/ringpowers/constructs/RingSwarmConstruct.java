package dev.amble.core.ringpowers.constructs;

import dev.amble.blacklantern.BlackColors;
import dev.amble.blacklantern.BlackLantern;
import dev.amble.core.black.BlackCooldowns;
import dev.amble.core.black.BlackSwarm;
import dev.amble.core.items.PowerRingItem;
import dev.amble.core.ringpowers.LanternCorps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

import java.util.EnumSet;
import java.util.List;

public class RingSwarmConstruct extends ConstructRingPower {
    private static final String ID = "ring_swarm";
    private static final int USE_COST = 150;
    private static final int CHARGE_TICKS = 10;
    private static final int COOLDOWN_TICKS = 240;

    public RingSwarmConstruct() {
        super(BlackLantern.id(ID), EnumSet.of(LanternCorps.BLACK));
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
        if (!BlackCooldowns.ready(player, ID)) {
            PowerRingItem.refund(player, this.cost(size));
            return;
        }
        List<LivingEntity> targets = BlackSwarm.sight(player);
        if (targets.isEmpty()) {
            PowerRingItem.refund(player, this.cost(size));
            player.sendOverlayMessage(Component.translatable("message.brightestday.ring_swarm.no_target").withColor(BlackColors.TEXT));
            return;
        }
        BlackCooldowns.start(player, ID, COOLDOWN_TICKS);
        BlackSwarm.launch(player, color, targets);
        player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.2F, 0.7F);
        player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.BREEZE_SHOOT, SoundSource.PLAYERS, 0.7F, 0.8F);
    }
}
