package dev.amble.blacklantern.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.amble.core.black.BlackLanterns;
import dev.amble.core.black.EmotionalSight;
import dev.amble.core.networking.payloads.s2c.ScanS2CPayload;
import dev.amble.core.ringpowers.impl.ScanRingPower;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.List;

/** A Black Lantern's scan also reads the emotion a creature is feeling, and tints the report in its colour. */
@Mixin(ScanRingPower.class)
public abstract class ScanRingPowerMixin {
    @WrapOperation(method = "complete", at = @At(value = "INVOKE",
            target = "Lnet/fabricmc/fabric/api/networking/v1/ServerPlayNetworking;send(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;)V"))
    private static void blacklantern$emotionalSight(ServerPlayer player, CustomPacketPayload payload, Operation<Void> original) {
        if (payload instanceof ScanS2CPayload scan && scan.entityId() != ScanS2CPayload.NO_ENTITY && BlackLanterns.wearsBlack(player)) {
            Entity entity = player.level().getEntity(scan.entityId());
            EmotionalSight.Reading reading = entity == null ? null : EmotionalSight.read(player, entity);
            if (reading != null) {
                List<Component> lines = new ArrayList<>(scan.lines());
                lines.add(reading.line());
                payload = new ScanS2CPayload(scan.entityId(), scan.pos(), scan.title(), List.copyOf(lines), reading.color());
            }
        }
        original.call(player, payload);
    }
}
