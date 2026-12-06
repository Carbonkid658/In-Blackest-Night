package dev.amble.blacklantern.network;

import dev.amble.blacklantern.BlackLantern;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Sent when a Black Lantern middle-clicks with Rise selected: toggles their minions between guarding and hunting everything. */
public record RiseHuntC2SPayload() implements CustomPacketPayload {
    public static final RiseHuntC2SPayload INSTANCE = new RiseHuntC2SPayload();
    public static final Type<RiseHuntC2SPayload> TYPE = new Type<>(BlackLantern.id("rise_hunt"));
    public static final StreamCodec<ByteBuf, RiseHuntC2SPayload> CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
