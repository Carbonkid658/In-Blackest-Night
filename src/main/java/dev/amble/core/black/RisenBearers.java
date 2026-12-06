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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class RisenBearers {
    public static final String PUPPET_TAG = "brightestday_risen";
    private static final String RINGLESS = "none";
    private static final int MAX_RINGLESS = 3;
    private static final int POWER_INTERVAL = 120;
    /** The Star Sapphire crystal prison waits 5 seconds longer than the other Risen powers. */
    private static final int PRISON_INTERVAL = POWER_INTERVAL + 100;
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

    public static final int MAX_STORED = 9;
    private static final int RINGLESS_COLOR = 0xAAAAAA;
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

    public static boolean isPuppet(Entity entity) {
        return PUPPETS.containsKey(entity.getUUID());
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
        while (souls.size() > MAX_STORED) souls.removeFirst();
        owner.setAttached(STORED, List.copyOf(souls));

        ServerLevel level = owner.level();
        Vec3 at = slain.position();
        if (slain.level() == level) level.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y + 1.0, at.z, 20, 0.3, 0.8, 0.3, 0.03);
        level.playSound(null, owner.getX(), owner.getY(), owner.getZ(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.0F, 0.6F);
        owner.sendSystemMessage(Component.translatable("message.blacklantern.risen.stored", soul.label()).withColor(BlackColors.TEXT));
    }

    /** Summons the stored soul at the given index beside the owner. Returns false if there is no such soul. */
    public static boolean summon(ServerPlayer owner, int index) {
        List<StoredSoul> souls = new ArrayList<>(stored(owner));
        if (index < 0 || index >= souls.size()) return false;
        StoredSoul soul = souls.get(index);
        LanternCorps corps = soul.lanternCorps();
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
        Vec3 look = owner.getLookAngle().multiply(1.0, 0.0, 1.0);
        Vec3 at = owner.position().add(look.lengthSqr() < 1.0E-4 ? Vec3.ZERO : look.normalize().scale(2.0));
        Mob body = EntityTypes.HUSK.create(level, EntitySpawnReason.MOB_SUMMONED);
        Mannequin puppet = Mannequin.create(EntityTypes.MANNEQUIN, level);
        if (body == null || puppet == null) return false;
        body.snapTo(at.x, at.y, at.z, owner.getYRot(), 0.0F);
        body.setInvisible(true);
        body.setSilent(true);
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
            follow(risen);
            ServerPlayer owner = server.getPlayerList().getPlayer(risen.owner);
            if (owner == null || risen.corps == null) continue;
            if (risen.corps == LanternCorps.ORANGE && server.getTickCount() % 20 == 0) hoard(risen, owner);
            long now = body.level().getGameTime();
            if (now < risen.readyAt) continue;
            if (power(risen, owner)) risen.readyAt = now + (risen.corps == LanternCorps.STAR_SAPPHIRE ? PRISON_INTERVAL : POWER_INTERVAL);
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
                send(body, new NovaS2CPayload(body.position().add(0.0, 1.0, 0.0), (float) RED_RANGE, color));
                level.playSound(null, body.getX(), body.getY(), body.getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 0.6F, 1.4F);
                yield true;
            }
            case YELLOW -> {
                if (target == null || body.distanceTo(target) > WHIP_RANGE) yield false;
                bolt(risen, target, true, color);
                target.hurtServer(level, level.damageSources().mobAttack(body), WHIP_DAMAGE);
                target.push(body.position().subtract(target.position()).normalize().scale(0.6));
                target.needsSync = true;
                yield true;
            }
            case GREEN -> {
                if (target == null || body.distanceTo(target) > DISC_RANGE || !body.hasLineOfSight(target)) yield false;
                throwDisc(risen, target, color);
                level.playSound(null, body.getX(), body.getY(), body.getZ(), SoundEvents.TRIDENT_THROW, SoundSource.HOSTILE, 0.6F, 1.4F);
                yield true;
            }
            case BLUE -> {
                boolean healed = false;
                for (Player player : level.getEntitiesOfClass(Player.class, body.getBoundingBox().inflate(HOPE_RANGE),
                        player -> BlackLanterns.wearsBlack(player) && player.getHealth() < player.getMaxHealth())) {
                    player.heal(HOPE_HEAL);
                    bolt(risen, player, false, color);
                    send(body, new NovaS2CPayload(player.position().add(0.0, 1.0, 0.0), 1.5F, color));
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
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, body.getBoundingBox().inflate(HOARD_RANGE))) {
            item.setPos(owner.getX(), owner.getY() + 0.5, owner.getZ());
            item.setNoPickUpDelay();
        }
        for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, body.getBoundingBox().inflate(HOARD_RANGE))) {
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
                disc.target.hurtServer(level, level.damageSources().mobAttack(disc.body), DISC_DAMAGE);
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
