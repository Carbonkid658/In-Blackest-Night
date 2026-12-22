package dev.amble.core.black;

import dev.amble.blacklantern.BlackMilestones;
import dev.amble.blacklantern.BlackColors;
import dev.amble.blacklantern.BlackLantern;
import dev.amble.blacklantern.BlackBattery;
import dev.amble.blacklantern.BlackTriggers;
import com.mojang.serialization.Codec;
import dev.amble.blacklantern.BlackLanternConfig;
import dev.amble.core.BrightestDayAttachments;
import dev.amble.core.forge.CentralPowerBattery;
import dev.amble.core.heart.BlackHeart;
import dev.amble.core.items.PowerRingItem;
import dev.amble.core.progression.Milestone;
import dev.amble.core.progression.RingRanks;
import dev.amble.core.progression.Trigger;
import dev.amble.core.ringpowers.CorpsSynergy;
import dev.amble.core.ringpowers.LanternCorps;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class BlackLanterns {
    private static final int BLACK = BlackColors.TEXT;
    private static final long PROVOKE_TICKS = 600L;
    private static final float WEAKENED_THRALL_DAMAGE = 0.5F;
    private static final long GRAVE_HUNGER_LOCKOUT = 10L;

    public static final AttachmentType<Long> REVIVED =
            AttachmentRegistry.<Long>builder()
                    .persistent(Codec.LONG)
                    .copyOnDeath()
                    .buildAndRegister(BlackLantern.id("black_revived"));

    private static final class Kills {
        int paid;
        long resumeAt;
    }

    private static final Map<UUID, Kills> KILLS = new HashMap<>();
    private static final Map<UUID, Map<UUID, Long>> PROVOKED = new HashMap<>();
    private static final Map<UUID, Boolean> HALF = new HashMap<>();
    private static final Map<UUID, Map<UUID, Long>> HUNGER = new HashMap<>();

    public static void init() {
        ServerLivingEntityEvents.ALLOW_DEATH.register(BlackLanterns::allowDeath);
        ServerLivingEntityEvents.AFTER_DEATH.register(BlackLanterns::onDeath);
        ServerTickEvents.END_SERVER_TICK.register(BlackLanterns::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID uuid = handler.player.getUUID();
            KILLS.remove(uuid);
            HALF.remove(uuid);
            HUNGER.remove(uuid);
            HUNGER.values().forEach(map -> map.remove(uuid));
            PROVOKED.values().forEach(map -> map.remove(uuid));
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            KILLS.clear();
            PROVOKED.clear();
            HALF.clear();
            HUNGER.clear();
        });
    }

    public static boolean wearsBlack(Player player) {
        return PowerRingItem.getWornCorps(player).orElse(null) == LanternCorps.BLACK;
    }

    public static boolean isBlack(Player player) {
        return wearsBlack(player) && PowerRingItem.hasCharge(player);
    }

    public static void fuel(ServerPlayer player, int amount) {
        ItemStack ring = PowerRingItem.getWornRing(player);
        if (ring.isEmpty() || amount <= 0 || CentralPowerBattery.severed(player.level().getServer(), LanternCorps.BLACK)) return;
        int room = RingRanks.capacity(player, LanternCorps.BLACK) - PowerRingItem.getRingPower(ring);
        if (room <= 0) return;
        PowerRingItem.chargeRing(ring, Math.min(amount, room));
        if (ring == BrightestDayAttachments.getRing(player)) BrightestDayAttachments.setRing(player, ring);
    }

    public static boolean full(ServerPlayer player) {
        return PowerRingItem.getRingPower(PowerRingItem.getWornRing(player)) >= RingRanks.capacity(player, LanternCorps.BLACK);
    }

    public static float scale(LivingEntity victim, DamageSource source, float amount) {
        if (source.getEntity() instanceof Mob mob && BlackThralls.isThrall(mob)) {
            ServerPlayer owner = BlackThralls.owner(mob);
            if (owner != null && CorpsSynergy.weakenedByHope(owner)) amount *= WEAKENED_THRALL_DAMAGE;
        }
        if (!(victim instanceof Player player) || !wearsBlack(player) || !(source.getEntity() instanceof Player attacker) || attacker == victim) return amount;
        return switch (PowerRingItem.getWornCorps(attacker).orElse(LanternCorps.BLACK)) {
            case WHITE -> BlackLanternConfig.get().blackWhiteWeakness ? amount * BlackLanternConfig.get().blackWhiteDamagePercent / 100.0F : amount;
            case BLUE -> BlackLanternConfig.get().blackBlueWeakness ? amount * BlackLanternConfig.get().blackBlueDamagePercent / 100.0F : amount;
            default -> amount;
        };
    }

    public static void onHurt(LivingEntity victim, DamageSource source) {
        RisenBearers.struck(source.getEntity());
        if (!(source.getEntity() instanceof Player attacker)) return;
        BlackThralls.onHurt(victim, attacker, PowerRingItem.getWornCorps(attacker).orElse(null) == LanternCorps.WHITE);
        if (victim instanceof Player bearer && attacker instanceof ServerPlayer black && isBlack(black)) graveHunger(black, bearer);
        if (victim instanceof Mob mob && wearsBlack(attacker) && BlackThralls.isUndead(mob) && !BlackThralls.isThrall(mob)) {
            PROVOKED.computeIfAbsent(mob.getUUID(), uuid -> new HashMap<>()).put(attacker.getUUID(), mob.level().getGameTime() + PROVOKE_TICKS);
        }
    }

    private static void graveHunger(ServerPlayer black, Player bearer) {
        long now = black.level().getGameTime();
        Map<UUID, Long> fed = HUNGER.computeIfAbsent(black.getUUID(), uuid -> new HashMap<>());
        Long last = fed.get(bearer.getUUID());
        if (last != null && now - last < GRAVE_HUNGER_LOCKOUT) return;
        fed.put(bearer.getUUID(), now);
        LifeDrain.siphon(black, bearer, BlackLanternConfig.get().blackGraveHungerSteal);
    }

    public static boolean ignores(Mob mob, @Nullable LivingEntity target) {
        if (!(target instanceof Player player)) return false;
        if (BlackThralls.ownedBy(mob, player)) return true;
        if (!BlackThralls.isUndead(mob) || BlackThralls.isBoss(mob) || !isBlack(player)) return false;
        Map<UUID, Long> provoked = PROVOKED.get(mob.getUUID());
        Long until = provoked == null ? null : provoked.get(player.getUUID());
        return until == null || mob.level().getGameTime() > until;
    }

    private static boolean allowDeath(LivingEntity entity, DamageSource source, float amount) {
        if (!(entity instanceof ServerPlayer player) || !wearsBlack(player) || player.hasInfiniteMaterials()) return true;
        if (source.is(BlackHeart.SOUL_TORN) || source.is(DamageTypes.GENERIC_KILL)) return true;
        ServerLevel level = player.level();
        // Cheat death cooldown: REVIVED holds the game time of the last revive.
        long now = level.getServer().overworld().getGameTime();
        Long last = player.getAttached(REVIVED);
        if (last != null && now >= last && now - last < BlackLanternConfig.get().blackCheatDeathCooldownSeconds * 20L) return true;
        if (CorpsSynergy.weakenedByHope(player)) return true;
        int percent = RingRanks.rank(player, LanternCorps.BLACK) * BlackLanternConfig.get().blackCheatDeathPercentPerRank;
        if (player.getRandom().nextInt(100) >= percent) return true;

        player.setAttached(REVIVED, now);
        player.setHealth(((float) BlackLanternConfig.get().blackReviveHealth));
        player.clearFire();
        level.sendParticles(ParticleTypes.SQUID_INK, player.getX(), player.getY(1.0), player.getZ(), 60, 0.5, 0.9, 0.5, 0.05);
        level.sendParticles(ParticleTypes.SOUL, player.getX(), player.getY(1.0), player.getZ(), 20, 0.4, 0.8, 0.4, 0.05);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.8F, 1.2F);
        player.sendSystemMessage(Component.translatable("message.brightestday.black.rise_again").withStyle(ChatFormatting.BOLD).withColor(BLACK));
        return false;
    }

    private static void onDeath(LivingEntity victim, DamageSource source) {
        ServerPlayer killer = null;
        boolean byThrall = false;
        if (source.getEntity() instanceof ServerPlayer player && player != victim) {
            killer = player;
        } else if (source.getEntity() instanceof Mob mob && BlackThralls.isThrall(mob)) {
            killer = BlackThralls.owner(mob);
            byThrall = true;
            if (killer != null) BlackThralls.onKill(mob, victim);
        }
        if (victim.level() instanceof ServerLevel level) BlackBattery.death(level, victim.position(), killer);
        PROVOKED.remove(victim.getUUID());
        if (killer == null || !wearsBlack(killer)) return;

        BlackThralls.fell(killer, victim);
        BlackMilestones.onKill(killer, victim);
        if (!byThrall) pay(killer, victim, 1.0F);
        if (!byThrall) BlackSouls.onKill(killer, victim, 1.0F);
        if (victim instanceof ServerPlayer slain && slain != killer) {
            bearerKill(killer, slain);
//            RisenBearers.rise(killer, slain);
        }
    }

    static void onThrallKill(ServerPlayer owner, LivingEntity victim) {
        if (!wearsBlack(owner)) return;
        pay(owner, victim, 0.5F);
        BlackSouls.onKill(owner, victim, 0.5F);
        boolean count = HALF.merge(owner.getUUID(), true, (a, b) -> !a);
        if (count) RingRanks.fire(owner, Trigger.KILL, Milestone.Context.of(victim));
    }

    private static void pay(ServerPlayer killer, LivingEntity victim, float share) {
        BlackLanternConfig config = BlackLanternConfig.get();
        int amount;
        if (victim instanceof Player) {
            amount = config.blackPlayerKillCharge;
        } else {
            long now = killer.level().getGameTime();
            Kills kills = KILLS.computeIfAbsent(killer.getUUID(), uuid -> new Kills());
            if (now < kills.resumeAt) return;
            if (kills.resumeAt > 0) {
                kills.resumeAt = 0;
                kills.paid = 0;
            }
            kills.paid++;
            if (kills.paid >= config.blackPaidMobKills) kills.resumeAt = now + config.blackKillCooldownSeconds * 20L;
            amount = config.blackMobKillCharge;
        }
        BlackHunger.tainted(killer);
        fuel(killer, Math.max(1, Math.round(amount * share)));
    }

    private static void bearerKill(ServerPlayer killer, ServerPlayer slain) {
        LanternCorps corps = PowerRingItem.getWornCorps(slain).orElse(null);
        if (corps == null || corps == LanternCorps.BLACK) return;
        RingRanks.fire(killer, BlackTriggers.BEARER_KILL, Milestone.Context.of(slain), corps.ordinal() + 1);
    }

    private static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0) return;
        long now = server.overworld().getGameTime();
        PROVOKED.values().forEach(map -> map.values().removeIf(until -> now > until));
        PROVOKED.values().removeIf(Map::isEmpty);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!isBlack(player)) continue;
            for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(BlackLanternConfig.get().blackKinshipRange),
                    mob -> mob.getTarget() == player && ignores(mob, player))) {
                mob.setTarget(null);
            }
        }
    }

    private BlackLanterns() {}
}
