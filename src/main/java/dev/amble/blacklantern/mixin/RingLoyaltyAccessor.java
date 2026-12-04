package dev.amble.blacklantern.mixin;

import dev.amble.core.loyalty.RingLoyalty;
import dev.amble.core.ringpowers.LanternCorps;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Set;

@Mixin(RingLoyalty.class)
public interface RingLoyaltyAccessor {
    @Accessor("GIFTABLE")
    static Set<LanternCorps> blacklantern$giftable() {
        throw new AssertionError();
    }

    @Accessor("SILENT")
    static Set<LanternCorps> blacklantern$silent() {
        throw new AssertionError();
    }
}
