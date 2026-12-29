package info.xcharlottex.playerwaypoints;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/** The server's waypoints and the ones shared with teams, saved in waypoints.yml. */
final class PointStore {

    private final Path file;
    private final Logger log;
    private final Map<String, Point> server = new LinkedHashMap<>();
    // by who shared it, so it stops when they leave the team
    private final Map<UUID, Map<String, Point>> shared = new HashMap<>();

    PointStore(File folder, Logger log) {
        this.file = folder.toPath().resolve("waypoints.yml");
        this.log = log;
    }

    static String key(String name) {
        return name.toLowerCase(Locale.ROOT);
    }

    Collection<Point> server() {
        return server.values();
    }

    void setServer(Point point) {
        server.put(key(point.name()), point);
        save();
    }

    boolean removeServer(String name) {
        boolean gone = server.remove(key(name)) != null;
        if (gone) save();
        return gone;
    }

    Map<String, Point> sharedBy(UUID player) {
        return shared.getOrDefault(player, Map.of());
    }

    void share(UUID player, Point point) {
        shared.computeIfAbsent(player, id -> new LinkedHashMap<>()).put(key(point.name()), point);
        save();
    }

    boolean unshare(UUID player, String name) {
        Map<String, Point> theirs = shared.get(player);
        if (theirs == null || theirs.remove(key(name)) == null) return false;
        if (theirs.isEmpty()) shared.remove(player);
        save();
        return true;
    }

    /** False if it's there but can't be read, so nothing should be saved over it. */
    boolean load() {
        if (!Files.exists(file)) return true;
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.load(file.toFile());
        } catch (IOException | InvalidConfigurationException e) {
            log.log(Level.SEVERE, "Couldn't read waypoints.yml", e);
            return false;
        }
        read(yaml.getConfigurationSection("server"), Point.SERVER, server);
        ConfigurationSection all = yaml.getConfigurationSection("shared");
        if (all == null) return true;
        for (String id : all.getKeys(false)) {
            Map<String, Point> theirs = new LinkedHashMap<>();
            read(all.getConfigurationSection(id), Point.TEAM, theirs);
            try {
                if (!theirs.isEmpty()) shared.put(UUID.fromString(id), theirs);
            } catch (IllegalArgumentException e) {
                log.warning("Skipped waypoints for " + id + ", it isn't a player.");
            }
        }
        return true;
    }

    private static void read(ConfigurationSection from, int kind, Map<String, Point> into) {
        if (from == null) return;
        for (String key : from.getKeys(false)) {
            ConfigurationSection s = from.getConfigurationSection(key);
            if (s == null) continue;
            String name = s.getString("name", "Waypoint");
            Integer colour = Words.colour(s.getString("colour", "white"));
            into.put(key(name), new Point(kind, name, "", colour == null ? Words.PLAIN : colour,
                    s.getString("dimension", "minecraft:overworld"), s.getInt("x"), s.getInt("y"), s.getInt("z")));
        }
    }

    private void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        write(yaml, "server", server.values());
        shared.forEach((id, points) -> write(yaml, "shared." + id, points.values()));
        // written next to the old one first, so a crash can't lose them
        Path fresh = file.resolveSibling("waypoints-new.yml");
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(fresh, yaml.saveToString());
            Files.move(fresh, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            log.log(Level.SEVERE, "Couldn't save waypoints.yml", e);
        }
    }

    // numbered, as names can have dots in them
    private static void write(YamlConfiguration yaml, String path, Collection<Point> points) {
        int i = 1;
        for (Point point : points) {
            ConfigurationSection s = yaml.createSection(path + "." + i++);
            s.set("name", point.name());
            s.set("colour", String.format("#%06x", point.colour() & 0xFFFFFF));
            s.set("dimension", point.dimension());
            s.set("x", point.x());
            s.set("y", point.y());
            s.set("z", point.z());
        }
    }
}
