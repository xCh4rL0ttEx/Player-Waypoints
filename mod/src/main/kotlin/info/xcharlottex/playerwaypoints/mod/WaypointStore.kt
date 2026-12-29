package info.xcharlottex.playerwaypoints.mod

import com.google.gson.GsonBuilder
import net.fabricmc.loader.api.FabricLoader
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

/** Your settings and waypoints, saved in config/player-waypoints.json */
internal class WaypointStore {

    /** Whether to show markers in the world at all. */
    var inWorld = true
    var beams = true
    /** Your homes from Player Map, in the world too. */
    var homes = false
    /** Marks where you died. */
    var deaths = true
    /** Your waypoints on each server or world. */
    private var worlds = mutableMapOf<String, MutableList<Waypoint>>()
    /** Ones from the server or your team that you've turned off. */
    private var hidden = mutableMapOf<String, MutableSet<String>>()

    fun of(world: String): MutableList<Waypoint> = worlds.getOrPut(world) { mutableListOf() }

    fun hidden(world: String): MutableSet<String> = hidden.getOrPut(world) { mutableSetOf() }

    fun save() {
        val file = file()
        val fresh = file.resolveSibling("player-waypoints-new.json")
        try {
            // written next to the old one first, so a crash can't lose them
            Files.writeString(fresh, GSON.toJson(this))
            Files.move(fresh, file, StandardCopyOption.REPLACE_EXISTING)
        } catch (e: IOException) {
            WaypointsMod.LOG.warn("Couldn't save your waypoints", e)
        }
    }

    companion object {
        private val GSON = GsonBuilder().setPrettyPrinting().create()

        private fun file(): Path = FabricLoader.getInstance().configDir.resolve("player-waypoints.json")

        fun load(): WaypointStore {
            val file = file()
            if (!Files.exists(file)) return WaypointStore()
            try {
                val store: WaypointStore? = GSON.fromJson(Files.readString(file), WaypointStore::class.java)
                if (store != null) return store
            } catch (e: Exception) {
                WaypointsMod.LOG.warn("Couldn't read your waypoints, so they've been moved to player-waypoints-broken.json", e)
                // kept, so they can be fixed by hand
                runCatching { Files.move(file, file.resolveSibling("player-waypoints-broken.json"), StandardCopyOption.REPLACE_EXISTING) }
            }
            return WaypointStore()
        }
    }
}
