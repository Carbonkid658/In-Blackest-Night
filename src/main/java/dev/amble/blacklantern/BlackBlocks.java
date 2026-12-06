package dev.amble.blacklantern;

import dev.amble.blacklantern.block.DarkMatterBlock;
import dev.amble.blacklantern.block.DarkMatterBlockEntity;
import dev.amble.core.forge.BatteryCoreBlock;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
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
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoulSandBlock;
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

    /** Storage block for 9 Dark Matter Ingots, textured with the End Portal starfield image. */
    public static final Block DARK_MATTER_BLOCK = registerBlockWithItem("dark_matter_block",
            properties -> new DarkMatterBlock(properties.strength(50.0F, 1200.0F).requiresCorrectToolForDrops()
                    .sound(SoundType.NETHERITE_BLOCK).mapColor(MapColor.COLOR_BLACK)),
            new Item.Properties().fireResistant());

    /** Creative-only Block of Dark Matter: looks the same but is unbreakable and blast-proof like bedrock. No recipe. */
    public static final Block DEV_DARK_MATTER_BLOCK = registerBlockWithItem("dev_dark_matter_block",
            properties -> new DarkMatterBlock(properties.strength(-1.0F, 3600000.0F).noLootTable().isValidSpawn((state, level, pos, type) -> false)
                    .sound(SoundType.NETHERITE_BLOCK).mapColor(MapColor.COLOR_BLACK)),
            new Item.Properties().fireResistant());

    public static final BlockEntityType<DarkMatterBlockEntity> DARK_MATTER_BLOCK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
            BlackLantern.id("dark_matter_block"), FabricBlockEntityTypeBuilder.create(DarkMatterBlockEntity::new, DARK_MATTER_BLOCK, DEV_DARK_MATTER_BLOCK).build());

    /** Soul sand infused with sculk. Behaves like soul sand (slows, soul fire, soul speed, bubble columns). */
    public static final Block INFUSED_SOUL_SAND = registerBlockWithItem("infused_soul_sand", BlockBehaviour.Properties.ofFullCopy(Blocks.SOUL_SAND),
            SoulSandBlock::new, new Item.Properties());

    private static <T extends Block> T registerBlockWithItem(String name, Function<BlockBehaviour.Properties, T> function, Item.Properties itemProperties) {
        return registerBlockWithItem(name, BlockBehaviour.Properties.of(), function, itemProperties);
    }

    private static <T extends Block> T registerBlockWithItem(String name, BlockBehaviour.Properties base, Function<BlockBehaviour.Properties, T> function, Item.Properties itemProperties) {
        Identifier id = BlackLantern.id(name);
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);
        T block = function.apply(base.setId(blockKey));
        Registry.register(BuiltInRegistries.BLOCK, blockKey, block);

        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);
        Registry.register(BuiltInRegistries.ITEM, itemKey, new BlockItem(block, itemProperties.setId(itemKey).useBlockDescriptionPrefix()));
        return block;
    }

    public static void init() {}

    private BlackBlocks() {}
}
