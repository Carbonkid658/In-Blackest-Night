package dev.amble.blacklantern;

import dev.amble.core.progression.Trigger;

/**
 * Milestone triggers the Black Lantern adds to In Brightest Day's {@link Trigger} enum.
 * {@code TriggerMixin} appends them when the enum loads and fills in these fields.
 */
public final class BlackTriggers {
    public static Trigger RAISE;
    public static Trigger THRALL_KILL;
    public static Trigger BEARER_KILL;
    public static Trigger HEART_RIP;
    public static Trigger FEED_FILL;
    public static Trigger FEED_ALL;
    public static Trigger FEED_CHARGE;
    public static Trigger GUARDIAN_KILL;

    public static void init() {
        Trigger.values();
    }

    private BlackTriggers() {}
}
