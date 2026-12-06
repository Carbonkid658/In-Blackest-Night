package dev.amble.core.ringpowers.constructs;

import dev.amble.core.black.BlackSouls;
import dev.amble.blacklantern.BlackColors;
import dev.amble.blacklantern.BlackLantern;
import dev.amble.blacklantern.BlackTriggers;
import dev.amble.blacklantern.BlackLanternConfig;
import dev.amble.core.BrightestDayAttachments;
import dev.amble.core.black.BlackCooldowns;
import dev.amble.core.black.BlackLanterns;
import dev.amble.core.black.BlackThralls;
import dev.amble.core.items.PowerRingItem;
import dev.amble.core.progression.Milestone;
import dev.amble.core.progression.RingRanks;
import dev.amble.core.ringpowers.LanternCorps;
import dev.amble.core.team.RingDamage;
import dev.amble.core.team.RingTargets;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.EnumSet;

public class HeartRipConstruct extends ConstructRingPower {
    public static final ResourceKey<DamageType> HEART_RIPPED = ResourceKey.create(Registries.DAMAGE_TYPE, BlackLantern.id("heart_ripped"));
    private static final String ID = "heart_rip";
    private static final int CHARGE_TICKS = 8;
    private static final double RANGE = 4.5;
    private static final float EXECUTE_BELOW = 0.25F;
    private static final float EXECUTE_BELOW_EMPOWERED = 0.35F;
    private static final float DAMAGE = 8.0F;
    private static final int WITHER_TICKS = 40;
    private static final int WITHER_AMPLIFIER = 1;
    private static final float PLAYER_DRAIN = 0.1F;

    public HeartRipConstruct() {
        super(BlackLantern.id(ID), EnumSet.of(LanternCorps.BLACK));
    }

    @Override
    public int baseCost() {
        return BlackLanternConfig.get().heartRipCost;
    }

    @Override
    public int chargeTicks() {
        return CHARGE_TICKS;
    }

    @Override
    public void fire(ServerPlayer player, int radius, int color) {
        int black = BlackColors.TEXT;
        if (!BlackCooldowns.ready(player, ID)) {
            PowerRingItem.refund(player, this.cost(radius));
            return;
        }
        Aim aim = aim(player, RANGE);
        if (!(aim.entity() instanceof LivingEntity victim) || !RingTargets.isTarget(player, victim)) {
            PowerRingItem.refund(player, this.cost(radius));
            player.sendOverlayMessage(Component.translatable("message.brightestday.heart_rip.no_target").withColor(black));
            return;
        }
        if (BlackThralls.isBoss(victim) || BlackThralls.isUndead(victim)) {
            PowerRingItem.refund(player, this.cost(radius));
            player.sendOverlayMessage(Component.translatable("message.brightestday.heart_rip.heartless").withColor(black));
            return;
        }

        BlackLanternConfig config = BlackLanternConfig.get();
        BlackCooldowns.start(player, ID, config.heartRipCooldownTicks);
        ServerLevel level = player.level();
        level.sendParticles(new DustParticleOptions(0x5A0000, 1.6F), victim.getX(), victim.getY(0.6), victim.getZ(), 16, 0.2, 0.2, 0.2, 0.0);
        level.sendParticles(ParticleTypes.SQUID_INK, victim.getX(), victim.getY(0.6), victim.getZ(), 10, 0.2, 0.2, 0.2, 0.02);
        level.playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.5F, 1.4F);

        if (victim instanceof Player target) {
            RingTargets.strike(level, victim, RingDamage.source(level, player), BlackSouls.damage(player, DAMAGE));
            victim.addEffect(new MobEffectInstance(MobEffects.WITHER, WITHER_TICKS, BlackSouls.wither(player, WITHER_AMPLIFIER)), player);
            ItemStack ring = PowerRingItem.getWornRing(target);
            int stolen = Math.round(PowerRingItem.getRingPower(ring) * PLAYER_DRAIN);
            if (stolen > 0 && !target.hasInfiniteMaterials()) {
                PowerRingItem.drainRing(ring, stolen);
                if (ring == BrightestDayAttachments.getRing(target)) BrightestDayAttachments.setRing(target, ring);
                BlackLanterns.fuel(player, stolen);
            }
            return;
        }

        if (victim.getHealth() < victim.getMaxHealth() * (BlackSouls.empowered(player) ? EXECUTE_BELOW_EMPOWERED : EXECUTE_BELOW)) {
            victim.hurtServer(level, level.damageSources().source(HEART_RIPPED, player), Float.MAX_VALUE);
            level.sendParticles(new DustParticleOptions(0x111111, 2.0F), victim.getX(), victim.getY(0.6), victim.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
            BlackLanterns.fuel(player, config.heartRipRefund);
            RingRanks.fire(player, BlackTriggers.HEART_RIP, Milestone.Context.of(victim));
            return;
        }
        RingTargets.strike(level, victim, RingDamage.source(level, player), BlackSouls.damage(player, DAMAGE));
        victim.addEffect(new MobEffectInstance(MobEffects.WITHER, WITHER_TICKS, BlackSouls.wither(player, WITHER_AMPLIFIER)), player);
    }
}
