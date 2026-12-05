package dev.amble.blacklantern.mixin.client;

import dev.amble.blacklantern.BlackItems;
import dev.amble.blacklantern.BlackPowers;
import dev.amble.client.wheel.PowerWheel;
import dev.amble.core.ringpowers.RingPower;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Gives the Black constructs their wheel icons and their own wheel group under the death tab. */
@Mixin(PowerWheel.class)
public abstract class PowerWheelMixin {
    @Shadow
    @Final
    @Mutable
    private static List<?> GROUPS;

    @Unique
    private static Map<RingPower<?>, Item> blacklantern$icons;

    @Inject(method = "icon", at = @At("HEAD"), cancellable = true)
    private static void blacklantern$icon(RingPower<?> power, CallbackInfoReturnable<ItemStack> cir) {
        if (blacklantern$icons == null) {
            blacklantern$icons = Map.of(
                    BlackPowers.RISE, Items.SKELETON_SKULL,
                    BlackPowers.HEART_RIP, Items.FERMENTED_SPIDER_EYE,
                    BlackPowers.AREA_SCAN, Items.SPYGLASS,
                    BlackPowers.LIFE_DRAIN, Items.GHAST_TEAR,
                    BlackPowers.DEATH_BOLT, Items.WITHER_SKELETON_SKULL,
                    BlackPowers.SHROUD, Items.INK_SAC,
                    BlackPowers.RING_SWARM, Items.WITHER_ROSE);
        }
        Item icon = blacklantern$icons.get(power);
        if (icon != null) cir.setReturnValue(new ItemStack(icon));
    }

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void blacklantern$blackGroup(CallbackInfo ci) {
        try {
            Class<?> group = Class.forName("dev.amble.client.wheel.PowerWheel$Group");
            Constructor<?> constructor = group.getDeclaredConstructor(String.class, Item.class, List.class);
            constructor.setAccessible(true);
            Object black = constructor.newInstance("construct_group.brightestday.black", BlackItems.DEATH_TAB,
                    List.of("rise", "life_drain", "death_bolt", "heart_rip", "shroud", "area_scan", "ring_swarm"));
            List<Object> groups = new ArrayList<>(GROUPS);
            groups.add(black);
            GROUPS = List.copyOf(groups);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not add the Black Lantern power wheel group", e);
        }
    }
}
