package dev.amble.core.black;

import dev.amble.blacklantern.BlackLanternConfig;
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
import dev.amble.core.networking.payloads.s2c.ChainBoltS2CPayload;
import dev.amble.core.networking.payloads.s2c.DiscS2CPayload;
import dev.amble.core.networking.payloads.s2c.NovaS2CPayload;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.amble.blacklantern.BlackLantern;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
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
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class RisenBearers {
    public static final String PUPPET_TAG = "brightestday_risen";
    private static final String RINGLESS = "none";
    /** The Star Sapphire crystal prison waits 5 seconds longer than the other Risen powers. */

    private static final class Risen {
        final Mob body;
        final Mannequin puppet;
        final UUID owner;
        final String slot;
        final @Nullable LanternCorps corps;
        long readyAt;
        @Nullable StoredSoul soul;
        boolean flying;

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

    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    /** Gear snapshot taken just before a player dies, because their inventory is already dropped by AFTER_DEATH. */
    /** Armour in {@link #ARMOR} order (head, chest, legs, feet; empty stacks for bare slots), the strongest weapon and its damage. */
    public record Gear(List<ItemStack> armor, ItemStack weapon, double damage) {
        public static final Gear NONE = new Gear(List.of(), ItemStack.EMPTY, 0.0);
        public static final Codec<Gear> CODEC = RecordCodecBuilder.create(i -> i.group(
                ItemStack.OPTIONAL_CODEC.listOf().fieldOf("armor").forGetter(Gear::armor),
                ItemStack.OPTIONAL_CODEC.fieldOf("weapon").forGetter(Gear::weapon),
                Codec.DOUBLE.fieldOf("damage").forGetter(Gear::damage)
        ).apply(i, Gear::new));
    }

    /**
     * A slain player's soul held in the Black ring until it is summoned with the Rise power.
     * Only the name and corps are synced to the client (for the Rise size label); the gear stays on the server.
     */
    public record StoredSoul(String name, String corps, Gear gear) {
        public static final Codec<StoredSoul> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("name").forGetter(StoredSoul::name),
                Codec.STRING.fieldOf("corps").forGetter(StoredSoul::corps),
                Gear.CODEC.optionalFieldOf("gear", Gear.NONE).forGetter(StoredSoul::gear)
        ).apply(i, StoredSoul::new));
        public static final StreamCodec<ByteBuf, StoredSoul> SYNC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, StoredSoul::name,
                ByteBufCodecs.STRING_UTF8, StoredSoul::corps,
                (name, corps) -> new StoredSoul(name, corps, Gear.NONE));

        public @Nullable LanternCorps lanternCorps() {
            for (LanternCorps value : LanternCorps.values()) if (value.getSerializedName().equals(this.corps)) return value;
            return null;
        }

        /** The player's name in their ring's colour (grey when they wore no ring). */
        public Component label() {
            LanternCorps value = lanternCorps();
            return Component.literal(this.name).withColor(value == null ? RINGLESS_COLOR : value.color());
        }
    }

    private static final int RINGLESS_COLOR = 0xAAAAAA;
    /** On a flying risen ring bearer's puppet: its corps colour, synced so clients can draw the glow and contrail. */
    public static final AttachmentType<Integer> FLYING =
            AttachmentRegistry.<Integer>builder()
                    .syncWith(ByteBufCodecs.INT, AttachmentSyncPredicate.all())
                    .buildAndRegister(BlackLantern.id("risen_flying"));

    public static @Nullable Integer flyingColor(Entity entity) {
        return entity.getAttached(FLYING);
    }

    public static final AttachmentType<List<StoredSoul>> STORED =
            AttachmentRegistry.<List<StoredSoul>>builder()
                    .initializer(List::of)
                    .persistent(StoredSoul.CODEC.listOf())
                    .syncWith(StoredSoul.SYNC.apply(ByteBufCodecs.list()), AttachmentSyncPredicate.targetOnly())
                    .buildAndRegister(BlackLantern.id("stored_souls"));

    public static List<StoredSoul> stored(Player player) {
        return player.getAttachedOrElse(STORED, List.of());
    }

    private static final Map<UUID, Gear> GEAR = new HashMap<>();

    private static final int DISC_ID_BASE = 1 << 29;
    private static final double DISC_SPEED = 1.1;
    private static final int DISC_LIFE = 40;
    private static int nextDisc;

    private static final class Disc {
        final int id;
        final Mob body;
        final LivingEntity target;
        final int color;
        Vec3 pos;
        int age;

        Disc(int id, Mob body, LivingEntity target, int color, Vec3 pos) {
            this.id = id;
            this.body = body;
            this.target = target;
            this.color = color;
            this.pos = pos;
        }
    }

    private static final List<Disc> DISCS = new ArrayList<>();

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(RisenBearers::tick);
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            Risen risen = PUPPETS.get(entity.getUUID());
            if (risen == null) return true;
            if (source.is(DamageTypes.GENERIC_KILL)) return true;
            if (entity.level() instanceof ServerLevel level && risen.body.isAlive()) risen.body.hurtServer(level, source, amount);
            return false;
        });
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayer player && PowerRingItem.getWornCorps(player).isEmpty()) GEAR.put(player.getUUID(), snapshot(player));
            return true;
        });
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity.entityTags().contains(PUPPET_TAG) && !PUPPETS.containsKey(entity.getUUID())) entity.discard();
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            for (Risen risen : new ArrayList<>(RISEN.values())) risen.puppet.discard();
            RISEN.clear();
            PUPPETS.clear();
            GEAR.clear();
            DISCS.clear();
        });
    }

    public static void struck(@Nullable Entity attacker) {
        Risen risen = attacker == null ? null : RISEN.get(attacker.getUUID());
        if (risen != null) risen.puppet.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
    }

    /** A Black Lantern at max rank killed a player: their soul is stored in the ring, to be summoned later with Rise. */
    public static void rise(ServerPlayer owner, ServerPlayer slain) {
        if (RingRanks.rank(owner, LanternCorps.BLACK) < RingRanks.MAX_RANK) return;
        LanternCorps corps = PowerRingItem.getWornCorps(slain).orElse(null);
        if (corps == LanternCorps.BLACK || corps == LanternCorps.WHITE) return;
        Gear gear = GEAR.remove(slain.getUUID());
        StoredSoul soul = new StoredSoul(slain.getScoreboardName(), corps == null ? RINGLESS : corps.getSerializedName(),
                corps == null && gear != null ? gear : Gear.NONE);

        List<StoredSoul> souls = new ArrayList<>(stored(owner));
        souls.removeIf(old -> old.name().equals(soul.name()));
        souls.add(soul);
        while (souls.size() > BlackLanternConfig.get().risenMaxStored) souls.removeFirst();
        owner.setAttached(STORED, List.copyOf(souls));

        ServerLevel level = owner.level();
        Vec3 at = slain.position();
        if (slain.level() == level) level.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y + 1.0, at.z, 20, 0.3, 0.8, 0.3, 0.03);
        level.playSound(null, owner.getX(), owner.getY(), owner.getZ(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.0F, 0.6F);
        owner.sendSystemMessage(Component.translatable("message.blacklantern.risen.stored", soul.label()).withColor(BlackColors.TEXT));
    }

    /** The corps of a risen bearer's invisible body, or null if the mob is not a risen bearer (or is ringless). */
    public static @Nullable LanternCorps corps(Entity entity) {
        Risen risen = RISEN.get(entity.getUUID());
        return risen == null ? null : risen.corps;
    }

    /** Whether this entity is a risen bearer's visible puppet (never a valid target). */
    public static boolean isPuppet(Entity entity) {
        return PUPPETS.containsKey(entity.getUUID()) || entity.entityTags().contains(PUPPET_TAG);
    }

    /** Sends a risen bearer back into its owner's ring: the soul is stored again and the body and puppet vanish. */
    public static void recall(Mob body, ServerPlayer owner) {
        Risen risen = RISEN.get(body.getUUID());
        if (risen == null) {
            body.discard();
            return;
        }
        RISEN.remove(body.getUUID());
        PUPPETS.remove(risen.puppet.getUUID());
        if (risen.soul != null) {
            List<StoredSoul> souls = new ArrayList<>(stored(owner));
            souls.add(risen.soul);
            while (souls.size() > BlackLanternConfig.get().risenMaxStored) souls.removeFirst();
            owner.setAttached(STORED, List.copyOf(souls));
            owner.sendSystemMessage(Component.translatable("message.blacklantern.risen.returned", risen.soul.label()).withColor(BlackColors.TEXT));
        }
        if (body.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SOUL, body.getX(), body.getY(1.0), body.getZ(), 20, 0.3, 0.6, 0.3, 0.04);
            level.playSound(null, body.getX(), body.getY(), body.getZ(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.HOSTILE, 0.8F, 0.8F);
        }
        risen.puppet.discard();
        body.discard();
    }

    /** Summons the stored soul at the given index beside the owner. Returns false if there is no such soul. */
    public static boolean summon(ServerPlayer owner, int index) {
        List<StoredSoul> souls = new ArrayList<>(stored(owner));
        if (index < 0 || index >= souls.size()) return false;
        StoredSoul soul = souls.get(index);
        LanternCorps corps = soul.lanternCorps();
        String slot = corps == null ? RINGLESS : corps.getSerializedName();
        long same = RISEN.values().stream().filter(old -> old.owner.equals(owner.getUUID()) && old.slot.equals(slot)).count();
        int limit = slot.equals(RINGLESS) ? BlackLanternConfig.get().risenMaxRingless : 1;
        for (Risen old : new ArrayList<>(RISEN.values())) {
            if (same < limit) break;
            if (old.owner.equals(owner.getUUID()) && old.slot.equals(slot)) {
                BlackThralls.dismiss(old.body);
                same--;
            }
        }

        ServerLevel level = owner.level();
        Vec3 look = owner.getLookAngle().multiply(1.0, 0.0, 1.0);
        Vec3 at = owner.position().add(look.lengthSqr() < 1.0E-4 ? Vec3.ZERO : look.normalize().scale(2.0));
        Mob body = EntityTypes.HUSK.create(level, EntitySpawnReason.MOB_SUMMONED);
        Mannequin puppet = Mannequin.create(EntityTypes.MANNEQUIN, level);
        if (body == null || puppet == null) return false;
        body.snapTo(at.x, at.y, at.z, owner.getYRot(), 0.0F);
        body.setInvisible(true);
        body.setSilent(true);
        var maxHealth = body.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null) maxHealth.setBaseValue(BlackLanternConfig.get().risenHealth);
        var speed = body.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.setBaseValue(speed.getBaseValue() * BlackLanternConfig.get().risenSpeed);
        body.setHealth(body.getMaxHealth());
        puppet.snapTo(at.x, at.y, at.z, owner.getYRot(), 0.0F);
        puppet.setNoGravity(true);
        ((MannequinAccessor) puppet).brightestday$setImmovable(true);
        ((MannequinAccessor) puppet).brightestday$setHideDescription(true);
        puppet.setComponent(DataComponents.PROFILE, ResolvableProfile.createUnresolved(soul.name()));
        int color = corps == null ? LanternCorps.BLACK.color() : corps.color();
        puppet.setCustomName(Component.translatable("entity.brightestday.risen", soul.name()).withColor(color));
        puppet.setCustomNameVisible(true);
        if (corps == null) equip(body, puppet, soul.gear());
        if (!level.addFreshEntity(body)) return false;
        if (!level.addFreshEntity(puppet)) {
            body.discard();
            return false;
        }
        puppet.addTag(PUPPET_TAG);
        puppet.setAttached(BlackThralls.MARK, BlackThralls.TINT);
        BlackThralls.claim(owner, body, true);

        Risen risen = new Risen(body, puppet, owner.getUUID(), slot, corps);
        risen.soul = soul;
        RISEN.put(body.getUUID(), risen);
        PUPPETS.put(puppet.getUUID(), risen);
        souls.remove(index);
        if (souls.isEmpty()) owner.removeAttached(STORED);
        else owner.setAttached(STORED, List.copyOf(souls));
        level.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y + 1.0, at.z, 30, 0.4, 0.9, 0.4, 0.03);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.6F, 1.4F);
        owner.sendSystemMessage(Component.translatable("message.brightestday.risen.raised", soul.label()).withColor(BlackColors.TEXT));
        return true;
    }

    private static void tick(MinecraftServer server) {
        if (!DISCS.isEmpty()) tickDiscs();
        if (RISEN.isEmpty()) return;
        for (Risen risen : new ArrayList<>(RISEN.values())) {
            Mob body = risen.body;
            if (body.isRemoved() || !body.isAlive() || !BlackThralls.isThrall(body)) {
                remove(risen);
                continue;
            }
            ServerPlayer owner = server.getPlayerList().getPlayer(risen.owner);
            if (risen.corps != null && BlackLanternConfig.get().risenFlight) fly(risen, owner);
            follow(risen);
            if (owner == null || risen.corps == null) continue;
            if (risen.corps == LanternCorps.ORANGE && server.getTickCount() % 20 == 0) hoard(risen, owner);
            long now = body.level().getGameTime();
            if (now < risen.readyAt) continue;
            if (power(risen, owner)) risen.readyAt = now + (risen.corps == LanternCorps.STAR_SAPPHIRE ? BlackLanternConfig.get().risenPowerIntervalTicks + BlackLanternConfig.get().risenSapphireExtraTicks : BlackLanternConfig.get().risenPowerIntervalTicks);
        }
    }

    /**
     * Ring-bearer risen fly like a player: they take off when their target or owner is above them or far away,
     * steer straight at it, hover when close, and land once the goal is on the ground near them.
     */
    private static void fly(Risen risen, @Nullable ServerPlayer owner) {
        Mob body = risen.body;
        LivingEntity target = body.getTarget();
        Vec3 goal;
        double stopAt;
        if (target != null && target.isAlive() && target.level() == body.level()) {
            goal = target.position().add(0.0, target.getBbHeight() * 0.3, 0.0);
            stopAt = 1.2;
        } else if (owner != null && owner.level() == body.level()) {
            goal = owner.position().add(0.0, 1.0, 0.0);
            stopAt = 3.0;
        } else {
            land(risen);
            return;
        }
        Vec3 to = goal.subtract(body.position());
        double horizontal = Math.sqrt(to.x * to.x + to.z * to.z);
        boolean groundNear = groundBelow(body, 2);
        if (!risen.flying) {
            if (to.y > 1.6 || horizontal > 12.0 || !groundBelow(body, 4) && !body.onGround()) risen.flying = true;
            else return;
        } else if (to.y < 1.0 && to.y > -1.5 && horizontal < 4.0 && groundNear) {
            land(risen);
            return;
        }
        body.setNoGravity(true);
        body.resetFallDistance();
        body.getNavigation().stop();
        if (BlackLanternConfig.get().risenFlightGlow && risen.corps != null && risen.puppet.getAttached(FLYING) == null) {
            risen.puppet.setAttached(FLYING, risen.corps.color());
        }
        double speed = BlackLanternConfig.get().risenFlySpeed;
        Vec3 wanted = to.length() > stopAt ? to.normalize().scale(speed) : Vec3.ZERO;
        body.setDeltaMovement(body.getDeltaMovement().lerp(wanted, 0.3));
        if (horizontal > 0.1) {
            float yaw = (float) (Math.toDegrees(Math.atan2(to.z, to.x)) - 90.0);
            body.setYRot(yaw);
            body.setYBodyRot(yaw);
            body.setYHeadRot(yaw);
        }
        body.needsSync = true;
    }

    private static void land(Risen risen) {
        if (!risen.flying) return;
        risen.flying = false;
        risen.puppet.removeAttached(FLYING);
        risen.body.setNoGravity(false);
        risen.body.resetFallDistance();
    }

    private static boolean groundBelow(Mob body, int depth) {
        BlockPos.MutableBlockPos pos = body.blockPosition().mutable();
        for (int i = 0; i <= depth; i++) {
            if (!body.level().getBlockState(pos).getCollisionShape(body.level(), pos).isEmpty()) return true;
            pos.move(0, -1, 0);
        }
        return false;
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
                body.addEffect(new MobEffectInstance(MobEffects.STRENGTH, BlackLanternConfig.get().risenRedStrengthTicks, 0));
                for (Player player : level.getEntitiesOfClass(Player.class, body.getBoundingBox().inflate(BlackLanternConfig.get().risenRedRange), BlackLanterns::wearsBlack)) {
                    player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, BlackLanternConfig.get().risenRedStrengthTicks, 0));
                }
                send(body, new NovaS2CPayload(body.position().add(0.0, 1.0, 0.0), (float) BlackLanternConfig.get().risenRedRange, color));
                level.playSound(null, body.getX(), body.getY(), body.getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 0.6F, 1.4F);
                yield true;
            }
            case YELLOW -> {
                if (target == null || body.distanceTo(target) > BlackLanternConfig.get().risenYellowRange) yield false;
                bolt(risen, target, true, color);
                target.hurtServer(level, level.damageSources().mobAttack(body), ((float) BlackLanternConfig.get().risenYellowDamage));
                target.push(body.position().subtract(target.position()).normalize().scale(0.6));
                target.needsSync = true;
                yield true;
            }
            case GREEN -> {
                if (target == null || body.distanceTo(target) > BlackLanternConfig.get().risenGreenRange || !body.hasLineOfSight(target)) yield false;
                throwDisc(risen, target, color);
                level.playSound(null, body.getX(), body.getY(), body.getZ(), SoundEvents.TRIDENT_THROW, SoundSource.HOSTILE, 0.6F, 1.4F);
                yield true;
            }
            case BLUE -> {
                boolean healed = false;
                for (Player player : level.getEntitiesOfClass(Player.class, body.getBoundingBox().inflate(BlackLanternConfig.get().risenBlueRange),
                        player -> BlackLanterns.wearsBlack(player) && player.getHealth() < player.getMaxHealth())) {
                    player.heal(((float) BlackLanternConfig.get().risenBlueHeal));
                    bolt(risen, player, false, color);
                    send(body, new NovaS2CPayload(player.position().add(0.0, 1.0, 0.0), 1.5F, color));
                    healed = true;
                }
                yield healed;
            }
            case INDIGO -> {
                if (body.distanceTo(owner) > BlackLanternConfig.get().risenIndigoBlinkHome) {
                    blink(level, body, owner.position(), color);
                    yield true;
                }
                if (target == null) yield false;
                // Grab one of the owner's minions and throw it at whoever this risen is fighting.
                Mob minion = BlackThralls.minionToSend(owner, body, target);
                if (minion != null) {
                    bolt(risen, minion, false, color);
                    Vec3 beside = target.position().add(target.getLookAngle().scale(-1.5).multiply(1.0, 0.0, 1.0));
                    blink(level, minion, beside, color);
                    BlackThralls.sic(minion, target);
                    yield true;
                }
                if (body.distanceTo(target) < BlackLanternConfig.get().risenIndigoBlinkMin) yield false;
                Vec3 beside = target.position().add(target.getLookAngle().scale(-1.5).multiply(1.0, 0.0, 1.0));
                blink(level, body, beside, color);
                yield true;
            }
            case STAR_SAPPHIRE -> {
                if (target == null || body.distanceTo(target) > BlackLanternConfig.get().risenSapphireRange || CrystalManager.isEncased(target)) yield false;
                bolt(risen, target, false, color);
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
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, body.getBoundingBox().inflate(BlackLanternConfig.get().risenOrangeRange))) {
            item.setPos(owner.getX(), owner.getY() + 0.5, owner.getZ());
            item.setNoPickUpDelay();
        }
        for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, body.getBoundingBox().inflate(BlackLanternConfig.get().risenOrangeRange))) {
            orb.setPos(owner.getX(), owner.getY() + 0.5, owner.getZ());
        }
    }

    private static void blink(ServerLevel level, Mob body, Vec3 to, int color) {
        send(body, new NovaS2CPayload(body.position().add(0.0, 1.0, 0.0), 2.0F, color));
        body.getNavigation().stop();
        body.teleportTo(to.x, to.y, to.z);
        send(body, new NovaS2CPayload(to.add(0.0, 1.0, 0.0), 2.0F, color));
        level.playSound(null, to.x, to.y, to.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.6F, 0.8F);
    }

    /** Sends a ring visual to everyone who can see the risen body. */
    private static void send(Entity anchor, CustomPacketPayload payload) {
        for (ServerPlayer player : PlayerLookup.tracking(anchor)) ServerPlayNetworking.send(player, payload);
    }

    /** IBD's chain-bolt arc, drawn from the puppet's chest. A non-player shooter makes the client start at the first point. */
    private static void bolt(Risen risen, LivingEntity to, boolean struck, int color) {
        Vec3 start = risen.puppet.getEyePosition().subtract(0.0, 0.4, 0.0);
        Vec3 end = to.position().add(0.0, to.getBbHeight() * 0.5, 0.0);
        send(risen.body, new ChainBoltS2CPayload(risen.puppet.getId(), List.of(start, end), struck, color));
    }

    private static void throwDisc(Risen risen, LivingEntity target, int color) {
        Vec3 start = risen.puppet.getEyePosition().subtract(0.0, 0.4, 0.0);
        DISCS.add(new Disc(DISC_ID_BASE + (nextDisc++ & 0xFFFFFF), risen.body, target, color, start));
    }

    private static void tickDiscs() {
        for (Iterator<Disc> it = DISCS.iterator(); it.hasNext(); ) {
            Disc disc = it.next();
            Vec3 aim = disc.target.position().add(0.0, disc.target.getBbHeight() * 0.5, 0.0);
            Vec3 path = aim.subtract(disc.pos);
            boolean gone = !disc.target.isAlive() || disc.target.level() != disc.body.level() || ++disc.age > DISC_LIFE;
            boolean hit = !gone && path.length() <= DISC_SPEED;
            Vec3 dir = path.lengthSqr() < 1.0E-6 ? Vec3.ZERO : path.normalize();
            disc.pos = hit ? aim : disc.pos.add(dir.scale(DISC_SPEED));
            send(disc.body, new DiscS2CPayload(disc.id, disc.color, disc.pos, dir, !(hit || gone)));
            if (hit && disc.body.level() instanceof ServerLevel level) {
                disc.target.hurtServer(level, level.damageSources().mobAttack(disc.body), ((float) BlackLanternConfig.get().risenGreenDamage));
            }
            if (hit || gone) it.remove();
        }
    }

    private static Gear snapshot(ServerPlayer player) {
        List<ItemStack> armor = new ArrayList<>();
        for (EquipmentSlot slot : ARMOR) armor.add(player.getItemBySlot(slot).copy());
        ItemStack best = ItemStack.EMPTY;
        double bestDamage = 0.0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.isEmpty()) continue;
            double damage = sum(stack, EquipmentSlot.MAINHAND, Attributes.ATTACK_DAMAGE);
            if (damage > bestDamage) {
                bestDamage = damage;
                best = stack.copyWithCount(1);
            }
        }
        return new Gear(armor, best, bestDamage);
    }

    private static double sum(ItemStack stack, EquipmentSlot slot, Holder<Attribute> attribute) {
        double[] total = {0.0};
        stack.forEachModifier(slot, (holder, modifier) -> {
            if (holder.equals(attribute) && modifier.operation() == AttributeModifier.Operation.ADD_VALUE) total[0] += modifier.amount();
        });
        return total[0];
    }

    /**
     * The puppet wears copies of the gear so it shows; the invisible body gets the stats instead of the items,
     * because invisible mobs still render armour and held items and could drop them.
     */
    private static void equip(Mob body, Mannequin puppet, Gear gear) {
        double armor = 0.0;
        double toughness = 0.0;
        for (int i = 0; i < Math.min(ARMOR.length, gear.armor().size()); i++) {
            ItemStack stack = gear.armor().get(i);
            if (stack.isEmpty()) continue;
            puppet.setItemSlot(ARMOR[i], stack.copy());
            armor += sum(stack, ARMOR[i], Attributes.ARMOR);
            toughness += sum(stack, ARMOR[i], Attributes.ARMOR_TOUGHNESS);
        }
        if (!gear.weapon().isEmpty()) puppet.setItemSlot(EquipmentSlot.MAINHAND, gear.weapon().copy());
        raise(body.getAttribute(Attributes.ARMOR), armor);
        raise(body.getAttribute(Attributes.ARMOR_TOUGHNESS), toughness);
        // Players hit for 1 + weapon damage; keep the husk's own punch if it is stronger.
        raise(body.getAttribute(Attributes.ATTACK_DAMAGE), 1.0 + gear.damage());
    }

    private static void raise(@Nullable AttributeInstance attribute, double value) {
        if (attribute != null && value > attribute.getBaseValue()) attribute.setBaseValue(value);
    }

    private RisenBearers() {}
}
