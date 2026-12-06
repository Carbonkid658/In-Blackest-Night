package dev.amble.blacklantern.block;

import dev.amble.blacklantern.BlackBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.TheEndPortalBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Extends the vanilla End Portal block entity so the vanilla end-portal renderer base class can draw it. */
public class DarkMatterBlockEntity extends TheEndPortalBlockEntity {
    public DarkMatterBlockEntity(BlockPos pos, BlockState state) {
        super(BlackBlocks.DARK_MATTER_BLOCK_ENTITY, pos, state);
    }

    /** Same rule as the End Gateway: show every face that isn't covered by a neighbouring block. */
    @Override
    public boolean shouldRenderFace(Direction direction) {
        if (this.level == null) return true;
        return Block.shouldRenderFace(this.getBlockState(), this.level.getBlockState(this.getBlockPos().relative(direction)), direction);
    }
}
