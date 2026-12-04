package dev.amble.blacklantern.mixin;

import dev.amble.core.forge.BatteryFrameBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Arrays;
import java.util.function.Supplier;

/** Lets a battery's hidden frame stand in for Deepslate Tiles, the Black battery's shell. */
@Mixin(BatteryFrameBlock.Material.class)
public abstract class BatteryFrameMaterialMixin {
    @Shadow
    @Final
    @Mutable
    private static BatteryFrameBlock.Material[] $VALUES;

    @Invoker("<init>")
    private static BatteryFrameBlock.Material blacklantern$create(String internalName, int ordinal, String name, Supplier<Block> block) {
        throw new AssertionError();
    }

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void blacklantern$extend(CallbackInfo ci) {
        BatteryFrameBlock.Material tiles = blacklantern$create("DEEPSLATE_TILES", $VALUES.length, "deepslate_tiles", () -> Blocks.DEEPSLATE_TILES);
        $VALUES = Arrays.copyOf($VALUES, $VALUES.length + 1);
        $VALUES[$VALUES.length - 1] = tiles;
    }
}
