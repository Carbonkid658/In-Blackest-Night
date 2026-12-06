package dev.amble.core.ringpowers.constructs;

import dev.amble.blacklantern.BlackColors;
import dev.amble.blacklantern.BlackLantern;
import dev.amble.blacklantern.BlackLanternConfig;
import dev.amble.core.black.BlackThralls;
import dev.amble.core.black.RisenBearers;
import dev.amble.core.items.PowerRingItem;
import dev.amble.core.ringpowers.LanternCorps;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;
import java.util.function.Supplier;

public class RiseConstruct extends ConstructRingPower {

    public RiseConstruct() {
        super(BlackLantern.id("rise"), EnumSet.of(LanternCorps.BLACK));
    }

    @Override
    public int baseCost() {
        return BlackLanternConfig.get().riseCost;
    }

    @Override
    public int cooldownTicks(int size) {
        return BlackLanternConfig.get().riseCooldownTicks;
    }

    @Override
    public int chargeTicks() {
        return BlackLanternConfig.get().riseChargeTicks;
    }

    /**
     * Size 1 is Resurrect (raise nearby undead). Sizes 2 and up are the player souls stored in the ring, oldest first.
     * Scrolling past either end wraps around, so the list loops back to Resurrect.
     */
    @Override
    public boolean usesSize() {
        return true;
    }

    @Override
    public int minSize() {
        return 1;
    }

    @Override
    public int maxSize() {
        return 1 + BlackLanternConfig.get().risenMaxStored;
    }

    @Override
    public int maxSize(Player player) {
        return 1 + RisenBearers.stored(player).size();
    }

    @Override
    public int clampSize(Player player, int size) {
        int max = this.maxSize(player);
        if (size > max) return 1;
        if (size < 1) return max;
        return size;
    }

    @Override
    public int cost(int size) {
        return this.baseCost();
    }

    /** Set by the client entrypoint so the size label can read the local player's stored souls. */
    public static Supplier<@Nullable Player> localPlayer = () -> null;

    @Override
    public Component describeSize(int size) {
        if (size <= 1) return Component.translatable("construct.blacklantern.rise.resurrect").withColor(BlackColors.TEXT);
        Player player = localPlayer.get();
        List<RisenBearers.StoredSoul> souls = player == null ? List.of() : RisenBearers.stored(player);
        int index = size - 2;
        if (index >= souls.size()) return Component.translatable("construct.blacklantern.rise.resurrect").withColor(BlackColors.TEXT);
        return souls.get(index).label();
    }

    @Override
    public void fire(ServerPlayer player, int radius, int color) {
        if (radius > 1) {
            if (!RisenBearers.summon(player, radius - 2)) {
                PowerRingItem.refund(player, this.cost(radius));
                player.sendOverlayMessage(Component.translatable("message.blacklantern.risen.none").withColor(BlackColors.TEXT));
            }
            return;
        }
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
