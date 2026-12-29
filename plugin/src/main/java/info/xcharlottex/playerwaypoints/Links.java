package info.xcharlottex.playerwaypoints;

import org.bukkit.Location;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.UUID;

/** Asks Player Teams and Player Graves about someone, if they're installed. None of them need each other. */
final class Links {

    private final JavaPlugin plugin;

    Links(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    /** Empty if they're on their own. */
    @SuppressWarnings("unchecked")
    List<UUID> teammates(UUID player) {
        return ask("PlayerTeams", "teammates", player) instanceof List<?> found ? (List<UUID>) found : List.of();
    }

    boolean inTeam(UUID player) {
        return ask("PlayerTeams", "teamOf", player) != null;
    }

    /** Null if Player Graves isn't there, or is from before 0.2.0. */
    @SuppressWarnings("unchecked")
    List<Location> graves(UUID player) {
        return ask("PlayerGraves", "gravesOf", player) instanceof List<?> found ? (List<Location>) found : null;
    }

    private Object ask(String name, String question, UUID player) {
        Plugin other = plugin.getServer().getPluginManager().getPlugin(name);
        if (other == null || !other.isEnabled()) return null;
        try {
            return other.getClass().getMethod(question, UUID.class).invoke(other, player);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }
}
