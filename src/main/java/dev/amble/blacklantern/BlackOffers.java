package dev.amble.blacklantern;

import dev.amble.blacklantern.mixin.RingOffersInvoker;
import dev.amble.core.items.PowerRingItem;
import dev.amble.core.loyalty.RingLoyalty;
import dev.amble.core.networking.payloads.s2c.TintFlashS2CPayload;
import dev.amble.core.ringpowers.LanternCorps;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.ItemStack;

/** How a Black ring asks to be worn: a yes or no question, never a gift. */
public final class BlackOffers {
    private static final int FLASH_TICKS = 60;
    private static final int BLACK_REFUND = 2;

    public static boolean offerBlack(ServerPlayer player, ItemStack ring, boolean forged) {
        if (forged && PowerRingItem.getWornCorps(player).orElse(null) == LanternCorps.BLACK) {
            give(player, ring);
            return true;
        }
        if (RingLoyalty.awaiting(player)) return false;
        ServerPlayNetworking.send(player, new TintFlashS2CPayload(LanternCorps.BLACK.color(), FLASH_TICKS));
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2.0F, 0.5F);
        player.sendSystemMessage(Component.translatable("message.brightestday.offer.black").withStyle(ChatFormatting.ITALIC).withColor(LanternCorps.BLACK.color()));
        RingLoyalty.offer(player, ring, new RingLoyalty.Offer() {
            @Override
            public boolean accept(ServerPlayer bearer, ItemStack offered) {
                if (RingOffersInvoker.blacklantern$accepted(bearer, LanternCorps.BLACK)) return true;
                if (forged) give(bearer, offered.copy());
                return false;
            }

            @Override
            public void refuse(ServerPlayer bearer, ItemStack offered) {
                if (!forged) {
                    bearer.sendSystemMessage(Component.translatable("message.brightestday.offer.refused").withStyle(ChatFormatting.GRAY));
                    return;
                }
                give(bearer, new ItemStack(BlackItems.DARK_MATTER, BLACK_REFUND));
                bearer.sendSystemMessage(Component.translatable("message.brightestday.offer.black_refused").withStyle(ChatFormatting.GRAY));
            }
        });
        return true;
    }

    private static void give(ServerPlayer player, ItemStack stack) {
        if (!player.addItem(stack)) player.drop(stack, false, Prediction.SERVER_ONLY);
    }

    private BlackOffers() {}
}
