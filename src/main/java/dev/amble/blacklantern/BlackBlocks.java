package dev.amble.blacklantern;

import dev.amble.core.forge.BatteryCoreBlock;
import dev.amble.core.forge.DarkMatterAnvilBlock;
import dev.amble.core.ringpowers.LanternCorps;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

import java.util.function.Function;

/** Black Lantern blocks. They use the addon's own blacklantern namespace. */
public final class BlackBlocks {
    public static final Block BLACK_BATTERY_CORE = registerBlockWithItem("black_battery_core",
            properties -> new BatteryCoreBlock(LanternCorps.BLACK, () -> Blocks.DEEPSLATE_TILES, properties.strength(5.0F, 1200.0F).requiresCorrectToolForDrops().pushReaction(PushReaction.IMMOVEABLE)
                    .sound(SoundType.DEEPSLATE_TILES).lightLevel(_ -> 4).mapColor(MapColor.COLOR_BLACK)),
            new Item.Properties());

    public static final Block DARK_MATTER_ANVIL = registerBlockWithItem("dark_matter_anvil",
            properties -> new DarkMatterAnvilBlock(properties.strength(50.0F, 1200.0F).requiresCorrectToolForDrops().noOcclusion()
                    .sound(SoundType.ANVIL).mapColor(MapColor.COLOR_BLACK).pushReaction(PushReaction.IMMOVEABLE)),
            new Item.Properties().fireResistant());

    private static <T extends Block> T registerBlockWithItem(String name, Function<BlockBehaviour.Properties, T> function, Item.Properties itemProperties) {
        Identifier id = BlackLantern.id(name);
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);
        T block = function.apply(BlockBehaviour.Properties.of().setId(blockKey));
        Registry.register(BuiltInRegistries.BLOCK, blockKey, block);

        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);
        Registry.register(BuiltInRegistries.ITEM, itemKey, new BlockItem(block, itemProperties.setId(itemKey).useBlockDescriptionPrefix()));
        return block;



    }
    public static final Block DARK_MATTER_BLOCK = registerBlockWithItem("dark_matter_block",
            properties -> new Block(properties.strength(5.0F, 6.0F).requiresCorrectToolForDrops()
                    .sound(SoundType.METAL).mapColor(MapColor.COLOR_BLACK)),
            new Item.Properties());

    public static void init() {}

    private BlackBlocks() {}
}
