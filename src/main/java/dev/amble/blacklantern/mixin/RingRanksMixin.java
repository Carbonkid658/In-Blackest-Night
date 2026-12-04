package dev.amble.blacklantern.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.amble.blacklantern.BlackPowers;
import dev.amble.core.progression.RingRanks;
import dev.amble.core.ringpowers.LanternCorps;
import dev.amble.core.ringpowers.RingPower;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Black Lanterns rank up like the other corps, and their signature constructs unlock at set ranks. */
@Mixin(RingRanks.class)
public abstract class RingRanksMixin {
    @Unique
    private static Map<RingPower<?>, Integer> blacklantern$gated;

    @Inject(method = "ranked", at = @At("HEAD"), cancellable = true)
    private static void blacklantern$ranked(LanternCorps corps, CallbackInfoReturnable<Boolean> cir) {
        if (corps == LanternCorps.BLACK) cir.setReturnValue(true);
    }

    @ModifyReturnValue(method = "lockedAt", at = @At("RETURN"))
    private static Set<RingPower<?>> blacklantern$gate(Set<RingPower<?>> locked, LanternCorps corps, int rank) {
        if (corps != LanternCorps.BLACK) return locked;
        if (blacklantern$gated == null) {
            blacklantern$gated = Map.of(BlackPowers.HEART_RIP, 2, BlackPowers.DEATH_BOLT, 2, BlackPowers.SHROUD, 2, BlackPowers.SHADOW_STEP, 3, BlackPowers.RING_SWARM, 4);
        }
        Set<RingPower<?>> result = new HashSet<>(locked);
        blacklantern$gated.forEach((power, required) -> {
            if (rank < required) result.add(power);
            else result.remove(power);
        });
        return Set.copyOf(result);
    }
}
