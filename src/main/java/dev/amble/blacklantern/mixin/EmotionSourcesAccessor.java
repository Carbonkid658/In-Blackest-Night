package dev.amble.blacklantern.mixin;

import dev.amble.core.progression.EmotionSources;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;
import java.util.UUID;

@Mixin(EmotionSources.class)
public interface EmotionSourcesAccessor {
    /** Mobs a Yellow Lantern has frightened, keyed by UUID. Expired entries are swept every tick. */
    @Accessor("FEARED")
    static Map<UUID, ?> blacklantern$feared() {
        throw new AssertionError();
    }
}
