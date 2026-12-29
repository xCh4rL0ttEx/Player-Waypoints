package info.xcharlottex.playerwaypoints;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRegisterChannelEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Sends server and team waypoints, and your graves, to the Player Waypoints mod. */
public final class PlayerWaypoints extends JavaPlugin implements Listener {

    static final String PLACES = "playerwaypoints:places";
    static final String GIFT = "playerwaypoints:gift";
    private static final int GRAVE_COLOUR = 0xFF3B3B;

    private final Links links = new Links(this);
    // what each player's mod already has
    private final Map<UUID, byte[]> sent = new HashMap<>();
    private Settings settings;
    private PointStore store;

    @Override
    public void onEnable() {
        load();
        store = new PointStore(getDataFolder(), getLogger());
        if (!store.load()) {
            getLogger().severe("Your waypoints couldn't be read, so the plugin has turned off. The file hasn't been changed.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        getServer().getMessenger().registerOutgoingPluginChannel(this, PLACES);
        getServer().getMessenger().registerOutgoingPluginChannel(this, GIFT);
        getServer().getPluginManager().registerEvents(this, this);
        PluginCommand command = getCommand("waypoint");
        if (command != null) command.setExecutor(new WaypointCommand(this));
        // teams and graves can change at any time, so look every two seconds
        getServer().getScheduler().runTaskTimer(this, this::sendAll, 40, 40);
    }

    void load() {
        saveDefaultConfig();
        reloadConfig();
        settings = Settings.from(getConfig());
    }

    Settings settings() {
        return settings;
    }

    PointStore store() {
        return store;
    }

    Links links() {
        return links;
    }

    boolean hasMod(Player player) {
        return player.getListeningPluginChannels().contains(PLACES);
    }

    /** Everything a player can see: the server's, their team's and their own graves. */
    List<Point> pointsFor(Player player) {
        List<Point> all = new ArrayList<>(store.server());
        UUID id = player.getUniqueId();
        // still theirs without a team, but nobody else sees them
        all.addAll(store.sharedBy(id).values());
        for (UUID mate : links.teammates(id)) {
            String name = getServer().getOfflinePlayer(mate).getName();
            for (Point point : store.sharedBy(mate).values()) all.add(point.from(name == null ? "" : name));
        }
        List<Location> graves = settings.graves() ? links.graves(id) : null;
        if (graves != null) for (Location grave : graves) all.add(Point.at(Point.GRAVE, "Your grave", GRAVE_COLOUR, grave));
        return all;
    }

    void sendAll() {
        for (Player player : getServer().getOnlinePlayers()) send(player);
    }

    /** Sends them if anything changed. */
    private void send(Player player) {
        if (!hasMod(player)) return;
        UUID id = player.getUniqueId();
        String world = player.getWorld().getName();
        Point.Allowed allowed = new Point.Allowed(settings.allows("death-points", world), settings.allows("in-world", world),
                settings.graves() && links.graves(id) != null, links.inTeam(id));
        byte[] message = Point.message(allowed, pointsFor(player));
        if (Arrays.equals(message, sent.put(id, message))) return;
        player.sendPluginMessage(this, PLACES, message);
    }

    void tell(CommandSender to, Component message) {
        to.sendMessage(Component.textOfChildren(settings.prefix(), Component.space(), message).colorIfAbsent(NamedTextColor.GRAY));
    }

    @EventHandler
    public void onRegister(PlayerRegisterChannelEvent event) {
        if (event.getChannel().equals(PLACES)) sent.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        sent.remove(event.getPlayer().getUniqueId());
    }
}
