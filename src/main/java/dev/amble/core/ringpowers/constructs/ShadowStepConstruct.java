package dev.amble.core.ringpowers.constructs;

import dev.amble.blacklantern.BlackLantern;
import dev.amble.blacklantern.BlackLanternConfig;
import dev.amble.core.black.BlackCooldowns;
import dev.amble.core.items.PowerRingItem;
import dev.amble.core.ringpowers.LanternCorps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.Set;

public class ShadowStepConstruct extends ConstructRingPower {
    private static final String ID = "shadow_step";
    private static final int CHARGE_TICKS = 6;

    public ShadowStepConstruct() {
        super(BlackLantern.id(ID), EnumSet.of(LanternCorps.BLACK));
    }

    @Override
    public int useCost() {
        return BlackLanternConfig.get().shadowStepCost;
    }

    @Override
    public int chargeTicks() {
        return CHARGE_TICKS;
    }

    @Override
    public void fire(ServerPlayer player, int radius, int color) {
        int black = LanternCorps.BLACK.color();
        if (!BlackCooldowns.ready(player, ID)) {
            PowerRingItem.refund(player, this.cost(radius));
            return;
        }
        ServerLevel level = player.level();
        BlackLanternConfig config = BlackLanternConfig.get();
        Vec3 eye = player.getEyePosition();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(config.shadowStepRange)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        BlockPos landing = hit.getType() == HitResult.Type.MISS ? null : landing(level, hit);
        if (landing == null) {
            PowerRingItem.refund(player, this.cost(radius));
            player.sendOverlayMessage(Component.translatable("message.brightestday.shadow_step.no_room").withColor(black));
            return;
        }
        if (!dark(level, player.blockPosition()) || !dark(level, landing)) {
            PowerRingItem.refund(player, this.cost(radius));
            player.sendOverlayMessage(Component.translatable("message.brightestday.shadow_step.too_bright").withColor(black));
            return;
        }

        BlackCooldowns.start(player, ID, config.shadowStepCooldownTicks);
        Vec3 from = player.position();
        Vec3 to = Vec3.atBottomCenterOf(landing);
        smoke(level, from);
        level.gameEvent(player, GameEvent.TELEPORT, from);
        player.teleportTo(level, to.x, to.y, to.z, Set.of(), player.getYRot(), player.getXRot(), true);
        player.resetFallDistance();
        smoke(level, to);
        level.gameEvent(player, GameEvent.TELEPORT, to);
    }

    private static BlockPos landing(ServerLevel level, BlockHitResult hit) {
        BlockPos base = hit.getBlockPos().relative(hit.getDirection());
        for (int dy = 0; dy >= -2; dy--) {
            BlockPos feet = base.offset(0, dy, 0);
            if (open(level, feet) && open(level, feet.above()) && !level.getBlockState(feet.below()).getCollisionShape(level, feet.below()).isEmpty()) return feet;
        }
        return open(level, base) && open(level, base.above()) ? base : null;
    }

    private static boolean open(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    private static boolean dark(ServerLevel level, BlockPos pos) {
        if (level.getBrightness(LightLayer.BLOCK, pos) > 0) return false;
        return level.getBrightness(LightLayer.SKY, pos) == 0 || level.isDarkOutside();
    }

    private static void smoke(ServerLevel level, Vec3 at) {
        level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + 1.0, at.z, 24, 0.3, 0.6, 0.3, 0.02);
        level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, at.x, at.y + 1.0, at.z, 12, 0.3, 0.6, 0.3, 0.02);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 0.8F, 0.7F);
    }
}
