package dev.amble.blacklantern;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

import java.util.function.Function;

/** Black Lantern items. They use the addon's own blacklantern namespace. */
public final class BlackItems {
    public static final Item DARK_MATTER_SHARD = register("dark_matter_shard", id -> new Item(new Item.Properties()
            .setId(ResourceKey.create(Registries.ITEM, id)).rarity(Rarity.RARE).fireResistant()));
    public static final Item DARK_MATTER = register("dark_matter", id -> new Item(new Item.Properties()
            .setId(ResourceKey.create(Registries.ITEM, id)).rarity(Rarity.EPIC).fireResistant()));
    public static final Item DARK_MATTER_INGOT = register("dark_matter_ingot", id -> new Item(new Item.Properties()
            .setId(ResourceKey.create(Registries.ITEM, id)).rarity(Rarity.EPIC).fireResistant()));
    public static final Item DEATH_TAB = register("death_tab", id -> new Item(new Item.Properties()
            .setId(ResourceKey.create(Registries.ITEM, id)).stacksTo(1)));

    private static Item register(String name, Function<Identifier, Item> factory) {
        Identifier id = BlackLantern.id(name);
        return Registry.register(BuiltInRegistries.ITEM, id, factory.apply(id));
    }

    public static void init() {}

    private BlackItems() {}
}
