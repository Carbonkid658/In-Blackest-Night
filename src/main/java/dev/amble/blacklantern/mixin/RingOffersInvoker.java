package dev.amble.blacklantern.mixin;

import dev.amble.core.progression.RingOffers;
import dev.amble.core.ringpowers.LanternCorps;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(RingOffers.class)
public interface RingOffersInvoker {
    @Invoker("accepted")
    static boolean blacklantern$accepted(ServerPlayer player, LanternCorps corps) {
        throw new AssertionError();
    }
}
