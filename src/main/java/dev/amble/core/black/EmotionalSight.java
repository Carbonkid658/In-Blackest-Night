package dev.amble.core.black;

import dev.amble.core.items.PowerRingItem;
import dev.amble.core.ringpowers.LanternCorps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

public final class EmotionalSight {

    public record Reading(int color, Component line) {}

    public static @Nullable Reading read(ServerPlayer black, Entity entity) {
        if (entity instanceof Player other) {
            LanternCorps corps = PowerRingItem.getWornCorps(other).orElse(null);
            if (corps == null || corps == LanternCorps.BLACK) return null;
            return new Reading(corps.color(), Component.translatable("scan.brightestday.black.lantern", corps.displayName()).withColor(corps.color()));
        }
        BlackHunger.Source source = BlackHunger.classify(black, entity);
        if (source == null || source.emotion == null) {
            return new Reading(LanternCorps.BLACK.color(), Component.translatable("scan.brightestday.black.empty").withColor(0x808080));
        }
        int color = source.emotion.corps().color();
        Component emotion = Component.translatable("emotion.brightestday." + source.emotion.getSerializedName());
        return new Reading(color, Component.translatable("scan.brightestday.black.feeds", emotion).withColor(color));
    }

    private EmotionalSight() {}
}
