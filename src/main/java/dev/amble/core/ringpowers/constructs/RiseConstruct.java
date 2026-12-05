package dev.amble.core.ringpowers.constructs;

import dev.amble.blacklantern.BlackColors;
import dev.amble.blacklantern.BlackLantern;
import dev.amble.blacklantern.BlackLanternConfig;
import dev.amble.core.black.BlackThralls;
import dev.amble.core.items.PowerRingItem;
import dev.amble.core.ringpowers.LanternCorps;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.EnumSet;

public class RiseConstruct extends ConstructRingPower {
    private static final int CHARGE_TICKS = 20;

    public RiseConstruct() {
        super(BlackLantern.id("rise"), EnumSet.of(LanternCorps.BLACK));
    }

    @Override
    public int baseCost() {
        return BlackLanternConfig.get().riseCost;
    }

    @Override
    public int chargeTicks() {
        return CHARGE_TICKS;
    }

    @Override
    public void fire(ServerPlayer player, int radius, int color) {
        int raised = BlackThralls.raise(player);
        int black = BlackColors.TEXT;
        if (raised <= 0) {
            PowerRingItem.refund(player, this.cost(radius));
            String reason = raised < 0 ? "message.brightestday.rise.full" : "message.brightestday.rise.none";
            player.sendOverlayMessage(Component.translatable(reason, BlackThralls.cap(player)).withColor(black));
            return;
        }
        ServerLevel level = player.level();
        double reach = BlackLanternConfig.get().riseRadius;
        level.sendParticles(ParticleTypes.SCULK_SOUL, player.getX(), player.getY() + 0.2, player.getZ(), 40, reach / 2, 0.2, reach / 2, 0.02);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WITHER_AMBIENT, SoundSource.PLAYERS, 0.7F, 0.6F);
        player.sendOverlayMessage(Component.translatable("message.brightestday.rise.raised", BlackThralls.count(player), BlackThralls.cap(player)).withColor(black));
    }
}
