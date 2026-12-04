package dev.amble.blacklantern.mixin;

import dev.amble.blacklantern.BlackBattery;
import dev.amble.core.black.BlackHunger;
import dev.amble.core.forge.CentralPowerBattery;
import dev.amble.core.progression.WorldProgress;
import dev.amble.core.ringpowers.LanternCorps;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The Black battery runs on ring charge and fresh deaths instead of an emotion. */
@Mixin(CentralPowerBattery.class)
public abstract class CentralPowerBatteryMixin {
    @Inject(method = "offer", at = @At("HEAD"), cancellable = true)
    private static void blacklantern$offerCharge(ServerLevel level, WorldProgress.Battery battery, Player player, CallbackInfoReturnable<InteractionResult> cir) {
        if (battery.corps() == LanternCorps.BLACK) cir.setReturnValue(BlackBattery.offerCharge(level, battery, player));
    }

    @Inject(method = "sworn", at = @At("HEAD"), cancellable = true)
    private static void blacklantern$needsDeath(ServerLevel level, BlockPos pos, ServerPlayer player, CallbackInfo ci) {
        if (BlackBattery.refuseUnblooded(level, pos)) ci.cancel();
    }

    @Inject(method = "resync", at = @At("HEAD"))
    private static void blacklantern$tainted(ServerLevel level, BlockPos core, ServerPlayer player, LanternCorps corps, CallbackInfo ci) {
        if (corps == LanternCorps.BLACK) BlackHunger.tainted(player);
    }

    @Inject(method = "required", at = @At("HEAD"), cancellable = true)
    private static void blacklantern$required(LanternCorps corps, CallbackInfoReturnable<Boolean> cir) {
        if (corps == LanternCorps.BLACK) cir.setReturnValue(true);
    }

    @Inject(method = "seek", at = @At("HEAD"), cancellable = true)
    private static void blacklantern$noEmotion(ServerLevel level, WorldProgress.Battery battery, ItemEntity item, CallbackInfo ci) {
        if (battery.corps() == LanternCorps.BLACK) ci.cancel();
    }
}
