package info.xcharlottex.playerwaypoints.mod;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class WaypointTest {

    private static void place(DataOutputStream out) throws IOException {
        out.writeByte(Place.TEAM);
        out.writeUTF("Village");
        out.writeUTF("Alex");
        out.writeInt(0xFF9500);
        out.writeUTF("minecraft:overworld");
        out.writeInt(120);
        out.writeInt(70);
        out.writeInt(-340);
    }

    @Test
    void readsWhatThePluginSends() throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        out.writeByte(1 | 8);
        out.writeShort(1);
        place(out);
        Place.Sent sent = Place.Sent.read(bytes.toByteArray());
        assertTrue(sent.deaths());
        assertFalse(sent.inWorld());
        assertFalse(sent.graves());
        assertTrue(sent.teams());
        assertEquals(new Place(Place.TEAM, "Village", "Alex", 0xFFFF9500, "minecraft:overworld", 120, 70, -340), sent.places().getFirst());
        assertNull(Place.Sent.read(new byte[]{1, 0, 4, 2}));
        assertNull(Place.readOne(new byte[0]));
    }

    @Test
    void letters() {
        assertEquals("V", new Place(Place.OWN, " village", "", 0, "", 0, 0, 0).letter());
        assertEquals("?", new Place(Place.OWN, " ", "", 0, "", 0, 0, 0).letter());
        assertEquals("X", new Place(Place.GRAVE, "Your grave", "", 0, "", 0, 0, 0).letter());
    }

    @Test
    void distances() {
        assertEquals("84 m", Sums.distance(84.2));
        assertEquals("2.3 km", Sums.distance(2345));
        assertEquals(0, Sums.fade(2));
        assertEquals(1, Sums.fade(500));
        assertEquals(1, Sums.closer(50));
        assertEquals(0.1, Sums.closer(1000), 0.0001);
    }

    @Test
    void netherSpots() {
        assertEquals(12, Sums.convert(100, true));
        assertEquals(-13, Sums.convert(-100, true));
        assertEquals(-104, Sums.convert(-13, false));
    }

    @Test
    void behindYouIsHidden() {
        assertNull(Sums.onScreen(1, 1, -5));
        assertArrayEquals(new float[]{0.5f, -0.25f}, Sums.onScreen(2, -1, 4));
    }

    @Test
    void numbers() {
        assertEquals(-20, Sums.number(" -20 "));
        assertNull(Sums.number("12a"));
        assertNull(Sums.number("30000001"));
    }

    @Test
    void colours() {
        assertEquals(0xFFFF9500, Colours.read("#ff9500"));
        assertEquals("#ff9500", Colours.hex(0xFFFF9500));
        assertEquals("Orange", Colours.name("#FF9500"));
        assertEquals(Colours.RED.hex, Colours.after(Colours.WHITE.hex));
        assertEquals(Colours.RED.hex, Colours.after("#123456"));
    }
}
