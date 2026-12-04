package dev.amble.blacklantern.mixin;

import dev.amble.core.black.BlackLanterns;
import dev.amble.core.black.BlackThralls;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public abstract class MobMixin {
    @Inject(method = "setTarget", at = @At("HEAD"), cancellable = true)
    private void blacklantern$blackKinship(@Nullable LivingEntity target, CallbackInfo ci) {
        Mob self = (Mob) (Object) this;
        if (target == null || self.level().isClientSide()) return;
        if (BlackLanterns.ignores(self, target) || !BlackThralls.mayTarget(self, target)) ci.cancel();
    }
}
