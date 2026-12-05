package dev.amble.blacklantern.mixin;

import dev.amble.core.attacks.weapon.TurretManager;
import dev.amble.core.black.BlackThralls;
import dev.amble.core.black.LifeDrain;
import dev.amble.core.drill.PlacedDrillManager;
import dev.amble.core.glide.GlideManager;
import dev.amble.core.gravity.GravityBallManager;
import dev.amble.core.visuals.Insignia;
import dev.amble.core.light.LightOrbManager;
import dev.amble.core.attacks.utility.LumberjackManager;
import dev.amble.core.magnet.MagnetManager;
import dev.amble.core.mounts.ConstructMounts;
import dev.amble.core.attacks.utility.OreProbeManager;
import dev.amble.core.ringpowers.constructs.ConstructDismissal;
import dev.amble.core.ringpowers.constructs.ConstructTools;
import dev.amble.core.rings.ConstructRings;
import dev.amble.core.sculpt.SculptManager;
import dev.amble.core.shields.ShieldManager;
import dev.amble.core.sphere.ContainmentSphere;
import dev.amble.core.walls.WallManager;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;
import java.util.stream.LongStream;

/** Risen thralls count as constructs: dismissing the newest construct can send back the newest thrall. */
@Mixin(ConstructDismissal.class)
public abstract class ConstructDismissalMixin {
    @Inject(method = "dismissLatest", at = @At("HEAD"), cancellable = true)
    private static void blacklantern$dismissThrall(ServerPlayer player, CallbackInfo ci) {
        UUID id = player.getUUID();
        long thrall = BlackThralls.latestCreatedAt(id);
        if (thrall == Long.MIN_VALUE) return;
        long newest = LongStream.of(ShieldManager.latestCreatedAt(id), WallManager.latestCreatedAt(id), SculptManager.latestCreatedAt(id),
                LightOrbManager.latestCreatedAt(id), TurretManager.latestCreatedAt(id), GlideManager.latestCreatedAt(id), PlacedDrillManager.latestCreatedAt(id),
                LumberjackManager.latestCreatedAt(id), OreProbeManager.latestCreatedAt(id), ConstructTools.latestCreatedAt(player), ConstructMounts.latestCreatedAt(id),
                ContainmentSphere.latestCreatedAt(player), MagnetManager.latestCreatedAt(player), Insignia.latestCreatedAt(id), ConstructRings.latestCreatedAt(player),
                GravityBallManager.latestCreatedAt(id)).max().getAsLong();
        if (thrall < newest) return;
        BlackThralls.dismissLatest(id);
        ci.cancel();
    }

    @Inject(method = "dismissAll", at = @At("TAIL"))
    private static void blacklantern$dismissAll(ServerPlayer player, CallbackInfo ci) {
        LifeDrain.stop(player);
        BlackThralls.dismissAll(player.getUUID());
    }
}
