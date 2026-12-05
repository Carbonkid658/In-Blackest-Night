package dev.amble.blacklantern.mixin;

import dev.amble.core.black.LifeDrain;
import dev.amble.core.networking.payloads.c2s.StopBeamC2SPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Letting go of the beam key also ends Life Drain. */
@Mixin(StopBeamC2SPayload.class)
public abstract class StopBeamC2SPayloadMixin {
    @Inject(method = "handle", at = @At("HEAD"))
    private void blacklantern$stopDrain(ServerPlayNetworking.Context context, CallbackInfo ci) {
        LifeDrain.stop(context.player());
    }
}
