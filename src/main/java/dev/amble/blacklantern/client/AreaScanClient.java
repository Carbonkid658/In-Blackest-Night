package dev.amble.blacklantern.client;

import dev.amble.blacklantern.network.AreaScanS2CPayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

import java.util.HashMap;
import java.util.Map;

/** Holds the outlines from the last Area Scan until they fade. Only the scanning player ever receives them. */
public final class AreaScanClient {
    private static final Map<Integer, Integer> GLOWING = new HashMap<>();
    private static int ticksLeft;

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(AreaScanS2CPayload.TYPE, (payload, context) -> {
            GLOWING.clear();
            int count = Math.min(payload.entityIds().size(), payload.colors().size());
            for (int i = 0; i < count; i++) GLOWING.put(payload.entityIds().get(i), payload.colors().get(i));
            ticksLeft = payload.ticks();
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> clear());
        ClientTickEvents.END_CLIENT_TICK.register(AreaScanClient::tick);
    }

    private static void tick(Minecraft client) {
        if (ticksLeft <= 0) return;
        if (client.level == null || --ticksLeft <= 0) clear();
    }

    private static void clear() {
        GLOWING.clear();
        ticksLeft = 0;
    }

    public static boolean glows(Entity entity) {
        return ticksLeft > 0 && GLOWING.containsKey(entity.getId());
    }

    /** The outline colour for a scanned entity, or -1 when it was not scanned. */
    public static int color(Entity entity) {
        if (ticksLeft <= 0) return -1;
        Integer color = GLOWING.get(entity.getId());
        return color == null ? -1 : color;
    }

    private AreaScanClient() {}
}
