package dev.amble.blacklantern.client;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.amble.blacklantern.BlackBlocks;
import dev.amble.blacklantern.BlackForge;
import dev.amble.blacklantern.BlackItems;
import dev.amble.blacklantern.BlackLantern;
import dev.amble.client.compat.jei.ForgeCategory;
import dev.amble.client.compat.jei.ForgeDisplay;
import dev.amble.core.progression.Emotion;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.server.MinecraftServer;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** JEI support: notes on the Black Lantern's blocks and items, the Dark Matter Anvil's forge recipes, and the addon's crafting recipes. */
public class BlackLanternJeiPlugin implements IModPlugin {
    public static final IRecipeType<ForgeDisplay> DARK_MATTER_ANVIL = IRecipeType.create(BlackLantern.id("dark_matter_anvil"), ForgeDisplay.class);

    @Override
    public Identifier getPluginUid() {
        return BlackLantern.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new ForgeCategory(DARK_MATTER_ANVIL, BlackBlocks.DARK_MATTER_ANVIL, registration.getJeiHelpers().getGuiHelper()) {
            /** Only the arrow: IBD's emotion and lava lines don't apply to the Dark Matter Anvil. */
            @Override
            public void createRecipeExtras(IRecipeExtrasBuilder builder, ForgeDisplay display, IFocusGroup focuses) {
                builder.addRecipeArrowWidget().setPosition(78, 5);
            }
        });
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(DARK_MATTER_ANVIL, BlackForge.recipes().stream().map(recipe -> ForgeDisplay.of(recipe, Emotion.FEAR, false)).toList());
        registration.addIngredientInfo(BlackBlocks.BLACK_BATTERY_CORE, Component.translatable("jei.brightestday.info.black_battery_core"));
        registration.addIngredientInfo(BlackBlocks.DARK_MATTER_ANVIL, Component.translatable("jei.brightestday.info.dark_matter_anvil"));
        registration.addIngredientInfo(BlackItems.DARK_MATTER, Component.translatable("jei.brightestday.info.dark_matter"));
        registration.addIngredientInfo(BlackItems.DARK_MATTER_INGOT, Component.translatable("jei.blacklantern.info.dark_matter_ingot"));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addCraftingStation(DARK_MATTER_ANVIL, BlackBlocks.DARK_MATTER_ANVIL);
    }

    /** Crafting recipes are no longer sent to clients, so add the addon's own (anvil, block, infused soul sand...) from the mod jar, like IBD does. */
    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection == null) return;
        Set<ResourceKey<Recipe<?>>> known;
        try (Stream<RecipeHolder<CraftingRecipe>> existing = runtime.getRecipeManager().createRecipeLookup(RecipeTypes.CRAFTING).includeHidden().get()) {
            known = existing.map(RecipeHolder::id).collect(Collectors.toSet());
        }
        List<RecipeHolder<CraftingRecipe>> missing = crafting(connection.registryAccess()).stream().filter(holder -> !known.contains(holder.id())).toList();
        BlackLantern.LOGGER.info("JEI: adding {} Black Lantern crafting recipes", missing.size());
        if (!missing.isEmpty()) runtime.getRecipeManager().addRecipes(RecipeTypes.CRAFTING, missing);
    }

    private static List<RecipeHolder<CraftingRecipe>> crafting(HolderLookup.Provider registries) {
        List<RecipeHolder<CraftingRecipe>> recipes = new ArrayList<>();
        // Singleplayer: ask the built-in server, which has every recipe loaded.
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        if (server != null) {
            for (RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
                if (holder.id().identifier().getNamespace().equals(BlackLantern.MOD_ID) && holder.value() instanceof CraftingRecipe crafting) {
                    recipes.add(new RecipeHolder<>(holder.id(), crafting));
                }
            }
            BlackLantern.LOGGER.info("JEI: found {} Black Lantern crafting recipes on the singleplayer server", recipes.size());
            if (!recipes.isEmpty()) return recipes;
        }
        // Multiplayer: read the recipe files from the mod jar.
        RegistryOps<com.google.gson.JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, registries);
        // Check every root: in a dev run classes and resources live in different folders.
        List<Path> roots = FabricLoader.getInstance().getModContainer(BlackLantern.MOD_ID).map(mod -> mod.getRootPaths()).orElse(List.of());
        for (Path base : roots) {
        Path root = base.resolve("data/blacklantern/recipe");
        if (!Files.isDirectory(root)) continue;
        try (Stream<Path> files = Files.walk(root)) {
            for (Path file : files.filter(path -> path.toString().endsWith(".json")).toList()) {
                String name = root.relativize(file).toString().replace('\\', '/');
                ResourceKey<Recipe<?>> key = ResourceKey.create(Registries.RECIPE, BlackLantern.id(name.substring(0, name.length() - ".json".length())));
                try (Reader reader = Files.newBufferedReader(file)) {
                    Recipe.CODEC.parse(ops, JsonParser.parseReader(reader))
                            .resultOrPartial(error -> BlackLantern.LOGGER.warn("JEI: could not read recipe {}: {}", key, error)).ifPresent(recipe -> {
                        if (recipe instanceof CraftingRecipe crafting) recipes.add(new RecipeHolder<>(key, crafting));
                    });
                }
            }
        } catch (Exception e) {
            BlackLantern.LOGGER.warn("Could not read Black Lantern recipes for JEI", e);
        }
        }
        BlackLantern.LOGGER.info("JEI: found {} Black Lantern crafting recipes", recipes.size());
        return recipes;
    }
}
