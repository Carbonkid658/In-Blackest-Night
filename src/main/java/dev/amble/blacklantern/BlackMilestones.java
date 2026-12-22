package dev.amble.blacklantern;

import dev.amble.blacklantern.mixin.MilestonesInvoker;
import dev.amble.core.BrightestDayAttachments;
import dev.amble.core.black.BlackLanterns;
import dev.amble.core.black.BlackThralls;
import dev.amble.core.progression.Milestone;
import dev.amble.core.progression.RingRanks;
import dev.amble.core.progression.Trigger;
import dev.amble.core.ringpowers.LanternCorps;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

/** The Black Lantern's rank milestones, added to In Brightest Day's milestone pools. */
public final class BlackMilestones {
    private static final int LEGION_SECONDS = 120;
    /** How many different corps a Blackest Night needs a bearer from. */
    private static final int BLACKEST_NIGHT_CORPS = 3;
    private static final int GRAVE_EACH = 5;
    private static final int ELDER_WORTH = 5;

    /** Solo Reaper progress: Wither Skeleton kills in the low byte, Iron Golem kills in the next, each counted up to GRAVE_EACH. */
    public static final AttachmentType<Integer> GRAVE_KILLS = AttachmentRegistry.<Integer>builder()
            .initializer(() -> 0)
            .persistent(Codec.INT)
            .buildAndRegister(BlackLantern.id("grave_kills"));

    public static void init() {
        LanternCorps black = LanternCorps.BLACK;
//        pool(black, 2, "black_raise", 25, BlackTriggers.RAISE, always());
        pool(black, 2, "black_heart_rip", 5, BlackTriggers.HEART_RIP, always());
        pool(black, 2, "black_feed_charge", 1000, BlackTriggers.FEED_CHARGE, always());
        pool(black, 2, "black_night_hunt", 10, Trigger.KILL, (player, context) -> hostile().test(player, context) && player.level().isDarkOutside());

        versus(black, 3, "black_reaper", 3, Trigger.KILL, bearer(), Milestone.Mode.ACCUMULATE,
                "black_grave_hunt", GRAVE_EACH * 2, Trigger.KILL, BlackMilestones::graveHunt);
//        keep(black, 3, "black_legion", LEGION_SECONDS, (player, context) -> BlackThralls.count(player) >= 4);
        pool(black, 3, "black_spectrum_feast", 1, BlackTriggers.FEED_ALL, always());
//        pool(black, 3, "black_thrall_kills", 25, BlackTriggers.THRALL_KILL, always());

        versus(black, 4, "black_blackest_night", BLACKEST_NIGHT_CORPS, BlackTriggers.BEARER_KILL, always(), Milestone.Mode.DISTINCT,
                "black_human_reaper", 20, Trigger.KILL, BlackMilestones::human);
//        pool(black, 4, "black_army", 1, Trigger.SECOND, (player, context) -> BlackThralls.count(player) >= 6 && BlackLanterns.full(player));
        pool(black, 4, "black_guardians", 15, BlackTriggers.GUARDIAN_KILL, always());
        pool(black, 4, "black_warden", 1, Trigger.KILL, type(EntityTypes.WARDEN));
    }

    /** Kill hooks for milestones In Brightest Day's own KILL trigger can't weigh. An Elder Guardian is worth 5 Guardians. */
    public static void onKill(ServerPlayer killer, LivingEntity victim) {
        if (victim.getType() == EntityTypes.ELDER_GUARDIAN) RingRanks.fire(killer, BlackTriggers.GUARDIAN_KILL, Milestone.Context.of(victim), ELDER_WORTH);
        else if (victim.getType() == EntityTypes.GUARDIAN) RingRanks.fire(killer, BlackTriggers.GUARDIAN_KILL, Milestone.Context.of(victim), 1);
    }

    /** 5 Wither Skeletons and 5 Iron Golems: each kind only counts until it has given its 5. */
    private static boolean graveHunt(ServerPlayer player, Milestone.Context context) {
        if (context.target() == null) return false;
        int shift;
        if (context.target().getType() == EntityTypes.WITHER_SKELETON) shift = 0;
        else if (context.target().getType() == EntityTypes.IRON_GOLEM) shift = 8;
        else return false;
        int packed = player.getAttachedOrElse(GRAVE_KILLS, 0);
        int count = (packed >> shift) & 0xFF;
        if (count >= GRAVE_EACH) return false;
        player.setAttached(GRAVE_KILLS, (packed & ~(0xFF << shift)) | ((count + 1) << shift));
        return true;
    }

    /** Humans: villagers, wandering traders, witches and every kind of illager. */
    private static boolean human(ServerPlayer player, Milestone.Context context) {
        return type(EntityTypes.VILLAGER, EntityTypes.WANDERING_TRADER, EntityTypes.WITCH, EntityTypes.PILLAGER,
                EntityTypes.VINDICATOR, EntityTypes.EVOKER, EntityTypes.ILLUSIONER).test(player, context);
    }

    private static void pool(LanternCorps corps, int tier, String key, int goal, Trigger trigger, Milestone.Condition condition) {
        MilestonesInvoker.blacklantern$add(new Milestone(key, corps, tier, goal, trigger, condition, Milestone.Mode.ACCUMULATE, null));
    }

    private static void keep(LanternCorps corps, int tier, String key, int seconds, Milestone.Condition condition) {
        MilestonesInvoker.blacklantern$add(new Milestone(key, corps, tier, seconds, Trigger.SECOND, condition, Milestone.Mode.STREAK, null));
    }

    private static void versus(LanternCorps corps, int tier, String key, int goal, Trigger trigger, Milestone.Condition condition, Milestone.Mode mode,
                               String soloKey, int soloGoal, Trigger soloTrigger, Milestone.Condition soloCondition) {
        MilestonesInvoker.blacklantern$register(new Milestone(soloKey, corps, tier, soloGoal, soloTrigger, soloCondition, Milestone.Mode.ACCUMULATE, null));
        MilestonesInvoker.blacklantern$add(new Milestone(key, corps, tier, goal, trigger, condition, mode, soloKey));
    }

    private static Milestone.Condition always() {
        return (player, context) -> true;
    }

    private static Milestone.Condition hostile() {
        return (player, context) -> context.target() instanceof Enemy;
    }

    private static Milestone.Condition type(EntityType<?>... types) {
        return (player, context) -> {
            if (context.target() == null) return false;
            for (EntityType<?> type : types) if (context.target().getType() == type) return true;
            return false;
        };
    }

    private static Milestone.Condition bearer() {
        return (player, context) -> context.target() instanceof Player victim && !BrightestDayAttachments.getRing(victim).isEmpty();
    }

    private BlackMilestones() {}
}
