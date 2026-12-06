package dev.amble.core.heart;

import dev.amble.blacklantern.BlackLanternConfig;
import dev.amble.blacklantern.BlackColors;
import dev.amble.blacklantern.BlackLantern;
import dev.amble.core.BrightestDayAttachments;
import dev.amble.core.items.PowerRingItem;
import dev.amble.core.loyalty.RingBonds;
import dev.amble.core.ringpowers.LanternCorps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class BlackHeart {
    public static final ResourceKey<DamageType> SOUL_TORN = ResourceKey.create(Registries.DAMAGE_TYPE, BlackLantern.id("soul_torn"));

    private static final int BLACK = BlackColors.TEXT;
    private static final long RESET_TICKS = 20 * 60 * 5;
    private static final long DEBOUNCE_TICKS = 20;

    private static final class Attempts {
        int count;
        long last;
    }

    private static final Map<UUID, Attempts> ATTEMPTS = new HashMap<>();
    private static final Set<UUID> WARNED = new HashSet<>();

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(BlackHeart::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> WARNED.remove(handler.player.getUUID()));
    }

    public static boolean isBound(Player player, ItemStack ring) {
        return PowerRingItem.getCorps(ring).orElse(null) == LanternCorps.BLACK
                && ring == BrightestDayAttachments.getRing(player)
                && !player.hasInfiniteMaterials();
    }

    public static boolean mayRemove(Player player, ItemStack ring) {
        if (!isBound(player, ring)) return true;
        if (player instanceof ServerPlayer server) attempt(server);
        return false;
    }

    private static void attempt(ServerPlayer black) {
        long now = black.level().getGameTime();
        Attempts attempts = ATTEMPTS.computeIfAbsent(black.getUUID(), uuid -> new Attempts());
        if (now - attempts.last < DEBOUNCE_TICKS) return;
        if (now - attempts.last > RESET_TICKS) attempts.count = 0;
        attempts.last = now;
        attempts.count++;

        ServerLevel level = black.level();
        switch (attempts.count) {
            case 1 -> {
                black.sendSystemMessage(Component.translatable("message.brightestday.black_heart.warning").withStyle(ChatFormatting.BOLD).withColor(BLACK));
                level.playSound(null, black.getX(), black.getY(), black.getZ(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 2.0F, 0.6F);
                souls(level, black, 12);
            }
            case 2 -> {
                black.hurtServer(level, level.damageSources().magic(), ((float) BlackLanternConfig.get().heartWoundDamage));
                black.sendSystemMessage(Component.translatable("message.brightestday.black_heart.wound").withStyle(ChatFormatting.BOLD).withColor(BLACK));
                level.playSound(null, black.getX(), black.getY(), black.getZ(), SoundEvents.WITHER_AMBIENT, SoundSource.PLAYERS, 1.5F, 0.6F);
                souls(level, black, 24);
            }
            default -> tearOut(black);
        }
    }

    private static void tearOut(ServerPlayer black) {
        ATTEMPTS.remove(black.getUUID());
        ItemStack ring = BrightestDayAttachments.getRing(black);
        BrightestDayAttachments.setRing(black, ItemStack.EMPTY);
        RingBonds.release(black.level().getServer(), ring);
        black.drop(ring, true, Prediction.SERVER_ONLY);

        ServerLevel level = black.level();
        level.playSound(null, black.getX(), black.getY(), black.getZ(), SoundEvents.WITHER_DEATH, SoundSource.PLAYERS, 1.0F, 0.8F);
        souls(level, black, 48);
        black.hurtServer(level, level.damageSources().source(SOUL_TORN), Float.MAX_VALUE);
    }

    private static void souls(ServerLevel level, ServerPlayer player, int count) {
        level.sendParticles(ParticleTypes.SOUL, player.getX(), player.getY(1.0), player.getZ(), count, 0.3, 0.5, 0.3, 0.05);
    }

    private static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            boolean black = PowerRingItem.getCorps(BrightestDayAttachments.getRing(player)).orElse(null) == LanternCorps.BLACK;
            if (!black) {
                WARNED.remove(player.getUUID());
            } else if (WARNED.add(player.getUUID())) {
                player.sendSystemMessage(Component.translatable("message.brightestday.black_heart.bound").withStyle(ChatFormatting.ITALIC).withColor(BLACK));
            }
        }
    }

    private BlackHeart() {}
}
