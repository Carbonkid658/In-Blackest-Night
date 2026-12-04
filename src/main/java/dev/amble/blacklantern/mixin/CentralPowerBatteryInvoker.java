package dev.amble.blacklantern.mixin;

import dev.amble.core.forge.CentralPowerBattery;
import dev.amble.core.progression.WorldProgress;
import dev.amble.core.ringpowers.LanternCorps;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(CentralPowerBattery.class)
public interface CentralPowerBatteryInvoker {
    @Invoker("bar")
    static void blacklantern$bar(ServerLevel level, WorldProgress.Battery battery) {
        throw new AssertionError();
    }

    @Invoker("announce")
    static void blacklantern$announce(ServerLevel level, BlockPos pos, Component message, LanternCorps corps) {
        throw new AssertionError();
    }

    @Invoker("at")
    static WorldProgress.Battery blacklantern$at(ServerLevel level, BlockPos pos, boolean activeOnly) {
        throw new AssertionError();
    }
}
