package dev.amble.blacklantern.mixin;

import dev.amble.core.ringpowers.LanternCorps;
import dev.amble.core.ringpowers.RingPower;
import dev.amble.core.ringpowers.RingPowerRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Black rings get the Ring Compass but not the Lumberjack. */
@Mixin(RingPower.class)
public abstract class RingPowerMixin {
    @Inject(method = "isAvailableTo", at = @At("HEAD"), cancellable = true)
    private void blacklantern$blackArsenal(LanternCorps corps, CallbackInfoReturnable<Boolean> cir) {
        if (corps != LanternCorps.BLACK) return;
        if ((Object) this == RingPowerRegistry.LUMBERJACK) cir.setReturnValue(false);
        else if ((Object) this == RingPowerRegistry.RING_COMPASS) cir.setReturnValue(true);
    }
}
