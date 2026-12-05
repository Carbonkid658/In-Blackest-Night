package dev.amble.blacklantern.mixin;

import dev.amble.core.heart.BlackHeart;
import dev.amble.core.heart.RedHeart;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A Black ring that has replaced its bearer's heart cannot be taken off. */
@Mixin(RedHeart.class)
public abstract class RedHeartMixin {
    @Inject(method = "mayRemove", at = @At("HEAD"), cancellable = true)
    private static void blacklantern$blackHeart(Player player, ItemStack ring, CallbackInfoReturnable<Boolean> cir) {
        if (!BlackHeart.mayRemove(player, ring)) cir.setReturnValue(false);
    }
}
