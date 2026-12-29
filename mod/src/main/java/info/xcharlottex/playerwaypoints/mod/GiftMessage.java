package info.xcharlottex.playerwaypoints.mod;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** A waypoint someone gave you, once you've said yes. */
public record GiftMessage(byte[] data) implements CustomPacketPayload {

    static final Type<GiftMessage> TYPE = new Type<>(WaypointsMod.id("gift"));

    static final StreamCodec<FriendlyByteBuf, GiftMessage> CODEC =
            CustomPacketPayload.codec(GiftMessage::write, GiftMessage::read);

    private static GiftMessage read(FriendlyByteBuf in) {
        byte[] data = new byte[in.readableBytes()];
        in.readBytes(data);
        return new GiftMessage(data);
    }

    private void write(FriendlyByteBuf out) {
        out.writeBytes(data);
    }

    @Override
    public Type<GiftMessage> type() {
        return TYPE;
    }
}
