package dev.amble.blacklantern.mixin;

import dev.amble.blacklantern.BlackTriggers;
import dev.amble.core.progression.Trigger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Arrays;

/** Appends the Black Lantern's milestone triggers to In Brightest Day's {@link Trigger} enum as it loads. */
@Mixin(Trigger.class)
public abstract class TriggerMixin {
    @Shadow
    @Final
    @Mutable
    private static Trigger[] $VALUES;

    @Invoker("<init>")
    private static Trigger blacklantern$create(String name, int ordinal) {
        throw new AssertionError();
    }

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void blacklantern$extend(CallbackInfo ci) {
        BlackTriggers.RAISE = blacklantern$append("RAISE");
        BlackTriggers.THRALL_KILL = blacklantern$append("THRALL_KILL");
        BlackTriggers.BEARER_KILL = blacklantern$append("BEARER_KILL");
        BlackTriggers.HEART_RIP = blacklantern$append("HEART_RIP");
        BlackTriggers.FEED_FILL = blacklantern$append("FEED_FILL");
        BlackTriggers.FEED_ALL = blacklantern$append("FEED_ALL");
        BlackTriggers.FEED_CHARGE = blacklantern$append("FEED_CHARGE");
        BlackTriggers.GUARDIAN_KILL = blacklantern$append("GUARDIAN_KILL");
    }

    private static Trigger blacklantern$append(String name) {
        Trigger trigger = blacklantern$create(name, $VALUES.length);
        $VALUES = Arrays.copyOf($VALUES, $VALUES.length + 1);
        $VALUES[$VALUES.length - 1] = trigger;
        return trigger;
    }
}
