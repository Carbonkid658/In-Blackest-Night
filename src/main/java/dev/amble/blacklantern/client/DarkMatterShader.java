package dev.amble.blacklantern.client;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import dev.amble.blacklantern.BlackLantern;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.blockentity.AbstractEndPortalRenderer;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;

/**
 * The Block of Dark Matter's own shader: Minecraft's end portal pipeline, pointed at
 * assets/blacklantern/shaders/core/dm_block.vsh and dm_block.fsh.
 */
public final class DarkMatterShader {
    /** Number of star layers handed to the shader as PORTAL_LAYERS (the gateway uses 16, the portal 15). */
    private static final int LAYERS = 16;

    public static final RenderPipeline PIPELINE = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.END_PORTAL_SNIPPET)
            .withLocation(BlackLantern.id("pipeline/dm_block"))
            .withVertexShader(BlackLantern.id("core/dm_block"))
            .withFragmentShader(BlackLantern.id("core/dm_block"))
            .withShaderDefine("PORTAL_LAYERS", LAYERS)
            .build());

    /** Sampler0 is the sky texture and Sampler1 the star texture, same as the End Gateway. Swap these for your own textures if you like. */
    public static final RenderType RENDER_TYPE = RenderType.create("blacklantern_dm_block",
            RenderSetup.builder(PIPELINE)
                    .withTexture("Sampler0", AbstractEndPortalRenderer.END_SKY_LOCATION)
                    .withTexture("Sampler1", AbstractEndPortalRenderer.END_PORTAL_LOCATION)
                    .createRenderSetup());

    private DarkMatterShader() {}
}
