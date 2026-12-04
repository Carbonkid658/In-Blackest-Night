package dev.amble.core.black;

import dev.amble.blacklantern.BlackLantern;
import dev.amble.blacklantern.BlackPowers;
import dev.amble.core.BrightestDayAttachments;
import dev.amble.core.items.PowerRingItem;
import dev.amble.core.networking.payloads.s2c.HealBeamS2CPayload;
import dev.amble.core.poses.Poses;
import dev.amble.core.progression.Emotion;
import dev.amble.core.progression.SpectrumMeters;
import dev.amble.core.ringpowers.LanternCorps;
import dev.amble.core.ringpowers.impl.ArmedRingPower;
import dev.amble.core.team.RingDamage;
import dev.amble.core.team.RingTargets;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class LifeDrain {
    public static final double RANGE = 16.0;
    private static final int HIT_INTERVAL = 10;
    private static final float DAMAGE = 2.0F;
    private static final int MOB_CHARGE_PER_DAMAGE = 2;
    private static final int BEARER_DRAIN = 5;
    private static final int COST_PER_SECOND = 10;
    private static final AttributeModifier SLOW = new AttributeModifier(BlackLantern.id("life_drain_slow"), -0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

    private static final int SPECTRUM_DRAIN = 1;

    private static final Map<ServerPlayer, LivingEntity> BEAMS = new HashMap<>();
    private static final Map<UUID, Integer> HALF_POINTS = new HashMap<>();

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(LifeDrain::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            stop(handler.player);
            HALF_POINTS.remove(handler.player.getUUID());
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            BEAMS.clear();
            HALF_POINTS.clear();
        });
    }

    public static void start(ServerPlayer player, LivingEntity target) {
        stop(player);
        BEAMS.put(player, target);
        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && !speed.hasModifier(SLOW.id())) speed.addTransientModifier(SLOW);
        broadcast(player, target.getId());
        player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.0F, 0.6F);
    }

    public static boolean isDraining(ServerPlayer player) {
        return BEAMS.containsKey(player);
    }

    public static void stop(ServerPlayer player) {
        if (BEAMS.remove(player) == null) return;
        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(SLOW.id());
        broadcast(player, HealBeamS2CPayload.NO_TARGET);
    }

    private static void tick(MinecraftServer server) {
        boolean drainTick = server.getTickCount() % 20 == 0;
        for (ServerPlayer player : new ArrayList<>(BEAMS.keySet())) {
            LivingEntity target = BEAMS.get(player);
            boolean selected = ArmedRingPower.selectedConstruct(player).orElse(null) == BlackPowers.LIFE_DRAIN;
            boolean outOfCharge = !PowerRingItem.hasCharge(player)
                    || drainTick && !player.hasInfiniteMaterials() && !PowerRingItem.drainWorn(player, COST_PER_SECOND);
            boolean lost = !target.isAlive() || target.isRemoved() || target.level() != player.level()
                    || target.distanceTo(player) > RANGE || !player.hasLineOfSight(target);
            if (!player.isAlive() || !ArmedRingPower.isArmed(player) && !Poses.channeling(player) || !selected || outOfCharge || lost) {
                stop(player);
                continue;
            }
            if (drainTick && target instanceof ServerPlayer victim) feast(player, victim);
            if (player.tickCount % HIT_INTERVAL != 0) continue;

            ServerLevel level = player.level();
            float before = target.getHealth();
            RingTargets.strike(level, target, RingDamage.source(level, player), DAMAGE);
            float dealt = Math.max(0.0F, before - target.getHealth());
            level.sendParticles(ParticleTypes.SQUID_INK, target.getX(), target.getY(0.6), target.getZ(), 3, 0.2, 0.3, 0.2, 0.01);
            if (target instanceof Player bearer) {
                siphon(player, bearer, BEARER_DRAIN);
            } else if (!BlackThralls.isBoss(target)) {
                BlackLanterns.fuel(player, Math.round(dealt * MOB_CHARGE_PER_DAMAGE));
            }
        }
    }

    private static void feast(ServerPlayer black, ServerPlayer victim) {
        int drained = 0;
        for (Emotion emotion : Emotion.values()) {
            if (SpectrumMeters.get(victim, emotion) <= 0) continue;
            SpectrumMeters.drain(victim, emotion, SPECTRUM_DRAIN);
            drained += SPECTRUM_DRAIN;
        }
        if (drained <= 0) return;
        int halves = HALF_POINTS.getOrDefault(black.getUUID(), 0) + drained;
        HALF_POINTS.put(black.getUUID(), halves % 2);
        BlackLanterns.fuel(black, halves / 2);
    }

    static void siphon(ServerPlayer black, Player bearer, int amount) {
        ItemStack ring = PowerRingItem.getWornRing(bearer);
        LanternCorps corps = PowerRingItem.getCorps(ring).orElse(null);
        if (corps == null || corps == LanternCorps.BLACK || corps == LanternCorps.WHITE || bearer.hasInfiniteMaterials()) return;
        int stolen = Math.min(amount, PowerRingItem.getRingPower(ring));
        if (stolen <= 0) return;
        PowerRingItem.drainRing(ring, stolen);
        if (ring == BrightestDayAttachments.getRing(bearer)) BrightestDayAttachments.setRing(bearer, ring);
        BlackLanterns.fuel(black, stolen);
    }

    private static void broadcast(ServerPlayer player, int targetId) {
        HealBeamS2CPayload payload = new HealBeamS2CPayload(player.getId(), targetId, LanternCorps.BLACK.color());
        ServerPlayNetworking.send(player, payload);
        for (ServerPlayer watcher : PlayerLookup.tracking(player)) {
            if (watcher != player) ServerPlayNetworking.send(watcher, payload);
        }
    }

    private LifeDrain() {}
}
