package info.xcharlottex.playerwaypoints;

import org.bukkit.Location;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.List;

/** A waypoint, and how the mod reads it. */
record Point(int kind, String name, String from, int colour, String dimension, int x, int y, int z) {

    // the same numbers as the mod
    static final int SERVER = 0;
    static final int TEAM = 1;
    static final int GRAVE = 2;

    /** What the server allows and has. The mod reads the bits in this order. */
    record Allowed(boolean deaths, boolean inWorld, boolean graves, boolean teams) {

        int bits() {
            return (deaths ? 1 : 0) | (inWorld ? 2 : 0) | (graves ? 4 : 0) | (teams ? 8 : 0);
        }
    }

    static Point at(int kind, String name, int colour, Location at) {
        return new Point(kind, name, "", colour, at.getWorld().getKey().toString(), at.getBlockX(), at.getBlockY(), at.getBlockZ());
    }

    Point from(String who) {
        return new Point(kind, name, who, colour, dimension, x, y, z);
    }

    String where() {
        return x + ", " + y + ", " + z + " in " + dimension.replace("minecraft:", "").replace('_', ' ');
    }

    static byte[] message(Allowed allowed, List<Point> points) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeByte(allowed.bits());
            out.writeShort(points.size());
            for (Point point : points) point.write(out);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return bytes.toByteArray();
    }

    byte[] message() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            write(out);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return bytes.toByteArray();
    }

    private void write(DataOutputStream out) throws IOException {
        out.writeByte(kind);
        out.writeUTF(name);
        out.writeUTF(from);
        out.writeInt(colour);
        out.writeUTF(dimension);
        out.writeInt(x);
        out.writeInt(y);
        out.writeInt(z);
    }
}
