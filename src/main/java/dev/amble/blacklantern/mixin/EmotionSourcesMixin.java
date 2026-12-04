package dev.amble.blacklantern.mixin;

import dev.amble.core.black.BlackHunger;
import dev.amble.core.progression.EmotionSources;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EmotionSources.class)
public abstract class EmotionSourcesMixin {
    @Inject(method = "onGift", at = @At("HEAD"))
    private static void blacklantern$gift(ServerPlayer giver, Player receiver, CallbackInfo ci) {
        BlackHunger.onGift(giver);
    }
}
