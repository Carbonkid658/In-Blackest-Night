package dev.amble.blacklantern.mixin.client;

import dev.amble.blacklantern.client.AreaScanClient;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Entities caught by Area Scan glow, but only on the scanning player's screen. */
@Mixin(Minecraft.class)
public abstract class AreaScanMinecraftMixin {
    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
    private void blacklantern$areaScanGlow(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (AreaScanClient.glows(entity)) cir.setReturnValue(true);
    }
}
