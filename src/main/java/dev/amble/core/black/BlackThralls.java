package dev.amble.core.black;

import dev.amble.blacklantern.BlackLantern;
import dev.amble.blacklantern.BlackTriggers;
import dev.amble.blacklantern.BlackLanternConfig;
import dev.amble.core.items.PowerRingItem;
import dev.amble.core.progression.Milestone;
import dev.amble.core.progression.RingRanks;
import dev.amble.core.ringpowers.LanternCorps;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalEntityTypeTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class BlackThralls {
    public static final String TAG = "brightestday_thrall";
    public static final int TINT = 0x1A1A1A;
    private static final int PER_RANK = 2;
    private static final int THINK_INTERVAL = 10;
    private static final double FOLLOW_DISTANCE = 6.0;
    private static final double CRUMBLE_DISTANCE = 48.0;
    private static final int COMBAT_MEMORY = 200;
    private static final long FALLEN_WINDOW = 200L;
    private static final double FALLEN_RANGE = 16.0;
    private static final Set<EntityType<?>> BOSSES = Set.of(EntityTypes.WITHER, EntityTypes.ENDER_DRAGON, EntityTypes.WARDEN, EntityTypes.ELDER_GUARDIAN);

    public static final AttachmentType<Integer> MARK =
            AttachmentRegistry.<Integer>builder()
                    .syncWith(ByteBufCodecs.INT, AttachmentSyncPredicate.all())
                    .buildAndRegister(BlackLantern.id("thrall"));

    private static final class Thrall {
        final Mob mob;
        final UUID owner;
        final long createdAt;
        final boolean risen;
        @Nullable LivingEntity order;

        Thrall(Mob mob, UUID owner, long createdAt, boolean risen) {
            this.mob = mob;
            this.owner = owner;
            this.createdAt = createdAt;
            this.risen = risen;
        }
    }

    private record Fallen(EntityType<?> type, Vec3 at, long time, boolean skeletal) {}

    private static final Map<UUID, Thrall> THRALLS = new HashMap<>();
    private static final Map<UUID, Deque<Fallen>> FALLEN = new HashMap<>();

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(BlackThralls::tick);
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity.entityTags().contains(TAG) && !THRALLS.containsKey(entity.getUUID())) entity.discard();
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (THRALLS.remove(entity.getUUID()) != null) return;
            if (entity instanceof ServerPlayer owner) dismissAll(owner.getUUID());
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            for (Thrall thrall : new ArrayList<>(THRALLS.values())) crumble(thrall, false);
            THRALLS.clear();
            FALLEN.clear();
        });
    }

    public static boolean isThrall(@Nullable Entity entity) {
        return entity != null && entity.hasAttached(MARK);
    }

    public static boolean isBoss(Entity entity) {
        return BOSSES.contains(entity.getType()) || entity.getType().builtInRegistryHolder().is(ConventionalEntityTypeTags.BOSSES);
    }

    public static boolean isUndead(Entity entity) {
        return entity.getType().builtInRegistryHolder().is(EntityTypeTags.UNDEAD);
    }

    public static @Nullable ServerPlayer owner(Entity mob) {
        Thrall thrall = THRALLS.get(mob.getUUID());
        if (thrall == null || mob.level().getServer() == null) return null;
        return mob.level().getServer().getPlayerList().getPlayer(thrall.owner);
    }

    public static boolean ownedBy(Entity mob, Entity player) {
        Thrall thrall = THRALLS.get(mob.getUUID());
        return thrall != null && thrall.owner.equals(player.getUUID());
    }

    public static boolean allied(Entity first, Entity second) {
        Thrall a = THRALLS.get(first.getUUID());
        Thrall b = THRALLS.get(second.getUUID());
        if (a != null && b != null) return a.owner.equals(b.owner);
        if (a != null) return a.owner.equals(second.getUUID());
        return b != null && b.owner.equals(first.getUUID());
    }

    /** Extra minions a Black Lantern can hold while their soul meter is at least half full. */
    private static final int EMPOWERED_EXTRA = 2;

    public static int cap(Player player) {
        return PER_RANK * RingRanks.rank(player, LanternCorps.BLACK) + (BlackSouls.empowered(player) ? EMPOWERED_EXTRA : 0);
    }

    public static int count(Player player) {
        int count = 0;
        for (Thrall thrall : THRALLS.values()) if (thrall.owner.equals(player.getUUID()) && !thrall.risen) count++;
        return count;
    }

    public static boolean claimable(Entity entity) {
        return entity instanceof Mob mob && mob.isAlive() && isUndead(mob) && !isBoss(mob) && !isThrall(mob);
    }

    public static int raise(ServerPlayer owner) {
        int free = cap(owner) - count(owner);
        if (free <= 0) return -1;
        double radius = BlackLanternConfig.get().riseRadius;
        ServerLevel level = owner.level();
        List<Mob> found = level.getEntitiesOfClass(Mob.class, owner.getBoundingBox().inflate(radius),
                mob -> claimable(mob) && mob.distanceToSqr(owner) <= radius * radius);
        found.sort(Comparator.comparingDouble(mob -> mob.distanceToSqr(owner)));
        int claimed = 0;
        for (Mob mob : found) {
            if (claimed >= free) break;
            claim(owner, mob);
            claimed++;
        }
        if (claimed < free && RingRanks.rank(owner, LanternCorps.BLACK) >= RingRanks.MAX_RANK) claimed += raiseFallen(owner, free - claimed);
        if (claimed > 0) RingRanks.fire(owner, BlackTriggers.RAISE, Milestone.Context.NONE, claimed);
        return claimed;
    }

    private static void claim(ServerPlayer owner, Mob mob) {
        claim(owner, mob, false);
    }

    static void claim(ServerPlayer owner, Mob mob, boolean risen) {
        mob.setTarget(null);
        mob.setPersistenceRequired();
        mob.addTag(TAG);
        mob.setAttached(MARK, TINT);
        THRALLS.put(mob.getUUID(), new Thrall(mob, owner.getUUID(), owner.level().getGameTime(), risen));
        ServerLevel level = owner.level();
        level.sendParticles(ParticleTypes.SCULK_SOUL, mob.getX(), mob.getY(0.5), mob.getZ(), 12, 0.3, 0.5, 0.3, 0.02);
        level.sendParticles(ParticleTypes.SQUID_INK, mob.getX(), mob.getY(0.5), mob.getZ(), 8, 0.3, 0.5, 0.3, 0.01);
        level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.ZOMBIE_VILLAGER_CONVERTED, SoundSource.HOSTILE, 0.8F, 0.6F);
    }

    public static void fell(ServerPlayer killer, LivingEntity victim) {
        if (victim instanceof Player || isBoss(victim) || isThrall(victim)) return;
        boolean skeletal = victim.getType().builtInRegistryHolder().is(EntityTypeTags.SKELETONS);
        Deque<Fallen> fallen = FALLEN.computeIfAbsent(killer.getUUID(), uuid -> new ArrayDeque<>());
        fallen.addLast(new Fallen(victim.getType(), victim.position(), killer.level().getGameTime(), skeletal));
        while (fallen.size() > RingRanks.MAX_RANK * PER_RANK) fallen.removeFirst();
    }

    private static int raiseFallen(ServerPlayer owner, int free) {
        Deque<Fallen> fallen = FALLEN.get(owner.getUUID());
        if (fallen == null) return 0;
        ServerLevel level = owner.level();
        long now = level.getGameTime();
        int raised = 0;
        while (!fallen.isEmpty() && raised < free) {
            Fallen body = fallen.pollLast();
            if (now - body.time() > FALLEN_WINDOW || body.at().distanceTo(owner.position()) > FALLEN_RANGE) continue;
            EntityType<? extends Mob> type = body.skeletal() ? EntityTypes.SKELETON : EntityTypes.ZOMBIE;
            Mob mob = type.create(level, EntitySpawnReason.MOB_SUMMONED);
            if (mob == null) continue;
            mob.snapTo(body.at().x, body.at().y, body.at().z, owner.getYRot(), 0.0F);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(body.at())), EntitySpawnReason.MOB_SUMMONED, null);
            if (!level.addFreshEntity(mob)) continue;
            claim(owner, mob);
            raised++;
        }
        return raised;
    }

    public static boolean mayTarget(Mob mob, @Nullable LivingEntity target) {
        Thrall thrall = THRALLS.get(mob.getUUID());
        if (thrall == null || target == null) return true;
        if (target.getUUID().equals(thrall.owner) || allied(mob, target)) return false;
        ServerPlayer owner = owner(mob);
        if (owner == null) return false;
        if (target instanceof Player player && !hostilePlayer(owner, player)) return false;
        return target == thrall.order || target == mob.getLastHurtByMob();
    }

    private static boolean hostilePlayer(ServerPlayer owner, Player player) {
        if (!owner.canHarmPlayer(player)) return false;
        return player == recent(owner.getLastHurtByMob(), owner.tickCount - owner.getLastHurtByMobTimestamp())
                || player == recent(owner.getLastHurtMob(), owner.tickCount - owner.getLastHurtMobTimestamp());
    }

    private static @Nullable LivingEntity recent(@Nullable LivingEntity entity, int age) {
        return entity != null && entity.isAlive() && age < COMBAT_MEMORY ? entity : null;
    }

    private static @Nullable LivingEntity order(ServerPlayer owner) {
        LivingEntity attacker = recent(owner.getLastHurtByMob(), owner.tickCount - owner.getLastHurtByMobTimestamp());
        LivingEntity victim = recent(owner.getLastHurtMob(), owner.tickCount - owner.getLastHurtMobTimestamp());
        for (LivingEntity candidate : new LivingEntity[]{attacker, victim}) {
            if (candidate == null || candidate == owner || allied(owner, candidate) || candidate.level() != owner.level()) continue;
            if (candidate instanceof Player player && !hostilePlayer(owner, player)) continue;
            return candidate;
        }
        return null;
    }

    public static void onHurt(LivingEntity victim, @Nullable Player attacker, boolean white) {
        Thrall thrall = THRALLS.get(victim.getUUID());
        if (thrall != null && white) crumble(thrall, true);
    }

    private static void tick(MinecraftServer server) {
        if (THRALLS.isEmpty()) return;
        int interval = 20;
        boolean upkeep = server.getTickCount() % interval == 0;
        boolean think = server.getTickCount() % THINK_INTERVAL == 0;
        if (!upkeep && !think) return;

        Map<UUID, Integer> owned = new HashMap<>();
        for (Thrall thrall : new ArrayList<>(THRALLS.values())) {
            ServerPlayer owner = server.getPlayerList().getPlayer(thrall.owner);
            if (thrall.mob.isRemoved() || !thrall.mob.isAlive()) {
                THRALLS.remove(thrall.mob.getUUID());
                continue;
            }
            if (owner == null || !owner.isAlive() || PowerRingItem.getWornCorps(owner).orElse(null) != LanternCorps.BLACK
                    || !PowerRingItem.hasCharge(owner)) {
                crumble(thrall, true);
                continue;
            }
            owned.merge(thrall.owner, 1, Integer::sum);
            if (think) command(thrall, owner);
        }

        if (!upkeep) return;
        int cost = BlackLanternConfig.get().riseUpkeepPerMinion;
        if (cost <= 0) return;
        owned.forEach((uuid, count) -> {
            ServerPlayer owner = server.getPlayerList().getPlayer(uuid);
            if (owner == null || owner.hasInfiniteMaterials()) return;
            if (!PowerRingItem.drainWorn(owner, count * cost)) dismissAll(uuid);
        });
    }

    private static void command(Thrall thrall, ServerPlayer owner) {
        Mob mob = thrall.mob;
        if (mob.level() != owner.level()) {
            crumble(thrall, true);
            return;
        }
        LivingEntity order = order(owner);
        thrall.order = order;
        LivingEntity current = mob.getTarget();
        if (current != null && !mayTarget(mob, current)) mob.setTarget(null);
        if (order != null && mob.getTarget() == null) mob.setTarget(order);

        double distance = mob.distanceTo(owner);
        if (distance > CRUMBLE_DISTANCE) {
            crumble(thrall, true);
        } else if (mob.getTarget() == null && distance > FOLLOW_DISTANCE) {
            mob.getNavigation().moveTo(owner, 1.2);
        }
    }

    public static void onKill(Mob killer, LivingEntity victim) {
        ServerPlayer owner = owner(killer);
        if (owner == null) return;
        RingRanks.fire(owner, BlackTriggers.THRALL_KILL, Milestone.Context.of(victim));
        BlackLanterns.onThrallKill(owner, victim);
    }

    private static void crumble(Thrall thrall, boolean effects) {
        THRALLS.remove(thrall.mob.getUUID());
        Mob mob = thrall.mob;
        if (effects && mob.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.ASH, mob.getX(), mob.getY(0.5), mob.getZ(), 30, 0.3, 0.6, 0.3, 0.02);
            level.sendParticles(ParticleTypes.SOUL, mob.getX(), mob.getY(0.5), mob.getZ(), 6, 0.2, 0.4, 0.2, 0.03);
            level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.SKELETON_DEATH, SoundSource.HOSTILE, 0.6F, 0.5F);
        }
        mob.discard();
    }

    static void dismiss(Mob mob) {
        Thrall thrall = THRALLS.get(mob.getUUID());
        if (thrall != null) crumble(thrall, true);
    }

    static @Nullable LivingEntity target(Mob mob) {
        Thrall thrall = THRALLS.get(mob.getUUID());
        if (thrall == null) return null;
        return mob.getTarget() != null ? mob.getTarget() : thrall.order;
    }

    public static long latestCreatedAt(UUID owner) {
        long latest = Long.MIN_VALUE;
        for (Thrall thrall : THRALLS.values()) if (thrall.owner.equals(owner)) latest = Math.max(latest, thrall.createdAt);
        return latest;
    }

    public static void dismissLatest(UUID owner) {
        THRALLS.values().stream().filter(thrall -> thrall.owner.equals(owner))
                .max(Comparator.comparingLong(thrall -> thrall.createdAt))
                .ifPresent(thrall -> crumble(thrall, true));
    }

    public static void dismissAll(UUID owner) {
        for (Thrall thrall : new ArrayList<>(THRALLS.values())) {
            if (thrall.owner.equals(owner)) crumble(thrall, true);
        }
        FALLEN.remove(owner);
    }

    private BlackThralls() {}
}
