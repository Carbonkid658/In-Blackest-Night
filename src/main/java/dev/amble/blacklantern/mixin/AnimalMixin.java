package dev.amble.blacklantern.mixin;

import dev.amble.core.black.BlackHunger;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.animal.Animal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Animal.class)
public abstract class AnimalMixin {
    @Inject(method = "finalizeSpawnChildFromBreeding", at = @At("HEAD"))
    private void blacklantern$birth(ServerLevel level, Animal partner, AgeableMob offspring, CallbackInfo ci) {
        BlackHunger.onBirth(level, ((Animal) (Object) this).blockPosition());
    }
}
