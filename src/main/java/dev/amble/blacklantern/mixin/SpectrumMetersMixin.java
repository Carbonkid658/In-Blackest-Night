package dev.amble.blacklantern.mixin;

import dev.amble.core.black.BlackHunger;
import dev.amble.core.progression.Emotion;
import dev.amble.core.progression.SpectrumMeters;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Every emotion a player gains lets nearby Black Lanterns siphon a share of it. */
@Mixin(SpectrumMeters.class)
public abstract class SpectrumMetersMixin {
    @Unique
    private static int blacklantern$before;

    @Inject(method = "add", at = @At("HEAD"))
    private static void blacklantern$before(ServerPlayer player, Emotion emotion, int amount, CallbackInfo ci) {
        blacklantern$before = SpectrumMeters.get(player, emotion);
    }

    @Inject(method = "add", at = @At("RETURN"))
    private static void blacklantern$siphon(ServerPlayer player, Emotion emotion, int amount, CallbackInfo ci) {
        int gained = SpectrumMeters.get(player, emotion) - blacklantern$before;
        if (gained > 0) BlackHunger.siphon(player, gained);
    }
}
