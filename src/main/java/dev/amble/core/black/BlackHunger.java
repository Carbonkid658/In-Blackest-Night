package dev.amble.core.black;

import dev.amble.blacklantern.mixin.EmotionSourcesAccessor;
import dev.amble.blacklantern.BlackTriggers;
import dev.amble.blacklantern.BlackLanternConfig;
import dev.amble.core.BrightestDayAttachments;
import dev.amble.core.items.PowerRingItem;
import dev.amble.core.progression.Emotion;
import dev.amble.core.progression.Milestone;
import dev.amble.core.progression.RingRanks;
import dev.amble.core.ringpowers.CorpsSynergy;
import dev.amble.core.ringpowers.LanternCorps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class BlackHunger {
    private static final long RAGE_MEMORY = 200L;
    private static final long FLEE_MEMORY = 100;
    private static final int BIRTH_PULSE = 30;
    private static final int GIFT_PULSE = 50;
    private static final float SIPHON = 0.1F;
    private static final int ALL_EMOTIONS = (1 << Emotion.values().length) - 1;
    private static final long DAY_TICKS = 24000L;
    private static final Set<EntityType<?>> GREEDY = Set.of(EntityTypes.PILLAGER, EntityTypes.VINDICATOR, EntityTypes.EVOKER,
            EntityTypes.ILLUSIONER, EntityTypes.WITCH);

    public enum Source {
        RAGE(Emotion.RAGE, 2, 4),
        GREED(Emotion.AVARICE, 2, 2),
        FEAR(Emotion.FEAR, 2, 3),
        WILL(Emotion.WILL, 2, 3),
        HOPE(Emotion.HOPE, 3, 2),
        COMPASSION(Emotion.COMPASSION, 2, 3),
        LOVE(Emotion.LOVE, 3, 2),
        LANTERNS(null, 3, 5);

        final @Nullable Emotion emotion;
        final int cap;
        final int rate;

        Source(@Nullable Emotion emotion, int cap, int rate) {
            this.emotion = emotion;
            this.cap = cap;
            this.rate = rate;
        }
    }

    private record Day(long day, int mask) {}

    private record Fed(Entity entity, int color) {}

    private static final Map<UUID, Map<UUID, Long>> ATTACKERS = new HashMap<>();
    private static final Map<UUID, Day> FED = new HashMap<>();
    private static final Set<UUID> FASTING = new HashSet<>();
    private static final Map<UUID, List<Fed>> FEEDING = new HashMap<>();
    private static final int AURA_INTERVAL = 10;

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(BlackHunger::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID uuid = handler.player.getUUID();
            ATTACKERS.remove(uuid);
            FASTING.remove(uuid);
            FEEDING.remove(uuid);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            ATTACKERS.clear();
            FED.clear();
            FASTING.clear();
            FEEDING.clear();
        });
    }

    public static Source[] sources() {
        return Source.values();
    }

    public static @Nullable Source classify(ServerPlayer black, Entity entity) {
        if (entity instanceof Player || !(entity instanceof LivingEntity living) || !living.isAlive() || BlackThralls.isThrall(entity)) return null;
        if (entity.getType() == EntityTypes.RAVAGER) return Source.RAGE;
        if (entity instanceof Mob mob && mob instanceof Enemy && mob.getTarget() == black) return Source.RAGE;
        if (GREEDY.contains(entity.getType()) || entity.getType() == EntityTypes.VILLAGER) return Source.GREED;
        if (EmotionSourcesAccessor.blacklantern$feared().containsKey(living.getUUID()) || fleeing(living)) return Source.FEAR;
        if ((entity.getType() == EntityTypes.IRON_GOLEM || entity.getType() == EntityTypes.WOLF) && ((Mob) entity).getTarget() != null) return Source.WILL;
        if (entity.getType() == EntityTypes.ALLAY) return Source.HOPE;
        if (entity.getType() == EntityTypes.AXOLOTL || entity.getType() == EntityTypes.DOLPHIN) return Source.COMPASSION;
        if (entity instanceof Animal animal && animal.isInLove()) return Source.LOVE;
        return null;
    }

    private static boolean fleeing(LivingEntity living) {
        if (!(living instanceof Animal) && !(living instanceof AbstractVillager)) return false;
        return living.getLastHurtByMob() != null && living.tickCount - living.getLastHurtByMobTimestamp() < FLEE_MEMORY;
    }

    public static void onHurt(LivingEntity victim, DamageSource source) {
        if (!(victim instanceof ServerPlayer black) || !BlackLanterns.wearsBlack(black)) return;
        if (!(source.getEntity() instanceof LivingEntity attacker) || attacker == black || BlackThralls.ownedBy(attacker, black)) return;
        ATTACKERS.computeIfAbsent(black.getUUID(), uuid -> new HashMap<>()).put(attacker.getUUID(), black.level().getGameTime());
    }

    public static void onBirth(ServerLevel level, BlockPos pos) {
        pulse(level, pos, Source.LOVE, BIRTH_PULSE);
    }

    public static void onGift(ServerPlayer giver) {
        pulse(giver.level(), giver.blockPosition(), Source.COMPASSION, GIFT_PULSE);
    }

    private static void pulse(ServerLevel level, BlockPos pos, Source source, int amount) {
        double radius = BlackLanternConfig.get().blackFeedRadius;
        for (ServerPlayer black : level.players()) {
            if (!BlackLanterns.wearsBlack(black) || black.distanceToSqr(Vec3.atCenterOf(pos)) > radius * radius || BlackLanterns.full(black)) continue;
            feed(black, amount, 1 << source.ordinal());
        }
    }

    public static void siphon(ServerPlayer lantern, int gain) {
        if (gain <= 0 || BlackLanterns.wearsBlack(lantern) || PowerRingItem.getWornCorps(lantern).isEmpty()) return;
        int share = Math.max(1, Math.round(gain * SIPHON));
        double radius = BlackLanternConfig.get().blackFeedRadius;
        for (ServerPlayer black : lantern.level().players()) {
            if (!BlackLanterns.wearsBlack(black) || black.distanceToSqr(lantern) > radius * radius || BlackLanterns.full(black)) continue;
            feed(black, share, 0);
            if (BlackLanternConfig.get().blackFeedDrains) drain(lantern, share);
        }
    }

    public static void tainted(ServerPlayer player) {
        FASTING.remove(player.getUUID());
    }

    private static void drain(ServerPlayer lantern, int amount) {
        if (lantern.hasInfiniteMaterials()) return;
        ItemStack ring = PowerRingItem.getWornRing(lantern);
        PowerRingItem.drainRing(ring, amount);
        if (ring == BrightestDayAttachments.getRing(lantern)) BrightestDayAttachments.setRing(lantern, ring);
    }

    private static void feed(ServerPlayer black, int amount, int emotions) {
        if (CorpsSynergy.weakenedByHope(black)) return;
        int before = PowerRingItem.getRingPower(PowerRingItem.getWornRing(black));
        BlackLanterns.fuel(black, amount);
        int gained = PowerRingItem.getRingPower(PowerRingItem.getWornRing(black)) - before;
        if (gained > 0) RingRanks.fire(black, BlackTriggers.FEED_CHARGE, Milestone.Context.NONE, gained);
        if (emotions != 0) fedOn(black, emotions);
        if (FASTING.contains(black.getUUID()) && BlackLanterns.full(black)) {
            FASTING.remove(black.getUUID());
            RingRanks.fire(black, BlackTriggers.FEED_FILL, Milestone.Context.NONE);
        }
        black.level().sendParticles(ParticleTypes.SCULK_SOUL, black.getX(), black.getY(1.2), black.getZ(), 2, 0.3, 0.3, 0.3, 0.01);
    }

    private static void fedOn(ServerPlayer black, int emotions) {
        long day = black.level().getOverworldClockTime() / DAY_TICKS;
        Day current = FED.get(black.getUUID());
        int before = current != null && current.day() == day ? current.mask() : 0;
        int after = before | (emotions & ALL_EMOTIONS);
        if (after == before) return;
        FED.put(black.getUUID(), new Day(day, after));
        if (after == ALL_EMOTIONS) RingRanks.fire(black, BlackTriggers.FEED_ALL, Milestone.Context.NONE);
    }

    private static void tick(MinecraftServer server) {
        int interval = Math.max(20, BlackLanternConfig.get().blackFeedIntervalTicks);
        List<ServerPlayer> blacks = new ArrayList<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (BlackLanterns.wearsBlack(player) && !player.isSpectator()) blacks.add(player);
        }
        FEEDING.keySet().removeIf(uuid -> blacks.stream().noneMatch(player -> player.getUUID().equals(uuid)));
        if (blacks.isEmpty()) return;
        if (server.getTickCount() % AURA_INTERVAL == 0) aura();
        int phase = server.getTickCount() % interval;
        int spacing = Math.max(1, interval / blacks.size());
        for (int i = 0; i < blacks.size(); i++) {
            if (phase == (i * spacing) % interval) sample(blacks.get(i), interval);
        }
    }

    private static void sample(ServerPlayer black, int interval) {
        if (PowerRingItem.getRingPower(PowerRingItem.getWornRing(black)) <= 0) FASTING.add(black.getUUID());
        if (BlackLanterns.full(black) || CorpsSynergy.weakenedByHope(black)) {
            FEEDING.remove(black.getUUID());
            return;
        }

        ServerLevel level = black.level();
        List<Fed> fed = new ArrayList<>();
        double radius = BlackLanternConfig.get().blackFeedRadius;
        long now = level.getGameTime();
        Map<Source, Integer> counts = new EnumMap<>(Source.class);

        Map<UUID, Long> attackers = ATTACKERS.get(black.getUUID());
        if (attackers != null) {
            attackers.values().removeIf(time -> now - time > RAGE_MEMORY);
            counts.put(Source.RAGE, Math.min(Source.RAGE.cap, attackers.size()));
            for (UUID uuid : attackers.keySet()) {
                Entity attacker = level.getEntity(uuid);
                if (attacker != null && fed.size() < Source.RAGE.cap) fed.add(new Fed(attacker, Emotion.RAGE.corps().color()));
            }
        }

        int lanterns = 0;
        for (ServerPlayer other : level.players()) {
            if (lanterns >= Source.LANTERNS.cap) break;
            if (other == black || other.isSpectator() || other.distanceToSqr(black) > radius * radius) continue;
            LanternCorps corps = PowerRingItem.getWornCorps(other).orElse(null);
            if (corps != null && corps != LanternCorps.BLACK) {
                lanterns++;
                fed.add(new Fed(other, corps.color()));
            }
        }
        counts.put(Source.LANTERNS, lanterns);

        int[] open = {openSlots(counts)};
        level.getEntities(black, black.getBoundingBox().inflate(radius), entity -> {
            if (open[0] <= 0) return false;
            Source source = classify(black, entity);
            if (source == null || entity.distanceToSqr(black) > radius * radius) return false;
            int count = counts.getOrDefault(source, 0);
            if (count >= source.cap) return false;
            counts.put(source, count + 1);
            if (source.emotion != null) fed.add(new Fed(entity, source.emotion.corps().color()));
            if (count + 1 >= source.cap) open[0]--;
            return false;
        });

        if (fed.isEmpty()) FEEDING.remove(black.getUUID());
        else FEEDING.put(black.getUUID(), List.copyOf(fed));

        int seconds = interval / 20;
        int total = 0;
        int emotions = 0;
        for (Map.Entry<Source, Integer> entry : counts.entrySet()) {
            if (entry.getValue() <= 0) continue;
            total += entry.getValue() * entry.getKey().rate * seconds;
            if (entry.getKey().emotion != null) emotions |= 1 << entry.getKey().ordinal();
        }
        if (total > 0) feed(black, total, emotions);
        if (lanterns > 0 && BlackLanternConfig.get().blackFeedDrains) {
            for (ServerPlayer other : level.players()) {
                if (other == black || other.distanceToSqr(black) > radius * radius) continue;
                LanternCorps corps = PowerRingItem.getWornCorps(other).orElse(null);
                if (corps != null && corps != LanternCorps.BLACK) drain(other, Source.LANTERNS.rate);
            }
        }
    }

    private static void aura() {
        for (List<Fed> fed : FEEDING.values()) {
            for (Fed source : fed) {
                Entity entity = source.entity();
                if (!entity.isAlive() || !(entity.level() instanceof ServerLevel level)) continue;
                DustParticleOptions dust = new DustParticleOptions(source.color(), 1.0F);
                // Only Black Lanterns can see who is being fed on.
                for (ServerPlayer viewer : level.players()) {
                    if (!BlackLanterns.wearsBlack(viewer) || viewer.distanceToSqr(entity) > BlackLanternConfig.get().blackFeedParticleRange * BlackLanternConfig.get().blackFeedParticleRange) continue;
                    level.sendParticles(viewer, dust, false, false, entity.getX(), entity.getY(0.6), entity.getZ(),
                            3, entity.getBbWidth() * 0.4, entity.getBbHeight() * 0.3, entity.getBbWidth() * 0.4, 0.0);
                }
            }
        }
    }

    private static int openSlots(Map<Source, Integer> counts) {
        int open = 0;
        for (Source source : Source.values()) {
            if (source != Source.LANTERNS && counts.getOrDefault(source, 0) < source.cap) open++;
        }
        return open;
    }

    private BlackHunger() {}
}
