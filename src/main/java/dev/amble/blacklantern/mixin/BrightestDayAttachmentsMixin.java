package dev.amble.blacklantern.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.amble.core.BrightestDayAttachments;
import dev.amble.core.black.BlackSouls;
import dev.amble.core.ringpowers.LanternCorps;
import dev.amble.core.ringpowers.RingPower;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.List;

/** Lends the borrowed constructs to a Black ring once its soul meter has woken, like Red blood does. */
@Mixin(BrightestDayAttachments.class)
public abstract class BrightestDayAttachmentsMixin {
    @ModifyExpressionValue(method = "sync", at = @At(value = "INVOKE",
            target = "Ldev/amble/core/ringpowers/RingPowerRegistry;forCorps(Ldev/amble/core/ringpowers/LanternCorps;Ldev/amble/core/ringpowers/LanternCorps;Ljava/util/Set;)Ljava/util/List;"))
    private static List<RingPower<?>> blacklantern$souls(List<RingPower<?>> available, @Local(argsOnly = true) ServerPlayer player, @Local(argsOnly = true) LanternCorps corps) {
        if (corps != LanternCorps.BLACK || !BlackSouls.awake(player)) return available;
        List<RingPower<?>> lent = new ArrayList<>(available);
        for (RingPower<?> power : BlackSouls.borrowed()) if (!lent.contains(power)) lent.add(power);
        return List.copyOf(lent);
    }
}
