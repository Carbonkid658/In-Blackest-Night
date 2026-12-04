package dev.amble.blacklantern;

import dev.amble.blacklantern.mixin.MilestonesInvoker;
import dev.amble.core.BrightestDayAttachments;
import dev.amble.core.black.BlackLanterns;
import dev.amble.core.black.BlackThralls;
import dev.amble.core.progression.Milestone;
import dev.amble.core.progression.Trigger;
import dev.amble.core.ringpowers.LanternCorps;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.biome.Biomes;

/** The Black Lantern's rank milestones, added to In Brightest Day's milestone pools. */
public final class BlackMilestones {
    private static final int KEEP_SECONDS = 600;
    /** How many different corps a Blackest Night needs a bearer from. */
    private static final int BLACKEST_NIGHT_CORPS = 3;

    public static void init() {
        LanternCorps black = LanternCorps.BLACK;
        pool(black, 2, "black_raise", 25, BlackTriggers.RAISE, always());
        pool(black, 2, "black_thrall_kills", 50, BlackTriggers.THRALL_KILL, always());
        pool(black, 2, "black_fast", 1, BlackTriggers.FEED_FILL, always());
        pool(black, 2, "black_deep_dark", 10, Trigger.KILL, (player, context) -> hostile().test(player, context) && player.level().isDarkOutside()
                && player.level().getBiome(player.blockPosition()).is(Biomes.DEEP_DARK));
        versus(black, 3, "black_reaper", 3, Trigger.KILL, bearer(), Milestone.Mode.ACCUMULATE,
                "black_reaper_solo", 20, Trigger.KILL, type(EntityTypes.WITHER_SKELETON));
        pool(black, 3, "black_heart_rip", 100, BlackTriggers.HEART_RIP, always());
        keep(black, 3, "black_legion", (player, context) -> BlackThralls.count(player) >= 4);
        pool(black, 3, "black_spectrum_feast", 1, BlackTriggers.FEED_ALL, always());
        pool(black, 4, "black_wither", 1, Trigger.KILL, type(EntityTypes.WITHER));
        pool(black, 4, "black_warden", 1, Trigger.KILL, type(EntityTypes.WARDEN));
        pool(black, 4, "black_army", 1, Trigger.SECOND, (player, context) -> BlackThralls.count(player) >= 6 && BlackLanterns.full(player));
        versus(black, 4, "black_blackest_night", BLACKEST_NIGHT_CORPS, BlackTriggers.BEARER_KILL, always(), Milestone.Mode.DISTINCT,
                "black_blackest_night_solo", 100, BlackTriggers.RAISE, always());
    }

    private static void pool(LanternCorps corps, int tier, String key, int goal, Trigger trigger, Milestone.Condition condition) {
        MilestonesInvoker.blacklantern$add(new Milestone(key, corps, tier, goal, trigger, condition, Milestone.Mode.ACCUMULATE, null));
    }

    private static void keep(LanternCorps corps, int tier, String key, Milestone.Condition condition) {
        MilestonesInvoker.blacklantern$add(new Milestone(key, corps, tier, KEEP_SECONDS, Trigger.SECOND, condition, Milestone.Mode.STREAK, null));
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
