package dev.amble.core.ringpowers.constructs;

import dev.amble.blacklantern.BlackLantern;
import dev.amble.core.black.BlackCooldowns;
import dev.amble.core.black.BlackThralls;
import dev.amble.core.black.RisenBearers;
import dev.amble.core.items.PowerRingItem;
import dev.amble.core.ringpowers.LanternCorps;
import dev.amble.core.team.RingTargets;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

public class RingSwarmConstruct extends ConstructRingPower {
    private static final String ID = "ring_swarm";
    private static final int USE_COST = 150;
    private static final int CHARGE_TICKS = 10;
    private static final int COOLDOWN_TICKS = 240;
    private static final int RINGS = 5;
    private static final double RANGE = 16.0;
    private static final int WITHER_TICKS = 80;

    public RingSwarmConstruct() {
        super(BlackLantern.id(ID), EnumSet.of(LanternCorps.BLACK));
    }

    @Override
    public int useCost() {
        return USE_COST;
    }

    @Override
    public int chargeTicks() {
        return CHARGE_TICKS;
    }

    @Override
    public void fire(ServerPlayer player, int size, int color) {
        if (!BlackCooldowns.ready(player, ID)) {
            PowerRingItem.refund(player, this.cost(size));
            return;
        }
        ServerLevel level = player.level();
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(RANGE),
                entity -> entity != player && entity.isAlive() && entity.distanceToSqr(player) <= RANGE * RANGE
                        && (entity instanceof Enemy || entity instanceof Player) && RingTargets.isTarget(player, entity)
                        && !BlackThralls.ownedBy(entity, player) && !RisenBearers.isPuppet(entity) && player.hasLineOfSight(entity));
        if (targets.isEmpty()) {
            PowerRingItem.refund(player, this.cost(size));
            player.sendOverlayMessage(Component.translatable("message.brightestday.ring_swarm.no_target").withColor(LanternCorps.BLACK.color()));
            return;
        }
        targets.sort(Comparator.comparingDouble(entity -> entity.distanceToSqr(player)));
        BlackCooldowns.start(player, ID, COOLDOWN_TICKS);
        level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.2F, 0.7F);
        for (LivingEntity target : targets.subList(0, Math.min(RINGS, targets.size()))) {
            trail(level, player.getEyePosition().subtract(0.0, 0.3, 0.0), target.position().add(0.0, target.getBbHeight() * 0.6, 0.0));
            target.addEffect(new MobEffectInstance(MobEffects.WITHER, WITHER_TICKS, 0), player);
            level.sendParticles(ParticleTypes.SQUID_INK, target.getX(), target.getY(0.6), target.getZ(), 8, 0.2, 0.2, 0.2, 0.02);
        }
    }

    private static void trail(ServerLevel level, Vec3 from, Vec3 to) {
        Vec3 path = to.subtract(from);
        int steps = Math.max(1, (int) (path.length() * 2));
        DustParticleOptions dust = new DustParticleOptions(0x111111, 1.2F);
        for (int i = 1; i <= steps; i++) {
            Vec3 at = from.add(path.scale(i / (double) steps));
            level.sendParticles(dust, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }
}
