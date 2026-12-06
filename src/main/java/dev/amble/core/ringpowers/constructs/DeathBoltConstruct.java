package dev.amble.core.ringpowers.constructs;

import dev.amble.core.black.BlackSouls;
import dev.amble.blacklantern.BlackLantern;
import dev.amble.core.black.BlackCooldowns;
import dev.amble.core.black.BlackThralls;
import dev.amble.core.black.RisenBearers;
import dev.amble.core.attacks.projectile.ProjectileTargeting;
import dev.amble.core.networking.payloads.s2c.LanceS2CPayload;
import dev.amble.core.items.PowerRingItem;
import dev.amble.core.mannequin.Mannequins;
import dev.amble.core.ringpowers.LanternCorps;
import dev.amble.core.team.RingDamage;
import dev.amble.core.team.RingTargets;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.List;

public class DeathBoltConstruct extends ConstructRingPower {
    private static final String ID = "death_bolt";
    private static final int USE_COST = 60;
    private static final int CHARGE_TICKS = 6;
    private static final int COOLDOWN_TICKS = 60;
    private static final double RANGE = 48.0;
    private static final float DAMAGE = 6.0F;
    private static final int WITHER_TICKS = 40;
    private static final int WITHER_AMPLIFIER = 1;

    public DeathBoltConstruct() {
        super(BlackLantern.id(ID), EnumSet.of(LanternCorps.BLACK));
    }

    @Override
    public int baseCost() {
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
        BlackCooldowns.start(player, ID, COOLDOWN_TICKS);

        ServerLevel level = player.level();
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(RANGE));
        HitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (block.getType() != HitResult.Type.MISS) end = block.getLocation();
        AABB area = player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(level, player, eye, end, area,
                entity -> entity != player && !entity.isSpectator() && entity.isPickable() && !Mannequins.isHologram(entity)
                        && !BlackThralls.ownedBy(entity, player) && !RisenBearers.isPuppet(entity), 0.3F);
        if (hit != null) end = hit.getLocation();

        List<Vec3> hits = hit != null ? List.of(hit.getEntity().getBoundingBox().getCenter()) : List.of();
        ProjectileTargeting.broadcast(player, new LanceS2CPayload(player.getId(), end, hits, color));
        level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), SoundEvents.WITHER_SHOOT, SoundSource.PLAYERS, 0.8F, 0.6F);
        if (hit == null || !(hit.getEntity() instanceof LivingEntity victim) || !RingTargets.isTarget(player, victim)) return;

        RingTargets.strike(level, victim, RingDamage.source(level, player), BlackSouls.damage(player, DAMAGE));
        victim.addEffect(new MobEffectInstance(MobEffects.WITHER, WITHER_TICKS, WITHER_AMPLIFIER), player);
        level.sendParticles(ParticleTypes.SQUID_INK, victim.getX(), victim.getY(0.6), victim.getZ(), 10, 0.2, 0.3, 0.2, 0.03);
    }
}
