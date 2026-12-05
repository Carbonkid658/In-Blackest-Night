package dev.amble.blacklantern.mixin;

import dev.amble.core.black.BlackThralls;
import dev.amble.core.black.DarkMatter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "considersEntityAsAlly", at = @At("HEAD"), cancellable = true)
    private void blacklantern$thrallAllies(Entity other, CallbackInfoReturnable<Boolean> cir) {
        if (BlackThralls.allied((Entity) (Object) this, other)) cir.setReturnValue(true);
    }

    @Inject(method = "onBelowWorld", at = @At("HEAD"))
    private void blacklantern$darkMatter(CallbackInfo ci) {
        if ((Object) this instanceof ItemEntity item) DarkMatter.consumed(item);
    }
}
