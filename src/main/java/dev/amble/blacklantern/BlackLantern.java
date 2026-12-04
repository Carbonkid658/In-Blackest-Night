package dev.amble.blacklantern;

import dev.amble.blacklantern.mixin.RingLoyaltyAccessor;
import dev.amble.core.BrightestDayComponents;
import dev.amble.core.BrightestDayItems;
import dev.amble.core.black.BlackCooldowns;
import dev.amble.core.black.BlackHunger;
import dev.amble.core.black.BlackLanterns;
import dev.amble.core.black.BlackSculk;
import dev.amble.core.black.BlackSouls;
import dev.amble.core.black.BlackThralls;
import dev.amble.core.black.DarkMatter;
import dev.amble.core.black.LifeDrain;
import dev.amble.core.black.RisenBearers;
import dev.amble.core.black.Shroud;
import dev.amble.core.forge.ForgeHammer;
import dev.amble.core.heart.BlackHeart;
import dev.amble.core.ringpowers.LanternCorps;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BlackLantern implements ModInitializer {
    public static final String MOD_ID = "blacklantern";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static final CreativeModeTab TAB = Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("black_lantern"),
            FabricCreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.blacklantern.black_lantern"))
                    .icon(() -> new ItemStack(BrightestDayItems.ring(LanternCorps.BLACK)))
                    .displayItems((parameters, output) -> {
                        ItemStack ring = new ItemStack(BrightestDayItems.ring(LanternCorps.BLACK));
                        ring.set(BrightestDayComponents.DORMANT, true);
                        output.accept(ring);
                        output.accept(BlackBlocks.BLACK_BATTERY_CORE);
                        output.accept(BlackBlocks.DARK_MATTER_ANVIL);
                        output.accept(BlackItems.DARK_MATTER_SHARD);
                        output.accept(BlackItems.DARK_MATTER);
                        output.accept(BlackBlocks.DEAD_LOG);
                        output.accept(BlackBlocks.STRIPPED_DEAD_LOG);
                        output.accept(BlackBlocks.DEAD_PLANKS);
                        output.accept(BlackBlocks.DEAD_PLANK_STAIRS);
                        output.accept(BlackBlocks.DEAD_PLANK_SLAB);
                        output.accept(BlackBlocks.DEAD_PLANK_FENCE);
                        output.accept(BlackBlocks.DEAD_HAY);
                        output.accept(BlackBlocks.DEAD_MELON);
                        output.accept(BlackBlocks.DEAD_PUMPKIN);
                        output.accept(BlackBlocks.DEAD_CARVED_PUMPKIN);
                        output.accept(BlackBlocks.DEAD_JACK_O_LANTERN);
                        output.accept(BlackBlocks.SOUL_MOSS);
                        output.accept(BlackBlocks.SOUL_CLAY);
                    })
                    .build());

    @Override
    public void onInitialize() {
        BlackLanternConfig.load();
        BlackTriggers.init();
        BlackItems.init();
        BlackBlocks.init();
        BlackPowers.init();
        BlackMilestones.init();

        RingLoyaltyAccessor.blacklantern$giftable().add(LanternCorps.BLACK);
        RingLoyaltyAccessor.blacklantern$silent().remove(LanternCorps.BLACK);

        BlackHeart.init();
        DarkMatter.init();
        BlackCooldowns.init();
        BlackLanterns.init();
        BlackHunger.init();
        BlackThralls.init();
        LifeDrain.init();
        Shroud.init();
        RisenBearers.init();
        BlackSculk.init();
        BlackSouls.init();
        BlackBattery.init();

        AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> {
            if (player instanceof ServerPlayer smith && level instanceof ServerLevel server && ForgeHammer.forging(smith)) DarkMatter.clang(server, pos, smith);
            return InteractionResult.PASS;
        });
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
