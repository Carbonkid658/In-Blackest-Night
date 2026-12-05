package dev.amble.core.black;

import dev.amble.blacklantern.BlackColors;
import dev.amble.blacklantern.mixin.CrystalManagerInvoker;
import dev.amble.core.attacks.projectile.CrystalManager;
import dev.amble.core.items.PowerRingItem;
import dev.amble.core.progression.RingRanks;
import dev.amble.core.ringpowers.LanternCorps;
import dev.amble.mixin.MannequinAccessor;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class RisenBearers {
    public static final String PUPPET_TAG = "brightestday_risen";
    private static final String RINGLESS = "none";
    private static final int MAX_RINGLESS = 3;
    private static final int POWER_INTERVAL = 120;
    private static final double RED_RANGE = 8.0;
    private static final int RED_TICKS = 160;
    private static final double WHIP_RANGE = 8.0;
    private static final float WHIP_DAMAGE = 5.0F;
    private static final double DISC_RANGE = 16.0;
    private static final float DISC_DAMAGE = 4.0F;
    private static final double HOPE_RANGE = 12.0;
    private static final float HOPE_HEAL = 4.0F;
    private static final double HOARD_RANGE = 8.0;
    private static final double BLINK_MIN = 4.0;
    private static final double BLINK_HOME = 20.0;
    private static final double PRISON_RANGE = 12.0;

    private static final class Risen {
        final Mob body;
        final Mannequin puppet;
        final UUID owner;
        final String slot;
        final @Nullable LanternCorps corps;
        long readyAt;

        Risen(Mob body, Mannequin puppet, UUID owner, String slot, @Nullable LanternCorps corps) {
            this.body = body;
            this.puppet = puppet;
            this.owner = owner;
            this.slot = slot;
            this.corps = corps;
        }
    }

    private static final Map<UUID, Risen> RISEN = new HashMap<>();
    private static final Map<UUID, Risen> PUPPETS = new HashMap<>();

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(RisenBearers::tick);
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            Risen risen = PUPPETS.get(entity.getUUID());
            if (risen == null) return true;
            if (source.is(DamageTypes.GENERIC_KILL)) return true;
            if (entity.level() instanceof ServerLevel level && risen.body.isAlive()) risen.body.hurtServer(level, source, amount);
            return false;
        });
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity.entityTags().contains(PUPPET_TAG) && !PUPPETS.containsKey(entity.getUUID())) entity.discard();
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            for (Risen risen : new ArrayList<>(RISEN.values())) risen.puppet.discard();
            RISEN.clear();
            PUPPETS.clear();
        });
    }

    public static void struck(@Nullable Entity attacker) {
        Risen risen = attacker == null ? null : RISEN.get(attacker.getUUID());
        if (risen != null) risen.puppet.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
    }

    public static boolean isPuppet(Entity entity) {
        return PUPPETS.containsKey(entity.getUUID());
    }

    public static void rise(ServerPlayer owner, ServerPlayer slain) {
        if (RingRanks.rank(owner, LanternCorps.BLACK) < RingRanks.MAX_RANK || owner.level() != slain.level()) return;
        LanternCorps corps = PowerRingItem.getWornCorps(slain).orElse(null);
        if (corps == LanternCorps.BLACK || corps == LanternCorps.WHITE) return;
        String slot = corps == null ? RINGLESS : corps.getSerializedName();
        long same = RISEN.values().stream().filter(old -> old.owner.equals(owner.getUUID()) && old.slot.equals(slot)).count();
        int limit = slot.equals(RINGLESS) ? MAX_RINGLESS : 1;
        for (Risen old : new ArrayList<>(RISEN.values())) {
            if (same < limit) break;
            if (old.owner.equals(owner.getUUID()) && old.slot.equals(slot)) {
                BlackThralls.dismiss(old.body);
                same--;
            }
        }

        ServerLevel level = owner.level();
        Vec3 at = slain.position();
        Mob body = EntityTypes.HUSK.create(level, EntitySpawnReason.MOB_SUMMONED);
        Mannequin puppet = Mannequin.create(EntityTypes.MANNEQUIN, level);
        if (body == null || puppet == null) return;
        body.snapTo(at.x, at.y, at.z, slain.getYRot(), 0.0F);
        body.setInvisible(true);
        body.setSilent(true);
        puppet.snapTo(at.x, at.y, at.z, slain.getYRot(), 0.0F);
        puppet.setNoGravity(true);
        ((MannequinAccessor) puppet).brightestday$setImmovable(true);
        ((MannequinAccessor) puppet).brightestday$setHideDescription(true);
        puppet.setComponent(DataComponents.PROFILE, ResolvableProfile.createUnresolved(slain.getScoreboardName()));
        int color = corps == null ? LanternCorps.BLACK.color() : corps.color();
        puppet.setCustomName(Component.translatable("entity.brightestday.risen", slain.getScoreboardName()).withColor(color));
        puppet.setCustomNameVisible(true);
        if (!level.addFreshEntity(body)) return;
        if (!level.addFreshEntity(puppet)) {
            body.discard();
            return;
        }
        puppet.addTag(PUPPET_TAG);
        puppet.setAttached(BlackThralls.MARK, BlackThralls.TINT);
        BlackThralls.claim(owner, body, true);

        Risen risen = new Risen(body, puppet, owner.getUUID(), slot, corps);
        RISEN.put(body.getUUID(), risen);
        PUPPETS.put(puppet.getUUID(), risen);
        level.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y + 1.0, at.z, 30, 0.4, 0.9, 0.4, 0.03);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.6F, 1.4F);
        owner.sendSystemMessage(Component.translatable("message.brightestday.risen.raised", slain.getScoreboardName()).withColor(BlackColors.TEXT));
    }

    private static void tick(MinecraftServer server) {
        if (RISEN.isEmpty()) return;
        for (Risen risen : new ArrayList<>(RISEN.values())) {
            Mob body = risen.body;
            if (body.isRemoved() || !body.isAlive() || !BlackThralls.isThrall(body)) {
                remove(risen);
                continue;
            }
            follow(risen);
            ServerPlayer owner = server.getPlayerList().getPlayer(risen.owner);
            if (owner == null || risen.corps == null) continue;
            if (risen.corps == LanternCorps.ORANGE && server.getTickCount() % 20 == 0) hoard(risen, owner);
            long now = body.level().getGameTime();
            if (now < risen.readyAt) continue;
            if (power(risen, owner)) risen.readyAt = now + POWER_INTERVAL;
        }
    }

    private static void follow(Risen risen) {
        Mob body = risen.body;
        Mannequin puppet = risen.puppet;
        if (!body.isInvisible()) body.setInvisible(true);
        if (puppet.level() != body.level()) {
            BlackThralls.dismiss(body);
            return;
        }
        puppet.setPos(body.getX(), body.getY(), body.getZ());
        puppet.setYRot(body.getYRot());
        puppet.setXRot(body.getXRot());
        puppet.setYBodyRot(body.yBodyRot);
        puppet.setYHeadRot(body.getYHeadRot());
    }

    private static void remove(Risen risen) {
        RISEN.remove(risen.body.getUUID());
        PUPPETS.remove(risen.puppet.getUUID());
        if (risen.puppet.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.ASH, risen.puppet.getX(), risen.puppet.getY(0.5), risen.puppet.getZ(), 30, 0.3, 0.6, 0.3, 0.02);
        }
        risen.puppet.discard();
    }

    private static boolean power(Risen risen, ServerPlayer owner) {
        Mob body = risen.body;
        ServerLevel level = (ServerLevel) body.level();
        LivingEntity target = BlackThralls.target(body);
        int color = risen.corps.color();
        return switch (risen.corps) {
            case RED -> {
                if (target == null) yield false;
                body.addEffect(new MobEffectInstance(MobEffects.STRENGTH, RED_TICKS, 0));
                for (Player player : level.getEntitiesOfClass(Player.class, body.getBoundingBox().inflate(RED_RANGE), BlackLanterns::wearsBlack)) {
                    player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, RED_TICKS, 0));
                }
                level.sendParticles(new DustParticleOptions(color, 1.5F), body.getX(), body.getY(1.0), body.getZ(), 30, RED_RANGE / 3, 0.5, RED_RANGE / 3, 0.0);
                level.playSound(null, body.getX(), body.getY(), body.getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 0.6F, 1.4F);
                yield true;
            }
            case YELLOW -> {
                if (target == null || body.distanceTo(target) > WHIP_RANGE) yield false;
                beam(level, body, target, color);
                target.hurtServer(level, level.damageSources().mobAttack(body), WHIP_DAMAGE);
                target.push(body.position().subtract(target.position()).normalize().scale(0.6));
                target.needsSync = true;
                yield true;
            }
            case GREEN -> {
                if (target == null || body.distanceTo(target) > DISC_RANGE || !body.hasLineOfSight(target)) yield false;
                beam(level, body, target, color);
                target.hurtServer(level, level.damageSources().mobAttack(body), DISC_DAMAGE);
                level.playSound(null, body.getX(), body.getY(), body.getZ(), SoundEvents.TRIDENT_THROW, SoundSource.HOSTILE, 0.6F, 1.4F);
                yield true;
            }
            case BLUE -> {
                boolean healed = false;
                for (Player player : level.getEntitiesOfClass(Player.class, body.getBoundingBox().inflate(HOPE_RANGE),
                        player -> BlackLanterns.wearsBlack(player) && player.getHealth() < player.getMaxHealth())) {
                    player.heal(HOPE_HEAL);
                    beam(level, body, player, color);
                    healed = true;
                }
                yield healed;
            }
            case INDIGO -> {
                if (body.distanceTo(owner) > BLINK_HOME) {
                    blink(level, body, owner.position(), color);
                    yield true;
                }
                if (target == null || body.distanceTo(target) < BLINK_MIN) yield false;
                Vec3 beside = target.position().add(target.getLookAngle().scale(-1.5).multiply(1.0, 0.0, 1.0));
                blink(level, body, beside, color);
                yield true;
            }
            case STAR_SAPPHIRE -> {
                if (target == null || body.distanceTo(target) > PRISON_RANGE || CrystalManager.isEncased(target)) yield false;
                beam(level, body, target, color);
                CrystalManagerInvoker.blacklantern$encase(target, color);
                yield true;
            }
            default -> false;
        };
    }

    private static void hoard(Risen risen, ServerPlayer owner) {
        Mob body = risen.body;
        if (owner.level() != body.level()) return;
        ServerLevel level = (ServerLevel) body.level();
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, body.getBoundingBox().inflate(HOARD_RANGE))) {
            item.setPos(owner.getX(), owner.getY() + 0.5, owner.getZ());
            item.setNoPickUpDelay();
        }
        for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, body.getBoundingBox().inflate(HOARD_RANGE))) {
            orb.setPos(owner.getX(), owner.getY() + 0.5, owner.getZ());
        }
    }

    private static void blink(ServerLevel level, Mob body, Vec3 to, int color) {
        level.sendParticles(new DustParticleOptions(color, 1.4F), body.getX(), body.getY(1.0), body.getZ(), 20, 0.3, 0.6, 0.3, 0.0);
        body.getNavigation().stop();
        body.teleportTo(to.x, to.y, to.z);
        level.sendParticles(new DustParticleOptions(color, 1.4F), to.x, to.y + 1.0, to.z, 20, 0.3, 0.6, 0.3, 0.0);
        level.playSound(null, to.x, to.y, to.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.6F, 0.8F);
    }

    private static void beam(ServerLevel level, LivingEntity from, LivingEntity to, int color) {
        Vec3 start = from.getEyePosition().subtract(0.0, 0.3, 0.0);
        Vec3 path = to.position().add(0.0, to.getBbHeight() * 0.5, 0.0).subtract(start);
        int steps = Math.max(1, (int) (path.length() * 2));
        DustParticleOptions dust = new DustParticleOptions(color, 1.0F);
        for (int i = 1; i <= steps; i++) {
            Vec3 at = start.add(path.scale(i / (double) steps));
            level.sendParticles(dust, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    private RisenBearers() {}
}
