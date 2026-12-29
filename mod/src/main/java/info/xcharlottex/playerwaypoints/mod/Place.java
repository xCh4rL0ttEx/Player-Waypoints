package info.xcharlottex.playerwaypoints.mod;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Somewhere to show, whoever it came from. No Minecraft code in here, so it can be tested. */
record Place(int kind, String name, String from, int colour, String dimension, int x, int y, int z) {

    // the plugin sends the first three
    static final int SERVER = 0;
    static final int TEAM = 1;
    static final int GRAVE = 2;
    static final int OWN = 3;
    static final int DEATH = 4;
    static final int HOME = 5;

    /** Everything the plugin says, and what it allows. */
    record Sent(boolean plugin, boolean deaths, boolean inWorld, boolean graves, boolean teams, List<Place> places) {

        static final Sent NOTHING = new Sent(false, true, true, false, false, List.of());

        /** Null if it can't be read. */
        static Sent read(byte[] message) {
            try (DataInputStream in = open(message)) {
                int flags = in.readUnsignedByte();
                int count = in.readUnsignedShort();
                List<Place> places = new ArrayList<>();
                for (int i = 0; i < count; i++) places.add(one(in));
                return new Sent(true, (flags & 1) != 0, (flags & 2) != 0, (flags & 4) != 0, (flags & 8) != 0, places);
            } catch (IOException e) {
                return null;
            }
        }
    }

    /** A single one someone gave you. Null if it can't be read. */
    static Place readOne(byte[] message) {
        try (DataInputStream in = open(message)) {
            return one(in);
        } catch (IOException e) {
            return null;
        }
    }

    private static DataInputStream open(byte[] message) {
        return new DataInputStream(new ByteArrayInputStream(message));
    }

    private static Place one(DataInputStream in) throws IOException {
        return new Place(in.readUnsignedByte(), in.readUTF(), in.readUTF(), in.readInt() | 0xFF000000, in.readUTF(),
                in.readInt(), in.readInt(), in.readInt());
    }

    /** The first letter of the name, for the map and the marker. */
    String letter() {
        return switch (kind) {
            case GRAVE, DEATH -> "X";
            default -> name.isBlank() ? "?" : name.strip().substring(0, 1).toUpperCase();
        };
    }

    boolean sameSpot(Place other) {
        return x == other.x && y == other.y && z == other.z && dimension.equals(other.dimension);
    }

    /** To remember which ones you've hidden. */
    String key() {
        return kind + "/" + from + "/" + name;
    }
}
