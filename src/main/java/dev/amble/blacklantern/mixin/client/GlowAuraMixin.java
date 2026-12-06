package dev.amble.blacklantern.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.amble.core.black.RisenBearers;
import dev.amble.client.render.GlowAura;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.Mannequin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

/** Flying risen ring bearers get IBD's ring aura glow, in their corps colour. */
@Mixin(GlowAura.class)
public abstract class GlowAuraMixin {
    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Ldev/amble/client/render/Holograms;all(Lnet/minecraft/client/multiplayer/ClientLevel;)Ljava/util/List;"))
    private static List<Mannequin> blacklantern$addFlyingRisen(List<Mannequin> holograms) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return holograms;
        List<Mannequin> all = new ArrayList<>(holograms);
        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof Mannequin mannequin && RisenBearers.flyingColor(mannequin) != null && !all.contains(mannequin)) all.add(mannequin);
        }
        return all;
    }

    @Inject(method = "wanted(Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"), cancellable = true)
    private static void blacklantern$risenWanted(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (RisenBearers.flyingColor(entity) != null) cir.setReturnValue(true);
    }

    @Inject(method = "color", at = @At("HEAD"), cancellable = true)
    private static void blacklantern$risenColor(Entity entity, CallbackInfoReturnable<Integer> cir) {
        Integer color = RisenBearers.flyingColor(entity);
        if (color != null) cir.setReturnValue(color);
    }
}
