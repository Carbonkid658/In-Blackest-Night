package dev.amble.core.forge;

import dev.amble.blacklantern.BlackColors;
import dev.amble.blacklantern.BlackForge;
import dev.amble.core.black.DarkMatter;
import dev.amble.core.items.PowerRingItem;
import dev.amble.core.progression.CorpsCaps;
import dev.amble.core.progression.Emotion;
import dev.amble.core.ringpowers.LanternCorps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/**
 * The Black Lantern's forge. It borrows the Spectrum Forge's block states and hammer, but answers to no emotion:
 * it only works in the Deep Dark, away from any light but a ring's.
 */
public class DarkMatterAnvilBlock extends SpectrumForgeBlock {
    private static final VoxelShape BASE = Block.box(2.0, 0.0, 2.0, 14.0, 4.0, 14.0);
    private static final VoxelShape X_AXIS = Shapes.or(BASE, Block.box(3.0, 4.0, 4.0, 13.0, 5.0, 12.0),
            Block.box(4.0, 5.0, 6.0, 12.0, 10.0, 10.0), Block.box(0.0, 10.0, 3.0, 16.0, 16.0, 13.0));
    private static final VoxelShape Z_AXIS = Shapes.or(BASE, Block.box(4.0, 4.0, 3.0, 12.0, 5.0, 13.0),
            Block.box(6.0, 5.0, 4.0, 10.0, 10.0, 12.0), Block.box(3.0, 10.0, 0.0, 13.0, 16.0, 16.0));

    public DarkMatterAnvilBlock(Properties properties) {
        super(Emotion.FEAR, false, BlackForge::recipes, properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.X ? X_AXIS : Z_AXIS;
    }

    private static ForgeRecipe recipe(BlockState state) {
        List<ForgeRecipe> recipes = BlackForge.recipes();
        return recipes.get(state.getValue(MODE) % recipes.size());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        int color = BlackColors.TEXT;

        if (player.isSecondaryUseActive()) {
            BlockState next = state.setValue(MODE, (state.getValue(MODE) + 1) % BlackForge.recipes().size());
            level.setBlockAndUpdate(pos, next);
            player.sendOverlayMessage(recipe(next).describe().copy().withColor(color));
            level.playSound(null, pos, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.6F, 1.2F);
            return InteractionResult.SUCCESS_SERVER;
        }

        ForgeRecipe recipe = recipe(state);
        if (!player.hasInfiniteMaterials() && !DarkMatter.forgeable(level, pos)) {
            player.sendOverlayMessage(Component.translatable("forge.brightestday.ritual.black").withColor(color));
            return InteractionResult.SUCCESS_SERVER;
        }
        for (ItemStack output : recipe.outputs().apply(player)) {
            if (output.getItem() instanceof PowerRingItem && !CorpsCaps.check(player, output)) return InteractionResult.SUCCESS_SERVER;
        }
        if (!recipe.affordable(player)) {
            player.sendOverlayMessage(recipe.describe().copy().withColor(color));
            return InteractionResult.SUCCESS_SERVER;
        }

        if (!(player instanceof ServerPlayer smith) || !(level instanceof ServerLevel server) || ForgeHammer.forging(smith)) return InteractionResult.SUCCESS_SERVER;

        List<ItemStack> taken = recipe.consume(player);
        ForgeHammer.begin(smith, server, pos, recipe, color, false, taken);
        return InteractionResult.SUCCESS_SERVER;
    }
}
