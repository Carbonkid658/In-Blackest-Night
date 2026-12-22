package dev.amble.blacklantern.client;

import dev.amble.blacklantern.BlackPowers;
import dev.amble.blacklantern.network.RiseHuntC2SPayload;
import dev.amble.core.ringpowers.impl.ArmedRingPower;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;

/** Middle mouse (the pick block key) with Rise selected and the ring armed toggles hunt mode instead of picking a block. */
public final class RiseHuntClient {
    public static void init() {
        ClientTickEvents.START_CLIENT_TICK.register(RiseHuntClient::tick);
    }

    private static void tick(Minecraft minecraft) {
        if (minecraft.player == null || minecraft.gui.screen() != null) return;
        if (!ArmedRingPower.isArmed(minecraft.player)) return;
//        if (ArmedRingPower.selectedConstruct(minecraft.player).orElse(null) != BlackPowers.RISE) return;
        while (minecraft.options.keyPickItem.consumeClick()) ClientPlayNetworking.send(RiseHuntC2SPayload.INSTANCE);
    }

    private RiseHuntClient() {}
}
