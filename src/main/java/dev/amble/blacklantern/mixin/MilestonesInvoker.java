package dev.amble.blacklantern.mixin;

import dev.amble.core.progression.Milestone;
import dev.amble.core.progression.Milestones;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Milestones.class)
public interface MilestonesInvoker {
    @Invoker("add")
    static void blacklantern$add(Milestone milestone) {
        throw new AssertionError();
    }

    @Invoker("register")
    static Milestone blacklantern$register(Milestone milestone) {
        throw new AssertionError();
    }
}
