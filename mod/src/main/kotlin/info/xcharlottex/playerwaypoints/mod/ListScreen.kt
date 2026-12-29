package info.xcharlottex.playerwaypoints.mod

import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component

/** All your waypoints here, and the ones from the server. */
internal class ListScreen(private val mod: WaypointsMod) : Screen(Component.literal("Waypoints")) {

    private companion object {
        const val W = 310
        const val ROW = 22
        const val TOP = 26
    }

    /** One line in the list. Yours can be changed, the others can only be hidden. */
    private class Row(val place: Place, val mine: Waypoint?)

    private var page = 0
    private var rows = emptyList<Row>()
    private var deleting: Waypoint? = null

    private fun perPage() = maxOf(1, (height - TOP - 80) / ROW)

    private fun find(): List<Row> {
        val here = mod.dimension()
        val mine = mod.store.of(mod.world()).map { Row(it.place(), it) }
        val sent = mod.sent.places().map { Row(it, null) }
        // the dimension you're in goes first
        return (mine + sent).sortedBy { it.place.dimension() != here }
    }

    override fun init() {
        rows = find()
        page = page.coerceIn(0, maxOf(0, (rows.size - 1) / perPage()))
        val left = width / 2 - W / 2
        shown().forEachIndexed { i, row -> row(left, TOP + i * ROW, row) }

        val y = height - 74
        if (rows.size > perPage()) {
            button(left, y, 60, "Back", page > 0) { turn(-1) }
            button(left + W - 60, y, 60, "Next", (page + 1) * perPage() < rows.size) { turn(1) }
        }
        val half = W / 2 - 2
        toggle(left, y + 24, half, "In the world", { mod.store.inWorld }) { mod.store.inWorld = it }
        toggle(left + half + 4, y + 24, half, "Beams", { mod.store.beams }) { mod.store.beams = it }
        val third = W / 3 - 2
        toggle(left, y + 46, third, "Homes", { mod.store.homes }) { mod.store.homes = it }
        button(left + third + 3, y + 46, third, "New") { minecraft.gui.setScreen(EditScreen(mod, null, this)) }
        button(left + (third + 3) * 2, y + 46, third, "Done") { onClose() }
    }

    private fun shown() = rows.drop(page * perPage()).take(perPage())

    private fun row(left: Int, y: Int, row: Row) {
        val mine = row.mine
        val hidden = mod.store.hidden(mod.world())
        button(left + 14, y, W - 14 - (if (mine == null) 40 else 144), title(row.place), mine != null) {
            minecraft.gui.setScreen(EditScreen(mod, mine, this))
        }
        val on = mine?.shown ?: (row.place.key() !in hidden)
        button(left + W - (if (mine == null) 38 else 142), y, 38, if (on) "On" else "Off") {
            if (mine != null) mine.shown = !mine.shown
            else if (!hidden.remove(row.place.key())) hidden.add(row.place.key())
            changed()
        }
        if (mine == null) return
        // sharing goes by where you are, so only from the same dimension
        button(left + W - 102, y, 44, "Share", mod.sent.plugin() && mine.dimension == mod.dimension()) {
            minecraft.gui.setScreen(ShareScreen(mod, mine, this))
        }
        button(left + W - 56, y, 56, if (deleting === mine) "Sure?" else "Delete") {
            if (deleting === mine) {
                mod.store.of(mod.world()).remove(mine)
                deleting = null
                changed()
            } else {
                deleting = mine
                rebuildWidgets()
            }
        }
    }

    private fun title(place: Place): String {
        val from = when (place.kind()) {
            Place.SERVER -> " (server)"
            Place.TEAM -> if (place.from().isEmpty()) " (team)" else " (${place.from()})"
            else -> ""
        }
        val where = if (place.dimension() == mod.dimension()) "" else ", " + dimensionName(place.dimension())
        return font.plainSubstrByWidth(place.name() + from + where, W - 170)
    }

    private fun changed() {
        mod.store.save()
        rebuildWidgets()
    }

    private fun turn(by: Int) {
        page += by
        rebuildWidgets()
    }

    private fun button(x: Int, y: Int, w: Int, text: String, active: Boolean = true, click: () -> Unit) {
        val button = Button.builder(Component.literal(text)) { click() }.bounds(x, y, w, 20).build()
        button.active = active
        addRenderableWidget(button)
    }

    private fun toggle(x: Int, y: Int, w: Int, name: String, get: () -> Boolean, set: (Boolean) -> Unit) =
        button(x, y, w, "$name: ${if (get()) "On" else "Off"}") {
            set(!get())
            changed()
        }

    override fun extractRenderState(g: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partial: Float) {
        super.extractRenderState(g, mouseX, mouseY, partial)
        g.centeredText(font, title, width / 2, 10, 0xFFFFFFFF.toInt())
        if (rows.isEmpty()) g.centeredText(font, "Nothing here yet. Press New to add one where you're standing.", width / 2, TOP + 20, 0xFFA0A0A0.toInt())
        val left = width / 2 - W / 2
        shown().forEachIndexed { i, row ->
            val y = TOP + i * ROW + 5
            g.fill(left, y, left + 10, y + 10, 0xFF000000.toInt())
            g.fill(left + 1, y + 1, left + 9, y + 9, row.place.colour())
        }
    }

    override fun isPauseScreen() = false
}

internal fun dimensionName(dimension: String) = when (dimension) {
    "minecraft:overworld" -> "Overworld"
    "minecraft:the_nether" -> "Nether"
    "minecraft:the_end" -> "End"
    else -> dimension.substringAfter(':')
}
