package dev.amble.blacklantern.mixin;

import dev.amble.core.ringpowers.LanternCorps;
import dev.amble.core.ringpowers.RingPowerCategory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** In Brightest Day ships the Black corps powerless. This gives its ring power and constructs, but still no lantern. */
@Mixin(LanternCorps.class)
public abstract class LanternCorpsMixin {
    @Inject(method = "hasRingPower", at = @At("HEAD"), cancellable = true)
    private void blacklantern$ringPower(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this == LanternCorps.BLACK) cir.setReturnValue(true);
    }

    @Inject(method = "canUse", at = @At("HEAD"), cancellable = true)
    private void blacklantern$constructs(RingPowerCategory category, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this == LanternCorps.BLACK) cir.setReturnValue(true);
    }
}
