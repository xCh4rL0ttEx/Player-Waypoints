package info.xcharlottex.playerwaypoints

import net.kyori.adventure.text.event.ClickEvent
import net.kyori.adventure.text.format.TextColor
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.styling
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.unparsed
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver
import org.bukkit.Bukkit
import org.bukkit.command.Command
import org.bukkit.command.CommandSender
import org.bukkit.command.TabExecutor
import org.bukkit.entity.Player
import java.util.UUID

/** /waypoint. The mod's Share buttons use it too. */
internal class WaypointCommand(private val plugin: PlayerWaypoints) : TabExecutor {

    private companion object {
        val SHARE = listOf("team", "unteam", "give")
        val ADMIN = listOf("set", "delete", "reload")
        const val OFFER_MS = 120_000L
    }

    /** One waiting for someone to say yes. */
    private class Offer(val to: UUID, val point: Point, val until: Long)

    private val offers = HashMap<Int, Offer>()
    private val lastGave = HashMap<UUID, Long>()
    private var nextOffer = 1

    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        val part = args.firstOrNull()?.lowercase() ?: "list"
        val rest = args.drop(1)
        if (part in ADMIN && !sender.hasPermission("waypoints.admin")) return say(sender, "no-permission")
        if (part in SHARE && !sender.hasPermission("waypoints.share")) return say(sender, "no-permission")
        if (part == "reload") {
            plugin.load()
            plugin.sendAll()
            return say(sender, "reloaded")
        }
        if (part == "delete") {
            val name = rest.joinToString(" ")
            val gone = plugin.store().removeServer(name)
            plugin.sendAll()
            return say(sender, if (gone) "deleted" else "no-such", unparsed("name", name))
        }
        if (sender !is Player) return say(sender, "players-only")
        return when (part) {
            "list" -> list(sender)
            "set" -> set(sender, rest)
            "team" -> team(sender, rest)
            "unteam" -> {
                val name = rest.joinToString(" ")
                val gone = plugin.store().unshare(sender.uniqueId, name)
                plugin.sendAll()
                say(sender, if (gone) "unshared" else "no-such", unparsed("name", name))
            }
            "give" -> give(sender, rest)
            "accept" -> accept(sender, rest.firstOrNull())
            else -> say(sender, "help")
        }
    }

    private fun say(to: CommandSender, key: String, vararg tags: TagResolver): Boolean {
        plugin.tell(to, plugin.settings().message(key, *tags))
        return true
    }

    private fun tags(point: Point) = TagResolver.resolver(unparsed("name", point.name()), unparsed("where", point.where()),
        styling("point-colour", TextColor.color(point.colour())))

    private fun list(player: Player): Boolean {
        val points = plugin.pointsFor(player)
        if (points.isEmpty()) return say(player, "none")
        say(player, "list")
        for (point in points) {
            player.sendMessage(plugin.settings().message(if (point.from().isEmpty()) "line" else "line-from", tags(point), unparsed("player", point.from())))
        }
        return true
    }

    // where they typed, or where they're standing
    private fun read(player: Player, kind: Int, words: List<String>): Point? {
        val typed = Words.read(words)
        if (typed == null) {
            say(player, "bad-name")
            return null
        }
        val at = typed.at() ?: player.location.let { intArrayOf(it.blockX, it.blockY, it.blockZ) }
        return Point(kind, typed.name(), "", typed.colour(), player.world.key.toString(), at[0], at[1], at[2])
    }

    private fun set(player: Player, words: List<String>): Boolean {
        val point = read(player, Point.SERVER, words) ?: return true
        plugin.store().setServer(point)
        plugin.sendAll()
        return say(player, "set", tags(point))
    }

    private fun team(player: Player, words: List<String>): Boolean {
        val id = player.uniqueId
        if (!plugin.links().inTeam(id)) return say(player, "no-team")
        val point = read(player, Point.TEAM, words) ?: return true
        val theirs = plugin.store().sharedBy(id)
        val most = plugin.settings().maxShared()
        if (PointStore.key(point.name()) !in theirs && theirs.size >= most) return say(player, "too-many", unparsed("max", most.toString()))
        plugin.store().share(id, point)
        plugin.sendAll()
        say(player, "shared", tags(point))
        for (mate in plugin.links().teammates(id)) Bukkit.getPlayer(mate)?.let { say(it, "team-shared", tags(point), unparsed("player", player.name)) }
        return true
    }

    private fun give(player: Player, words: List<String>): Boolean {
        val name = words.firstOrNull() ?: return say(player, "help")
        val other = Bukkit.getPlayerExact(name)?.takeIf { player.canSee(it) && it != player } ?: return say(player, "no-player", unparsed("player", name))
        val point = read(player, Point.TEAM, words.drop(1)) ?: return true
        val now = System.currentTimeMillis()
        // so nobody can flood someone's chat
        val wait = plugin.settings().giveSeconds() * 1000L - (now - (lastGave[player.uniqueId] ?: 0L))
        if (wait > 0 && !player.hasPermission("waypoints.admin")) return say(player, "slow-down")
        lastGave[player.uniqueId] = now
        offers.values.removeIf { it.until < now }
        val offer = nextOffer++
        offers[offer] = Offer(other.uniqueId, point, now + OFFER_MS)
        say(player, "gave", tags(point), unparsed("player", other.name))
        return say(other, if (plugin.hasMod(other)) "offer" else "offer-no-mod", tags(point), unparsed("player", player.name),
            styling("add", ClickEvent.runCommand("/waypoint accept $offer")))
    }

    private fun accept(player: Player, number: String?): Boolean {
        val key = number?.toIntOrNull()
        val offer = offers[key]
        if (key == null || offer == null || offer.to != player.uniqueId || offer.until < System.currentTimeMillis()) return say(player, "offer-gone")
        if (!plugin.hasMod(player)) return say(player, "needs-mod")
        offers.remove(key)
        player.sendPluginMessage(plugin, PlayerWaypoints.GIFT, offer.point.message())
        return true
    }

    override fun onTabComplete(sender: CommandSender, command: Command, label: String, args: Array<out String>): List<String> {
        val admin = sender.hasPermission("waypoints.admin")
        val options: List<String> = when (args.size) {
            1 -> listOf("list") + (if (sender.hasPermission("waypoints.share")) SHARE else emptyList()) + (if (admin) ADMIN else emptyList())
            2 -> when (args[0].lowercase()) {
                "give" -> Bukkit.getOnlinePlayers().filter { it != sender && (sender as? Player)?.canSee(it) != false }.map { it.name }
                "unteam" -> (sender as? Player)?.let { plugin.store().sharedBy(it.uniqueId).values.map { point -> point.name() } } ?: emptyList()
                "delete" -> if (admin) plugin.store().server().map { it.name() } else emptyList()
                else -> emptyList()
            }
            else -> if (args[0].lowercase() in listOf("set", "team", "give")) Words.COLOURS.keys.sorted() else emptyList()
        }
        return options.filter { it.startsWith(args.last(), ignoreCase = true) }
    }
}
