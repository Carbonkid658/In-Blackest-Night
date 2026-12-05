package dev.amble.core.black;

import dev.amble.blacklantern.BlackColors;
import dev.amble.core.ringpowers.LanternCorps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class BlackCooldowns {
    private static final Map<String, Long> READY_AT = new HashMap<>();

    public static void init() {
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            String prefix = handler.player.getUUID().toString();
            READY_AT.keySet().removeIf(key -> key.startsWith(prefix));
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> READY_AT.clear());
    }

    public static boolean ready(ServerPlayer player, String power) {
        Long at = READY_AT.get(key(player.getUUID(), power));
        long now = player.level().getGameTime();
        if (at == null || now >= at) return true;
        int seconds = (int) Math.ceil((at - now) / 20.0);
        player.sendOverlayMessage(Component.translatable("message.brightestday.black.cooldown", seconds).withColor(BlackColors.TEXT));
        return false;
    }

    public static void start(ServerPlayer player, String power, int ticks) {
        READY_AT.put(key(player.getUUID(), power), player.level().getGameTime() + ticks);
    }

    private static String key(UUID player, String power) {
        return player + power;
    }

    private BlackCooldowns() {}
}
