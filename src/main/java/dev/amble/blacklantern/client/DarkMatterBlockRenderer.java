package dev.amble.blacklantern.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.amble.blacklantern.block.DarkMatterBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.AbstractEndPortalRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.EndPortalRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;

/** Copy of the vanilla End Gateway cube, without the beam: a full block drawn with the gateway shader. */
public class DarkMatterBlockRenderer extends AbstractEndPortalRenderer<DarkMatterBlockEntity, EndPortalRenderState> {
    public DarkMatterBlockRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public EndPortalRenderState createRenderState() {
        return new EndPortalRenderState();
    }

    @Override
    public void submit(EndPortalRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        submitCube(state.facesToShow, RenderTypes.endGateway(), poseStack, submitNodeCollector);
    }

    @Override
    public int getViewDistance() {
        return 256;
    }
}
