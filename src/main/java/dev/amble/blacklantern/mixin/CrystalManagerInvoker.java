package dev.amble.blacklantern.mixin;

import dev.amble.core.attacks.projectile.CrystalManager;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(CrystalManager.class)
public interface CrystalManagerInvoker {
    @Invoker("encase")
    static void blacklantern$encase(LivingEntity target, int color) {
        throw new AssertionError();
    }
}
