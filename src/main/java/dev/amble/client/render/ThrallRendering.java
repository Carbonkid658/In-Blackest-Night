package dev.amble.client.render;

import dev.amble.core.black.BlackThralls;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;

public final class ThrallRendering {
    public static final RenderStateDataKey<Boolean> THRALL = RenderStateDataKey.create(() -> "blacklantern:thrall");
    private static final int SHADE = 0xFF3C3C46;

    public static void mark(Entity entity, EntityRenderState state) {
        ((FabricRenderState) state).setData(THRALL, BlackThralls.isThrall(entity) ? Boolean.TRUE : null);
    }

    public static boolean isThrall(Object state) {
        return state instanceof FabricRenderState fabric && Boolean.TRUE.equals(fabric.getData(THRALL));
    }

    public static int tint(int color) {
        return ARGB.multiply(color, SHADE);
    }

    private ThrallRendering() {}
}
