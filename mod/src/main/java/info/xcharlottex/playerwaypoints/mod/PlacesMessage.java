package info.xcharlottex.playerwaypoints.mod;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Everything the server wants you to see. */
public record PlacesMessage(byte[] data) implements CustomPacketPayload {

    static final Type<PlacesMessage> TYPE = new Type<>(WaypointsMod.id("places"));

    static final StreamCodec<FriendlyByteBuf, PlacesMessage> CODEC =
            CustomPacketPayload.codec(PlacesMessage::write, PlacesMessage::read);

    private static PlacesMessage read(FriendlyByteBuf in) {
        byte[] data = new byte[in.readableBytes()];
        in.readBytes(data);
        return new PlacesMessage(data);
    }

    private void write(FriendlyByteBuf out) {
        out.writeBytes(data);
    }

    @Override
    public Type<PlacesMessage> type() {
        return TYPE;
    }
}
