package dev.amble.blacklantern.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.amble.core.black.BlackSouls;
import dev.amble.core.black.LifeDrain;
import dev.amble.core.ringpowers.RingPower;
import dev.amble.core.ringpowers.impl.ArmedRingPower;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ArmedRingPower.class)
public abstract class ArmedRingPowerMixin {
    /** Draining life keeps the ring raised, like holding a beam. */
    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Ldev/amble/core/sphere/ContainmentSphere;isActive(Lnet/minecraft/server/level/ServerPlayer;)Z"))
    private boolean blacklantern$draining(boolean busy, @Local(argsOnly = true) ServerPlayer player) {
        return busy || LifeDrain.isDraining(player);
    }

    /** Firing a borrowed construct spends souls, like Red spends blood. */
    @WrapOperation(method = "fire", at = @At(value = "INVOKE", target = "Ldev/amble/core/ringpowers/RedBlood;onFired(Lnet/minecraft/server/level/ServerPlayer;Ldev/amble/core/ringpowers/RingPower;)V"))
    private static void blacklantern$spendSouls(ServerPlayer player, RingPower<?> power, Operation<Void> original) {
        original.call(player, power);
        BlackSouls.onFired(player, power);
    }
}
