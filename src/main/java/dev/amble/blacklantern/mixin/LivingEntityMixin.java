package dev.amble.blacklantern.mixin;

import dev.amble.core.black.BlackHunger;
import dev.amble.core.black.BlackLanterns;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true)
    private float blacklantern$blackDamage(float damage, ServerLevel level, DamageSource source) {
        return BlackLanterns.scale((LivingEntity) (Object) this, source, damage);
    }

    @Inject(method = "hurtServer", at = @At("RETURN"))
    private void blacklantern$onHit(ServerLevel level, DamageSource source, float damage, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ()) return;
        BlackLanterns.onHurt((LivingEntity) (Object) this, source);
        BlackHunger.onHurt((LivingEntity) (Object) this, source);
    }
}
