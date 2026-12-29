package info.xcharlottex.playerwaypoints;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.configuration.file.FileConfiguration;

/** Everything read from config.yml. */
record Settings(int maxShared, int giveSeconds, boolean graves, Component prefix, FileConfiguration config) {

    private static final MiniMessage MINI = MiniMessage.miniMessage();

    static Settings from(FileConfiguration config) {
        return new Settings(
                Math.max(0, config.getInt("max-shared", 10)),
                Math.max(0, config.getInt("give-seconds", 5)),
                config.getBoolean("graves", true),
                MINI.deserialize(config.getString("prefix", "[Waypoints]")),
                config);
    }

    /** A world's own rule if it has one. */
    boolean allows(String rule, String world) {
        return config.getBoolean("worlds." + world + "." + rule, config.getBoolean(rule, true));
    }

    Component message(String key, TagResolver... tags) {
        // no default here, so messages missing from an older config.yml come from the one in the jar
        String text = config.getString("messages." + key);
        return MINI.deserialize(text == null ? key : text, tags);
    }
}
