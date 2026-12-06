package dev.amble.blacklantern.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.amble.core.ringpowers.CorpsMimicry;
import dev.amble.core.ringpowers.LanternCorps;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.EnumSet;
import java.util.Set;

/** Indigo Lanterns cannot mimic the Black corps: death has no compassion to borrow. */
@Mixin(CorpsMimicry.class)
public abstract class CorpsMimicryMixin {
    @ModifyReturnValue(method = "mimicked", at = @At("RETURN"))
    private static Set<LanternCorps> blacklantern$noBlack(Set<LanternCorps> corps) {
        if (!corps.contains(LanternCorps.BLACK)) return corps;
        Set<LanternCorps> copy = EnumSet.noneOf(LanternCorps.class);
        copy.addAll(corps);
        copy.remove(LanternCorps.BLACK);
        return copy;
    }
}
