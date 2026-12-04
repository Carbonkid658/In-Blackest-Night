package dev.amble.blacklantern.mixin;

import dev.amble.blacklantern.BlackOffers;
import dev.amble.core.progression.RingOffers;
import dev.amble.core.ringpowers.LanternCorps;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RingOffers.class)
public abstract class RingOffersMixin {
    @Inject(method = "forceOffer", at = @At("HEAD"), cancellable = true)
    private static void blacklantern$askBlack(ServerPlayer player, LanternCorps corps, CallbackInfo ci) {
        if (corps != LanternCorps.BLACK) return;
        BlackOffers.offerBlack(player, RingOffers.forge(corps, player), false);
        ci.cancel();
    }
}
