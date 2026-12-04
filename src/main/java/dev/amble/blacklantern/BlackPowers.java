package dev.amble.blacklantern;

import dev.amble.core.ringpowers.RingPowerRegistry;
import dev.amble.core.ringpowers.constructs.DeathBoltConstruct;
import dev.amble.core.ringpowers.constructs.HeartRipConstruct;
import dev.amble.core.ringpowers.constructs.LifeDrainConstruct;
import dev.amble.core.ringpowers.constructs.RingSwarmConstruct;
import dev.amble.core.ringpowers.constructs.RiseConstruct;
import dev.amble.core.ringpowers.constructs.ShadowStepConstruct;
import dev.amble.core.ringpowers.constructs.ShroudConstruct;

public final class BlackPowers {
    public static final RiseConstruct RISE = RingPowerRegistry.register(new RiseConstruct());
    public static final HeartRipConstruct HEART_RIP = RingPowerRegistry.register(new HeartRipConstruct());
    public static final ShadowStepConstruct SHADOW_STEP = RingPowerRegistry.register(new ShadowStepConstruct());
    public static final LifeDrainConstruct LIFE_DRAIN = RingPowerRegistry.register(new LifeDrainConstruct());
    public static final DeathBoltConstruct DEATH_BOLT = RingPowerRegistry.register(new DeathBoltConstruct());
    public static final ShroudConstruct SHROUD = RingPowerRegistry.register(new ShroudConstruct());
    public static final RingSwarmConstruct RING_SWARM = RingPowerRegistry.register(new RingSwarmConstruct());

    public static void init() {}

    private BlackPowers() {}
}
