package dev.amble.blacklantern.client;

import dev.amble.blacklantern.BlackBlocks;
import dev.amble.blacklantern.BlackItems;
import dev.amble.blacklantern.BlackLantern;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** JEI notes on the Black Lantern's blocks and items. */
public class BlackLanternJeiPlugin implements IModPlugin {
    @Override
    public Identifier getPluginUid() {
        return BlackLantern.id("jei");
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addIngredientInfo(BlackBlocks.BLACK_BATTERY_CORE, Component.translatable("jei.brightestday.info.black_battery_core"));
        registration.addIngredientInfo(BlackBlocks.DARK_MATTER_ANVIL, Component.translatable("jei.brightestday.info.dark_matter_anvil"));
        registration.addIngredientInfo(BlackItems.DARK_MATTER, Component.translatable("jei.brightestday.info.dark_matter"));
        registration.addIngredientInfo(BlackItems.DARK_MATTER_INGOT, Component.translatable("jei.blacklantern.info.dark_matter_ingot"));
    }
}
