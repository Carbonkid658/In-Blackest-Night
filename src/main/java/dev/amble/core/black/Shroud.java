package dev.amble.core.black;

import dev.amble.blacklantern.BlackLanternConfig;
import dev.amble.blacklantern.BlackColors;
import dev.amble.core.items.PowerRingItem;
import dev.amble.core.ringpowers.LanternCorps;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class Shroud {
    public static final String COOLDOWN = "shroud";

    private static final class Cloak {
        int hits = BlackLanternConfig.get().shroudHits;
        final long until;

        Cloak(long until) {
            this.until = until;
        }
    }

    private static final Map<UUID, Cloak> CLOAKS = new HashMap<>();

    public static void init() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(Shroud::allowDamage);
        ServerTickEvents.END_SERVER_TICK.register(Shroud::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> CLOAKS.remove(handler.player.getUUID()));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> CLOAKS.clear());
    }

    public static boolean active(Player player) {
        return CLOAKS.containsKey(player.getUUID());
    }

    public static void raise(ServerPlayer player) {
        Cloak cloak = new Cloak(player.level().getGameTime() + BlackLanternConfig.get().shroudDurationTicks);
        if (BlackSouls.empowered(player)) cloak.hits += BlackLanternConfig.get().shroudEmpoweredExtraHits;
        CLOAKS.put(player.getUUID(), cloak);
        ServerLevel level = player.level();
        level.sendParticles(ParticleTypes.SQUID_INK, player.getX(), player.getY(1.0), player.getZ(), 30, 0.6, 0.9, 0.6, 0.02);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.2F, 0.5F);
    }

    private static boolean allowDamage(LivingEntity entity, DamageSource source, float amount) {
        if (!(entity instanceof ServerPlayer player)) return true;
        Cloak cloak = CLOAKS.get(player.getUUID());
        if (cloak == null || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return true;
        if (source.getEntity() instanceof Player attacker && PowerRingItem.getWornCorps(attacker).orElse(null) == LanternCorps.WHITE) {
            end(player, true);
            return true;
        }
        ServerLevel level = player.level();
        level.sendParticles(ParticleTypes.SQUID_INK, player.getX(), player.getY(0.6), player.getZ(), 12, 0.4, 0.5, 0.4, 0.04);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SCULK_CLICKING, SoundSource.PLAYERS, 1.0F, 0.6F);
        if (--cloak.hits <= 0) end(player, true);
        return false;
    }

    private static void tick(MinecraftServer server) {
        CLOAKS.entrySet().removeIf(entry -> {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null) return true;
            if (player.level().getGameTime() >= entry.getValue().until || !BlackLanterns.wearsBlack(player)) {
                BlackCooldowns.start(player, COOLDOWN, BlackLanternConfig.get().shroudCooldownTicks);
                return true;
            }
            if (player.tickCount % 4 == 0) {
                player.level().sendParticles(ParticleTypes.SMOKE, player.getX(), player.getY(0.5), player.getZ(), 3, 0.5, 0.7, 0.5, 0.01);
            }
            return false;
        });
    }

    private static void end(ServerPlayer player, boolean broken) {
        if (CLOAKS.remove(player.getUUID()) == null) return;
        BlackCooldowns.start(player, COOLDOWN, BlackLanternConfig.get().shroudCooldownTicks);
        if (broken) player.sendOverlayMessage(Component.translatable("message.brightestday.shroud.broken").withColor(BlackColors.TEXT));
    }

    private Shroud() {}
}
