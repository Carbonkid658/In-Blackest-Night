package dev.amble.blacklantern.mixin;

import dev.amble.blacklantern.BlackLanternConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.amble.config.BrightestDayConfig;
import dev.amble.core.items.PowerRingItem;
import dev.amble.core.ringpowers.CorpsSynergy;
import dev.amble.core.ringpowers.LanternCorps;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * The United Spectrum: a Black Lantern near bearers of enough other corps (config blackUnitedSpectrum, default 4) is weakened, as Green is near Yellow.
 */
@Mixin(CorpsSynergy.class)
public abstract class CorpsSynergyMixin {
    @Unique
    private static final double EXIT_MARGIN = 1.25;

    @ModifyExpressionValue(method = "tick", at = @At(value = "NEW", target = "dev/amble/core/ringpowers/CorpsSynergy$State"))
    private static CorpsSynergy.State blacklantern$unitedSpectrum(CorpsSynergy.State next, @Local ServerPlayer player, @Local LanternCorps corps) {
        if (corps != LanternCorps.BLACK) return next;
        CorpsSynergy.State previous = CorpsSynergy.get(player);
        double radius = BrightestDayConfig.get().synergyDreadRadius * (previous.dread() ? EXIT_MARGIN : 1.0);
        Set<LanternCorps> united = blacklantern$nearbyCorps(player, radius);
        united.remove(LanternCorps.BLACK);
        united.remove(LanternCorps.WHITE);
        if (united.size() < BlackLanternConfig.get().blackUnitedSpectrum) return next;
        List<CorpsSynergy.Influence> influences = new ArrayList<>(next.influences());
        united.forEach(other -> influences.add(new CorpsSynergy.Influence(other, false)));
        return new CorpsSynergy.State(next.hope(), next.will(), true, next.boost(), List.copyOf(influences));
    }

    @Unique
    private static Set<LanternCorps> blacklantern$nearbyCorps(ServerPlayer player, double radius) {
        Set<LanternCorps> found = EnumSet.noneOf(LanternCorps.class);
        for (ServerPlayer other : player.level().players()) {
            if (other == player || other.isSpectator() || other.distanceToSqr(player) > radius * radius || !PowerRingItem.hasCharge(other)) continue;
            PowerRingItem.getWornCorps(other).ifPresent(found::add);
        }
        return found;
    }
}
