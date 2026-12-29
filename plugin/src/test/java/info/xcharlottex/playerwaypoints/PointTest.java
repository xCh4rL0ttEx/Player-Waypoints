package info.xcharlottex.playerwaypoints;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class PointTest {

    private static final Point SHOP = new Point(Point.SERVER, "St. Shop", "", 0xFF9500, "minecraft:overworld", 10, 64, -20);

    // the mod reads it in this order
    @Test
    void messageMatchesTheMod() throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(
                Point.message(new Point.Allowed(true, false, true, false), List.of(SHOP))));
        assertEquals(5, in.readUnsignedByte());
        assertEquals(1, in.readUnsignedShort());
        assertEquals(Point.SERVER, in.readUnsignedByte());
        assertEquals("St. Shop", in.readUTF());
        assertEquals("", in.readUTF());
        assertEquals(0xFF9500, in.readInt());
        assertEquals("minecraft:overworld", in.readUTF());
        assertEquals(10, in.readInt());
        assertEquals(64, in.readInt());
        assertEquals(-20, in.readInt());
        assertEquals(-1, in.read());
    }

    @Test
    void whatPeopleType() {
        Words.Typed here = Words.read(List.of("Iron", "farm"));
        assertEquals("Iron farm", here.name());
        assertEquals(Words.PLAIN, here.colour());
        assertNull(here.at());
        assertEquals(0xFF9500, Words.read(List.of("Shop", "orange")).colour());
        // just a colour is a name
        assertEquals("Orange", Words.read(List.of("Orange")).name());
        Words.Typed there = Words.read(List.of("10", "64", "-20", "#ff9500", "My", "shop"));
        assertEquals("My shop", there.name());
        assertArrayEquals(new int[]{10, 64, -20}, there.at());
        assertNull(Words.read(List.of("<red>hi")));
        assertNull(Words.read(List.of()));
        assertNull(Words.read(List.of("a".repeat(25))));
    }

    @Test
    void savesAndLoads(@TempDir File folder) {
        UUID sam = new UUID(0, 1);
        PointStore store = new PointStore(folder, Logger.getAnonymousLogger());
        store.setServer(SHOP);
        Point farm = new Point(Point.TEAM, "Farm", "", 0x3DFF6E, "minecraft:the_nether", 1, 2, 3);
        store.share(sam, farm);
        PointStore again = new PointStore(folder, Logger.getAnonymousLogger());
        assertTrue(again.load());
        assertEquals(List.of(SHOP), List.copyOf(again.server()));
        assertEquals(List.of(farm), List.copyOf(again.sharedBy(sam).values()));
        assertTrue(again.unshare(sam, "FARM"));
        assertTrue(again.removeServer("st. shop"));
        assertFalse(again.removeServer("st. shop"));
    }

    @Test
    void worldsCanHaveTheirOwnRules() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString("in-world: true\nworlds:\n  pvp:\n    in-world: false\n");
        Settings settings = Settings.from(config);
        assertFalse(settings.allows("in-world", "pvp"));
        assertTrue(settings.allows("in-world", "world"));
        assertTrue(settings.allows("death-points", "pvp"));
    }
}
