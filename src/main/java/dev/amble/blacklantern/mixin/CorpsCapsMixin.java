package dev.amble.blacklantern.mixin;

import dev.amble.blacklantern.BlackLanternConfig;
import dev.amble.core.progression.CorpsCaps;
import dev.amble.core.ringpowers.LanternCorps;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CorpsCaps.class)
public abstract class CorpsCapsMixin {
    @Inject(method = "cap", at = @At("HEAD"), cancellable = true)
    private static void blacklantern$blackCap(LanternCorps corps, CallbackInfoReturnable<Integer> cir) {
        if (corps == LanternCorps.BLACK) cir.setReturnValue(BlackLanternConfig.get().blackCap);
    }
}
