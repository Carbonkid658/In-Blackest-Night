package dev.amble.blacklantern.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.amble.client.render.ConstructMountRendering;
import dev.amble.core.ringpowers.LanternCorps;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * A Black Lantern's construct horse is drawn as a skeleton horse.
 * IBD's renderer asks {@code color(state)} for the mount and then {@code type(HORSE_TEXTURE)} on the same frame,
 * so the colour from the last call tells us whose horse is being drawn.
 */
@Mixin(ConstructMountRendering.class)
public abstract class ConstructMountRenderingMixin {
    @Unique
    private static final Identifier blacklantern$SKELETON = Identifier.withDefaultNamespace("textures/entity/horse/horse_skeleton.png");
    @Unique
    private static boolean blacklantern$black;

    @ModifyReturnValue(method = "color", at = @At("RETURN"))
    private static Integer blacklantern$remember(Integer color) {
        blacklantern$black = color != null && color == LanternCorps.BLACK.color();
        return color;
    }

    @ModifyVariable(method = "type", at = @At("HEAD"), argsOnly = true)
    private static Identifier blacklantern$skeleton(Identifier texture) {
        return blacklantern$black && texture.equals(ConstructMountRendering.HORSE_TEXTURE) ? blacklantern$SKELETON : texture;
    }
}
