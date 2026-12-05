package dev.amble.blacklantern.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.amble.blacklantern.BlackOffers;
import dev.amble.core.forge.SpectrumForgeBlock;
import dev.amble.core.items.PowerRingItem;
import dev.amble.core.ringpowers.LanternCorps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A freshly forged Black ring asks its smith to wear it instead of dropping on the anvil. */
@Mixin(SpectrumForgeBlock.class)
public abstract class SpectrumForgeBlockMixin {
    @WrapOperation(method = "craft", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private static boolean blacklantern$offerBlack(ServerLevel level, Entity entity, Operation<Boolean> original, @Local(argsOnly = true) Player player) {
        if (player instanceof ServerPlayer bearer && entity instanceof ItemEntity item
                && PowerRingItem.getCorps(item.getItem()).orElse(null) == LanternCorps.BLACK
                && BlackOffers.offerBlack(bearer, item.getItem(), true)) {
            return false;
        }
        return original.call(level, entity);
    }
}
