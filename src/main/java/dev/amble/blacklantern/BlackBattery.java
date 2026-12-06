package dev.amble.blacklantern;

import dev.amble.blacklantern.mixin.CentralPowerBatteryInvoker;
import dev.amble.core.items.PowerRingItem;
import dev.amble.core.progression.WorldProgress;
import dev.amble.core.ringpowers.LanternCorps;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/** The Black battery's own rules: fed with ring charge and deaths instead of emotion, and lit only right after a death. */
public final class BlackBattery {


    private static final Map<BlockPos, Long> DEATHS = new HashMap<>();

    public static void init() {
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> DEATHS.clear());
    }

    public static InteractionResult offerCharge(ServerLevel level, WorldProgress.Battery battery, Player player) {
        if (!PowerRingItem.consumeCharge(player, BlackLanternConfig.get().batteryOfferingCharge)) {
            player.sendOverlayMessage(Component.translatable("message.brightestday.battery.black_offer_empty", BlackLanternConfig.get().batteryOfferingCharge).withColor(battery.corps().color()));
            return InteractionResult.FAIL;
        }
        heal(level, battery, BlackLanternConfig.get().batteryOfferingHeal);
        level.sendParticles(ParticleTypes.SCULK_SOUL, player.getX(), player.getY(1.0), player.getZ(), 20, 0.4, 0.6, 0.4, 0.02);
        level.playSound(null, battery.pos(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.BLOCKS, 1.2F, 0.6F);
        return InteractionResult.SUCCESS_SERVER;
    }

    private static void heal(ServerLevel level, WorldProgress.Battery battery, int amount) {
        WorldProgress.Battery healed = battery.withHealth(battery.health() + amount);
        WorldProgress.update(level.getServer(), state -> state.withBattery(healed));
        CentralPowerBatteryInvoker.blacklantern$bar(level, healed);
    }

    public static void death(ServerLevel level, Vec3 at, @Nullable ServerPlayer killer) {
        if (level.dimension() != Level.OVERWORLD) return;
        for (WorldProgress.Battery battery : WorldProgress.get(level.getServer()).batteries()) {
            if (battery.corps() != LanternCorps.BLACK || Vec3.atCenterOf(battery.pos()).distanceTo(at) > BlackLanternConfig.get().batteryDeathRadius) continue;
            DEATHS.put(battery.pos(), level.getGameTime());
            if (!battery.lit()) {
                level.playSound(null, battery.pos(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.BLOCKS, 2.0F, 0.8F);
                level.sendParticles(ParticleTypes.SCULK_SOUL, battery.pos().getX() + 0.5, battery.pos().getY() + 0.5, battery.pos().getZ() + 0.5, 4, 0.4, 0.4, 0.4, 0.01);
            }
            if (killer != null && PowerRingItem.getWornCorps(killer).orElse(null) == LanternCorps.BLACK
                    && battery.health() > 0 && battery.health() < WorldProgress.Battery.MAX_HEALTH) {
                heal(level, battery, BlackLanternConfig.get().batteryKillHeal);
                level.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y + 0.5, at.z, 6, 0.3, 0.3, 0.3, 0.02);
            }
        }
    }

    /** Whether something died near this battery recently enough to light it. */
    public static boolean blooded(ServerLevel level, BlockPos pos) {
        Long last = DEATHS.get(pos);
        return last != null && level.getGameTime() - last <= ((long) BlackLanternConfig.get().batteryCeremonyTicks);
    }

    /** Called when someone swears at an unlit Black battery. Returns true when it refused because nothing has died there. */
    public static boolean refuseUnblooded(ServerLevel level, BlockPos pos) {
        WorldProgress.Battery battery = CentralPowerBatteryInvoker.blacklantern$at(level, pos, false);
        if (battery == null || battery.corps() != LanternCorps.BLACK || battery.lit() || blooded(level, battery.pos())) return false;
        CentralPowerBatteryInvoker.blacklantern$announce(level, battery.pos(), Component.translatable("message.brightestday.battery.black_offering"), battery.corps());
        level.playSound(null, battery.pos(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.BLOCKS, 1.5F, 0.8F);
        return true;
    }

    private BlackBattery() {}
}
