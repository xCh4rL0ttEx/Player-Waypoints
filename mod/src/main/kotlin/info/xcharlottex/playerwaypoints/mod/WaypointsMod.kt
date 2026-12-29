package info.xcharlottex.playerwaypoints.mod

import com.mojang.blaze3d.platform.InputConstants
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.KeyMapping
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.world.level.storage.LevelResource
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.util.function.Supplier

class WaypointsMod : ClientModInitializer {

    private val view = WorldView(this)
    private var wasDead = false

    internal val store = WaypointStore.load()
    internal var sent = Place.Sent.NOTHING
        private set

    override fun onInitializeClient() {
        val category = KeyMapping.Category.register(id("main"))
        fun key(name: String, key: Int) =
            KeyMappingHelper.registerKeyMapping(KeyMapping("key.playerwaypoints.$name", InputConstants.Type.KEYBOARD, key, category))
        val add = key("add", InputConstants.KEY_Y)
        val list = key("list", InputConstants.KEY_Z)

        PayloadTypeRegistry.clientboundPlay().register(PlacesMessage.TYPE, PlacesMessage.CODEC)
        ClientPlayNetworking.registerGlobalReceiver(PlacesMessage.TYPE) { message, _ -> Place.Sent.read(message.data())?.let { sent = it } }
        PayloadTypeRegistry.clientboundPlay().register(GiftMessage.TYPE, GiftMessage.CODEC)
        ClientPlayNetworking.registerGlobalReceiver(GiftMessage.TYPE) { message, _ -> Place.readOne(message.data())?.let { gift(it) } }
        ClientPlayConnectionEvents.DISCONNECT.register { _, client ->
            client.execute {
                sent = Place.Sent.NOTHING
                wasDead = false
            }
        }

        ClientTickEvents.END_CLIENT_TICK.register { mc ->
            while (add.consumeClick()) if (mc.player != null) mc.gui.setScreen(EditScreen(this, null, null))
            while (list.consumeClick()) if (mc.player != null) mc.gui.setScreen(ListScreen(this))
            deaths(mc)
        }
        LevelRenderEvents.COLLECT_SUBMITS.register { view.beams(it) }
        HudElementRegistry.addFirst(id("labels")) { graphics, _ -> view.labels(graphics) }

        // Player Map asks for these. Neither mod needs the other
        FabricLoader.getInstance().objectShare.put("playerwaypoints:marks", Supplier<List<Map<String, Any>>> {
            (own() + fromServer()).map {
                mapOf("name" to it.name(), "letter" to it.letter(), "colour" to it.colour(), "dimension" to it.dimension(),
                    "x" to it.x(), "y" to it.y(), "z" to it.z())
            }
        })
    }

    /** A name for the server or world you're in, so each has its own waypoints. */
    internal fun world(): String {
        val mc = Minecraft.getInstance()
        val single = mc.singleplayerServer
        if (single != null) return "world " + single.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().fileName
        return "server " + (mc.currentServer?.ip?.lowercase() ?: "other")
    }

    internal fun dimension(): String = Minecraft.getInstance().level?.dimension()?.identifier()?.toString() ?: ""

    /** Your own that are turned on. */
    private fun own(): List<Place> = store.of(world()).filter { it.shown && (!it.death || deathsShown()) }.map { it.place() }

    // the server's grave marker does the same job
    private fun deathsShown() = store.deaths && sent.deaths() && !sent.graves()

    private fun fromServer(): List<Place> {
        val hidden = store.hidden(world())
        val mine = store.of(world())
        // one you've shared comes back from the server, so don't show it twice
        return sent.places().filter { place ->
            place.key() !in hidden && !(place.kind() == Place.TEAM && place.from().isEmpty() && mine.any { it.place().sameSpot(place) })
        }
    }

    private fun homes(): List<Place> {
        val found = (FabricLoader.getInstance().objectShare.get("playermap:homes") as? Supplier<*>)?.get() as? List<*> ?: return emptyList()
        return found.mapNotNull {
            val home = it as? Map<*, *> ?: return@mapNotNull null
            Place(Place.HOME, home["name"] as? String ?: return@mapNotNull null, "", 0xFFFFA63D.toInt(),
                home["dimension"] as? String ?: return@mapNotNull null, (home["x"] as? Number ?: return@mapNotNull null).toInt(),
                (home["y"] as? Number ?: return@mapNotNull null).toInt(), (home["z"] as? Number ?: return@mapNotNull null).toInt())
        }
    }

    /** Everything to show in the world where you are now. */
    internal fun inWorld(): List<Place> {
        if (!store.inWorld || !sent.inWorld()) return emptyList()
        val here = dimension()
        return (own() + fromServer() + if (store.homes) homes() else emptyList()).filter { it.dimension() == here }
    }

    private fun gift(place: Place) {
        store.of(world()) += Waypoint(place.name(), Colours.hex(place.colour()), place.dimension(), place.x(), place.y(), place.z())
        store.save()
        say("Added ${place.name()}")
    }

    internal fun say(text: String) {
        Minecraft.getInstance().player?.sendOverlayMessage(Component.literal(text))
    }

    private fun deaths(mc: Minecraft) {
        val player = mc.player ?: return
        val dead = player.isDeadOrDying
        val mine = store.of(world())
        if (dead && !wasDead && store.deaths && sent.deaths()) {
            mine.removeIf { it.death }
            val place = Waypoint("Last death", Colours.RED.hex, dimension(), player.blockX, player.blockY, player.blockZ)
            place.death = true
            mine += place
            store.save()
        }
        wasDead = dead
        // you've made it back, so it isn't needed any more
        if (!dead && mine.removeIf { it.death && it.dimension == dimension() && player.distanceToSqr(it.x + 0.5, it.y + 0.5, it.z + 0.5) < 16 }) {
            store.save()
        }
    }

    companion object {
        internal val LOG: Logger = LoggerFactory.getLogger("Player Waypoints")

        @JvmStatic
        fun id(path: String): Identifier = Identifier.fromNamespaceAndPath("playerwaypoints", path)
    }
}
