package dev.amble.blacklantern;

import com.jcraft.jorbis.Block;
import dev.amble.core.BrightestDayComponents;
import dev.amble.core.BrightestDayItems;
import dev.amble.core.forge.ForgeRecipe;
import dev.amble.core.ringpowers.LanternCorps;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/** What the Dark Matter Anvil can forge. */
public final class BlackForge {
    public static List<ForgeRecipe> recipes() {
        return List.of(
                new ForgeRecipe("ring", List.of(new ItemStack(BlackItems.DARK_MATTER_INGOT, 2), new ItemStack(Items.WITHER_SKELETON_SKULL), new ItemStack(Items.BONE_BLOCK, 4)), 0,
                        player -> List.of(ring())),
                new ForgeRecipe("core", List.of(new ItemStack(BlackBlocks.DARK_MATTER_BLOCK, 2), new ItemStack(Items.WITHER_SKELETON_SKULL), new ItemStack(Items.NETHERITE_INGOT, 2)), 0,
                        player -> List.of(new ItemStack(BlackBlocks.BLACK_BATTERY_CORE))));
    }

    private static ItemStack ring() {
        ItemStack ring = new ItemStack(BrightestDayItems.ring(LanternCorps.BLACK));
        ring.set(BrightestDayComponents.POWER_TYPE, 0);
        ring.set(BrightestDayComponents.DORMANT, true);
        return ring;
    }

    private BlackForge() {}
}
