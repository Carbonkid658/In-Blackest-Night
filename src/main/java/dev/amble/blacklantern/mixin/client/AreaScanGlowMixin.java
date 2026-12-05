package dev.amble.blacklantern.mixin.client;

import dev.amble.blacklantern.client.AreaScanClient;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Area Scan outlines take the scanned emotion's colour instead of the entity's team colour. */
@Mixin(Entity.class)
public abstract class AreaScanGlowMixin {
    @Inject(method = "getTeamColor", at = @At("HEAD"), cancellable = true)
    private void blacklantern$scanColor(CallbackInfoReturnable<Integer> cir) {
        Entity entity = (Entity) (Object) this;
        if (!entity.level().isClientSide()) return;
        int color = AreaScanClient.color(entity);
        if (color >= 0) cir.setReturnValue(color);
    }
}
