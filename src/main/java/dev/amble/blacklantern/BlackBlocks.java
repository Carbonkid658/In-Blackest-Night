package dev.amble.blacklantern;

import dev.amble.core.blocks.DeadCarvedPumpkinBlock;
import dev.amble.core.blocks.DeadPumpkinBlock;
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
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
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

    public static final Block DEAD_LOG = registerBlockWithItem("dead_log",
            properties -> new RotatedPillarBlock(properties.strength(2.0F).sound(SoundType.WOOD).mapColor(MapColor.COLOR_GRAY).ignitedByLava()),
            new Item.Properties());

    public static final Block STRIPPED_DEAD_LOG = registerBlockWithItem("stripped_dead_log",
            properties -> new RotatedPillarBlock(properties.strength(2.0F).sound(SoundType.WOOD).mapColor(MapColor.COLOR_GRAY).ignitedByLava()),
            new Item.Properties());

    public static final Block DEAD_PLANKS = registerBlockWithItem("dead_planks",
            properties -> new Block(properties.strength(2.0F, 3.0F).sound(SoundType.WOOD).mapColor(MapColor.COLOR_GRAY).ignitedByLava()),
            new Item.Properties());

    public static final Block DEAD_PLANK_STAIRS = registerBlockWithItem("dead_plank_stairs",
            properties -> new StairBlock(DEAD_PLANKS.defaultBlockState(), properties.strength(2.0F, 3.0F).sound(SoundType.WOOD).mapColor(MapColor.COLOR_GRAY).ignitedByLava()),
            new Item.Properties());

    public static final Block DEAD_PLANK_SLAB = registerBlockWithItem("dead_plank_slab",
            properties -> new SlabBlock(properties.strength(2.0F, 3.0F).sound(SoundType.WOOD).mapColor(MapColor.COLOR_GRAY).ignitedByLava()),
            new Item.Properties());

    public static final Block DEAD_PLANK_FENCE = registerBlockWithItem("dead_plank_fence",
            properties -> new FenceBlock(properties.strength(2.0F, 3.0F).sound(SoundType.WOOD).mapColor(MapColor.COLOR_GRAY).ignitedByLava()),
            new Item.Properties());

    public static final Block DEAD_HAY = registerBlockWithItem("dead_hay",
            properties -> new RotatedPillarBlock(properties.strength(0.5F).sound(SoundType.GRASS).mapColor(MapColor.COLOR_GRAY)),
            new Item.Properties());

    public static final Block DEAD_MELON = registerBlockWithItem("dead_melon",
            properties -> new Block(properties.strength(1.0F).sound(SoundType.WOOD).mapColor(MapColor.COLOR_GRAY)),
            new Item.Properties());

    public static final Block DEAD_PUMPKIN = registerBlockWithItem("dead_pumpkin",
            properties -> new DeadPumpkinBlock(properties.strength(1.0F).sound(SoundType.WOOD).mapColor(MapColor.COLOR_GRAY)),
            new Item.Properties());

    public static final Block DEAD_CARVED_PUMPKIN = registerBlockWithItem("dead_carved_pumpkin",
            properties -> new DeadCarvedPumpkinBlock(properties.strength(1.0F).sound(SoundType.WOOD).mapColor(MapColor.COLOR_GRAY)),
            new Item.Properties());

    public static final Block DEAD_JACK_O_LANTERN = registerBlockWithItem("dead_jack_o_lantern",
            properties -> new DeadCarvedPumpkinBlock(properties.strength(1.0F).sound(SoundType.WOOD).mapColor(MapColor.COLOR_GRAY).lightLevel(_ -> 15)),
            new Item.Properties());

    public static final Block SOUL_MOSS = registerBlockWithItem("soul_moss",
            properties -> new Block(properties.strength(0.1F).sound(SoundType.MOSS).mapColor(MapColor.COLOR_GRAY)),
            new Item.Properties());

    public static final Block SOUL_CLAY = registerBlockWithItem("soul_clay",
            properties -> new Block(properties.strength(0.6F).sound(SoundType.GRAVEL).mapColor(MapColor.COLOR_GRAY)),
            new Item.Properties());

    private static <T extends Block> T registerBlockWithItem(String name, Function<BlockBehaviour.Properties, T> function, Item.Properties itemProperties) {
        Identifier id = BlackLantern.id(name);
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);
        T block = function.apply(BlockBehaviour.Properties.of().setId(blockKey));
        Registry.register(BuiltInRegistries.BLOCK, blockKey, block);

        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);
        Registry.register(BuiltInRegistries.ITEM, itemKey, new BlockItem(block, itemProperties.setId(itemKey).useBlockDescriptionPrefix()));
        return block;
    }

    public static void init() {}

    private BlackBlocks() {}
}
