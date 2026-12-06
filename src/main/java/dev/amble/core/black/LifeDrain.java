package dev.amble.core.black;

import dev.amble.blacklantern.BlackPowers;
import dev.amble.config.BrightestDayConfig;
import dev.amble.core.BrightestDayAttachments;
import dev.amble.core.beams.BeamManager;
import dev.amble.core.items.PowerRingItem;
import dev.amble.core.networking.payloads.s2c.BeamS2CPayload;
import dev.amble.core.poses.Poses;
import dev.amble.core.progression.Emotion;
import dev.amble.core.progression.SpectrumMeters;
import dev.amble.core.ringpowers.LanternCorps;
import dev.amble.core.ringpowers.constructs.ConstructRingPower;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The Death Beam (Life Drain Beam). It is In Brightest Day's Beam power, same look and handling, aimed freely and
 * held down, but every hit withers the target and drains its life into the Black ring.
 */
public final class LifeDrain {
    private static final int HIT_INTERVAL = 5;
    private static final float DAMAGE = 2.0F;
    private static final int WITHER_TICKS = 60;
    private static final int WITHER_AMPLIFIER = 0;
    private static final double PUSH = 0.04;
    private static final int MOB_CHARGE_PER_DAMAGE = 2;
    private static final int BEARER_DRAIN = 5;
    private static final int COST_PER_SECOND = 10;
    private static final int SPECTRUM_DRAIN = 1;

    private static final Map<ServerPlayer, Integer> BEAMS = new HashMap<>();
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

    /** The same reach as the base Beam, so the client draws it exactly where it hits. */
    public static double range() {
        return BeamManager.range();
    }

    public static void start(ServerPlayer player) {
        if (BEAMS.containsKey(player)) return;
        BEAMS.put(player, 0);
        broadcast(player, true);
        player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.0F, 0.6F);
        player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8F, 0.6F);
    }

    public static boolean isDraining(ServerPlayer player) {
        return BEAMS.containsKey(player);
    }

    public static void stop(ServerPlayer player) {
        if (BEAMS.remove(player) == null) return;
        broadcast(player, false);
        player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.8F, 0.6F);
    }

    private static void tick(MinecraftServer server) {
        boolean drainTick = server.getTickCount() % 20 == 0;
        for (ServerPlayer player : new ArrayList<>(BEAMS.keySet())) {
            int age = BEAMS.merge(player, 1, Integer::sum);
            boolean selected = ArmedRingPower.selectedConstruct(player).orElse(null) == BlackPowers.LIFE_DRAIN;
            boolean outOfCharge = !PowerRingItem.hasCharge(player)
                    || drainTick && !player.hasInfiniteMaterials() && !PowerRingItem.drainWorn(player, COST_PER_SECOND);
            if (age > BrightestDayConfig.get().beamMaxTicks || player.isRemoved() || !player.isAlive()
                    || !ArmedRingPower.isArmed(player) && !Poses.channeling(player) || !selected || outOfCharge) {
                stop(player);
                continue;
            }

            ConstructRingPower.Aim aim = ConstructRingPower.aim(player, range());
            Entity hit = aim.entity();
            if (!(hit instanceof LivingEntity target) || !RingTargets.isTarget(player, target) || BlackThralls.ownedBy(target, player) || RisenBearers.isPuppet(target)) continue;

            if (drainTick && target instanceof ServerPlayer victim) feast(player, victim);
            target.push(aim.look().scale(PUSH));
            if (age % 4 == 0) target.needsSync = true;
            if (age % HIT_INTERVAL != 0) continue;

            ServerLevel level = player.level();
            float before = target.getHealth();
            RingTargets.strike(level, target, RingDamage.source(level, player), BlackSouls.damage(player, DAMAGE));
            target.addEffect(new MobEffectInstance(MobEffects.WITHER, WITHER_TICKS, BlackSouls.wither(player, WITHER_AMPLIFIER)), player);
            float dealt = Math.max(0.0F, before - target.getHealth());
            level.sendParticles(ParticleTypes.SQUID_INK, target.getX(), target.getY(0.6), target.getZ(), 3, 0.2, 0.3, 0.2, 0.01);
            if (target instanceof Player bearer) {
                siphon(player, bearer, BEARER_DRAIN);
            } else if (!BlackThralls.isBoss(target) && !BlackThralls.isUndead(target)) {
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

    private static void broadcast(ServerPlayer player, boolean active) {
        BeamS2CPayload payload = new BeamS2CPayload(player.getId(), LanternCorps.BLACK.color(), active);
        ServerPlayNetworking.send(player, payload);
        for (ServerPlayer watcher : PlayerLookup.tracking(player)) {
            if (watcher != player) ServerPlayNetworking.send(watcher, payload);
        }
    }

    private LifeDrain() {}
}
