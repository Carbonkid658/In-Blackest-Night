package dev.amble.core.blocks;

import dev.amble.blacklantern.BlackBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** A withered pumpkin. Shears carve it into a dead carved pumpkin facing the side that was clicked, like a vanilla pumpkin. */
public class DeadPumpkinBlock extends Block {
    public DeadPumpkinBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (!stack.is(Items.SHEARS)) return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        Direction clicked = hitResult.getDirection();
        Direction facing = clicked.getAxis() == Direction.Axis.Y ? player.getDirection().getOpposite() : clicked;
        level.playSound(null, pos, SoundEvents.PUMPKIN_CARVE, SoundSource.BLOCKS, 1.0F, 1.0F);
        level.setBlock(pos, BlackBlocks.DEAD_CARVED_PUMPKIN.defaultBlockState().setValue(DeadCarvedPumpkinBlock.FACING, facing), Block.UPDATE_ALL_IMMEDIATE);
        stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        return InteractionResult.SUCCESS;
    }
}
