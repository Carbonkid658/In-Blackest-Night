package dev.amble.core.ringpowers.constructs;

import dev.amble.blacklantern.BlackLanternConfig;
import dev.amble.core.black.BlackSouls;
import dev.amble.blacklantern.BlackColors;
import dev.amble.blacklantern.BlackLantern;
import dev.amble.blacklantern.network.AreaScanS2CPayload;
import dev.amble.core.black.BlackCooldowns;
import dev.amble.core.black.EmotionalSight;
import dev.amble.core.items.PowerRingItem;
import dev.amble.core.ringpowers.LanternCorps;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/** Area Scan: every creature around a Black Lantern that carries an emotion glows in that emotion's colour, for the Black Lantern's eyes only. */
public class AreaScanConstruct extends ConstructRingPower {
    private static final String ID = "area_scan";
    private static final int MAX_MARKED = 512;

    public AreaScanConstruct() {
        super(BlackLantern.id(ID), EnumSet.of(LanternCorps.BLACK));
    }

    @Override
    public int baseCost() {
        return BlackLanternConfig.get().areaScanCost;
    }

    @Override
    public int chargeTicks() {
        return BlackLanternConfig.get().areaScanChargeTicks;
    }

    @Override
    public void fire(ServerPlayer player, int size, int color) {
        if (!BlackCooldowns.ready(player, ID)) {
            PowerRingItem.refund(player, this.cost(size));
            return;
        }
        ServerLevel level = player.level();
        List<Integer> ids = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        double radius = BlackSouls.empowered(player) ? BlackLanternConfig.get().areaScanEmpoweredRadius : BlackLanternConfig.get().areaScanRadius;
        for (Entity entity : level.getEntities(player, player.getBoundingBox().inflate(radius),
                entity -> entity instanceof LivingEntity && entity.distanceToSqr(player) <= radius * radius)) {
            if (ids.size() >= MAX_MARKED) break;
            int glow = EmotionalSight.glow(player, entity);
            if (glow < 0) continue;
            ids.add(entity.getId());
            colors.add(glow & 0xFFFFFF);
        }

        BlackCooldowns.start(player, ID, BlackLanternConfig.get().areaScanCooldownTicks);
        ServerPlayNetworking.send(player, new AreaScanS2CPayload(ids, colors, BlackLanternConfig.get().areaScanGlowTicks));
        level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.PLAYERS, 0.6F, 1.6F);
        level.sendParticles(ParticleTypes.SCULK_SOUL, player.getX(), player.getY(1.0), player.getZ(), 16, 0.6, 0.4, 0.6, 0.04);
        player.sendOverlayMessage(Component.translatable("message.blacklantern.area_scan.found", ids.size()).withColor(BlackColors.TEXT));
    }
}
