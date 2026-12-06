package dev.amble.core.black;

import dev.amble.blacklantern.BlackColors;
import dev.amble.blacklantern.BlackLantern;
import com.mojang.serialization.Codec;
import dev.amble.core.attacks.area.BarrageManager;
import dev.amble.core.attacks.weapon.TurretManager;
import dev.amble.core.ringpowers.LanternCorps;
import dev.amble.core.ringpowers.RingPower;
import dev.amble.core.ringpowers.RingPowerRegistry;
import dev.amble.core.shields.ShieldManager;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The Black Lantern's answer to Red blood: a soul meter filled by kills instead of damage.
 * Once it reaches {@link #AWAKEN} the ring lends the borrowed constructs, and they stay until the meter runs dry.
 */
public final class BlackSouls {
    public static final int MAX = 100;
    public static final int AWAKEN = 30;
    private static final int PER_KILL = 10;
    private static final int PER_PLAYER_KILL = 25;
    private static final int DRAIN_PER_SECOND = 1;
    private static final int FIRE_COST = 1;
    private static final long IDLE_TICKS = 20L * 60L * 5L;

    public static final AttachmentType<Integer> SOULS =
            AttachmentRegistry.<Integer>builder()
                    .initializer(() -> 0)
                    .persistent(Codec.INT)
                    .syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.targetOnly())
                    .buildAndRegister(BlackLantern.id("black_souls"));

    private static final Map<UUID, Long> LAST_FED = new HashMap<>();
    private static final Set<UUID> AWAKE = new HashSet<>();

    private static final List<RingPower<?>> BORROWED = List.of(RingPowerRegistry.PIERCING_LANCE,RingPowerRegistry.BLAST, RingPowerRegistry.CHAIN_BOLT, RingPowerRegistry.BOOMERANG_DISC, RingPowerRegistry.RAPID_BARRAGE,
            RingPowerRegistry.NOVA_BURST, RingPowerRegistry.GROUND_SLAM, RingPowerRegistry.AREA_SHIELD,
            RingPowerRegistry.DRILL, RingPowerRegistry.CONSTRUCT_HORSE, RingPowerRegistry.TOOL_FORGE, RingPowerRegistry.HAND);

    public static List<RingPower<?>> borrowed() {
        return BORROWED;
    }

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(BlackSouls::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            LAST_FED.clear();
            AWAKE.clear();
        });
    }

    /** At or above this many souls the base Black powers are empowered (half the meter). */
    public static final int EMPOWER = MAX / 2;
    public static final float EMPOWERED_DAMAGE = 1.5F;

    /** Whether the bearer's soul meter is at least half full, which buffs the base Black powers (not the borrowed ones). */
    public static boolean empowered(Player player) {
        return get(player) >= EMPOWER && BlackLanterns.wearsBlack(player);
    }

    public static float damage(Player player, float base) {
        return empowered(player) ? base * EMPOWERED_DAMAGE : base;
    }

    /** Wither amplifier for a base Black power: one level higher while empowered. */
    public static int wither(Player player, int base) {
        return empowered(player) ? base + 1 : base;
    }

    public static int get(Player player) {
        return player.getAttachedOrElse(SOULS, 0);
    }

    /** Whether the borrowed constructs are lent right now: the meter has passed {@link #AWAKEN} and not yet run dry. */
    public static boolean awake(Player player) {
        int souls = get(player);
        if (souls <= 0) return false;
        if (souls >= AWAKEN) AWAKE.add(player.getUUID());
        return AWAKE.contains(player.getUUID());
    }

    public static boolean isBorrowed(RingPower<?> power) {
        return borrowed().contains(power);
    }

    /** A kill by the bearer, or half a kill by one of their thralls. */
    public static void onKill(ServerPlayer player, LivingEntity victim, float share) {
        if (!BlackLanterns.wearsBlack(player)) return;
        int gained = Math.max(1, Math.round((victim instanceof Player ? PER_PLAYER_KILL : PER_KILL) * share));
        LAST_FED.put(player.getUUID(), player.level().getGameTime());
        set(player, Math.min(MAX, get(player) + gained));
    }

    public static void onFired(ServerPlayer player, RingPower<?> power) {
        if (!isBorrowed(power) || !BlackLanterns.wearsBlack(player)) return;
        spend(player, FIRE_COST);
    }

    private static void spend(ServerPlayer player, int amount) {
        int next = Math.max(0, get(player) - amount);
        set(player, next);
        if (next == 0) shatter(player);
    }

    private static void set(ServerPlayer player, int amount) {
        if (amount == get(player)) return;
        if (amount <= 0) player.removeAttached(SOULS);
        else player.setAttached(SOULS, amount);
    }

    private static boolean sustaining(ServerPlayer player) {
        UUID id = player.getUUID();
        return ShieldManager.latestCreatedAt(id) != Long.MIN_VALUE || TurretManager.latestCreatedAt(id) != Long.MIN_VALUE || BarrageManager.isFiring(player);
    }

    private static void shatter(ServerPlayer player) {
        boolean any = AWAKE.remove(player.getUUID()) && sustaining(player);
        BarrageManager.stop(player);
        ShieldManager.dismissAll(player.getUUID());
        TurretManager.dismissAll(player.getUUID());
        if (!any) return;
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.0F, 0.6F);
        player.sendOverlayMessage(Component.translatable("message.brightestday.souls.dry").withColor(BlackColors.TEXT));
    }

    private static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0) return;
        long now = server.overworld().getGameTime();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (get(player) <= 0) continue;
            if (!BlackLanterns.wearsBlack(player)) {
                set(player, 0);
                shatter(player);
                continue;
            }
            long fed = LAST_FED.computeIfAbsent(player.getUUID(), id -> now);
            if (now - fed > IDLE_TICKS) {
                set(player, 0);
                shatter(player);
                continue;
            }
            if (awake(player) && sustaining(player)) spend(player, DRAIN_PER_SECOND);
        }
        LAST_FED.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
        AWAKE.removeIf(id -> server.getPlayerList().getPlayer(id) == null);
    }

    private BlackSouls() {}
}
