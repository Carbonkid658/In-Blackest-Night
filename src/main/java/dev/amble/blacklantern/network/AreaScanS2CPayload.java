package dev.amble.blacklantern.network;

import dev.amble.blacklantern.BlackLantern;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

/** Tells one Black Lantern which entities to outline, and in which colour, for how many ticks. */
public record AreaScanS2CPayload(List<Integer> entityIds, List<Integer> colors, int ticks) implements CustomPacketPayload {
    public static final Type<AreaScanS2CPayload> TYPE = new Type<>(BlackLantern.id("area_scan"));

    public static final StreamCodec<ByteBuf, AreaScanS2CPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(512)), AreaScanS2CPayload::entityIds,
            ByteBufCodecs.INT.apply(ByteBufCodecs.list(512)), AreaScanS2CPayload::colors,
            ByteBufCodecs.VAR_INT, AreaScanS2CPayload::ticks,
            AreaScanS2CPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
