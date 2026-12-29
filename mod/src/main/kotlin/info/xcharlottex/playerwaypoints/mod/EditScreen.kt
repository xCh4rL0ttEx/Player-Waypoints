package info.xcharlottex.playerwaypoints.mod

import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.EditBox
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component

/** Makes a waypoint where you're standing, or changes one. */
internal class EditScreen(private val mod: WaypointsMod, private val old: Waypoint?, private val parent: Screen?) :
    Screen(Component.literal(if (old == null) "New waypoint" else "Change waypoint")) {

    private companion object {
        const val W = 200
        const val OVERWORLD = "minecraft:overworld"
        const val NETHER = "minecraft:the_nether"
        const val GREY = 0xFFA0A0A0.toInt()
        const val NORMAL = 0xFFE0E0E0.toInt()
        const val WRONG = 0xFFFF5555.toInt()
    }

    // kept as text, so half-typed numbers aren't lost
    private var name = old?.name ?: ""
    private var colour = old?.colour ?: Colours.entries.random().hex
    private var dimension = old?.dimension ?: mod.dimension()
    private val numbers: Array<String>
    private var save: Button? = null

    init {
        val me = Minecraft.getInstance().player
        numbers = arrayOf((old?.x ?: me?.blockX ?: 0).toString(), (old?.y ?: me?.blockY ?: 0).toString(), (old?.z ?: me?.blockZ ?: 0).toString())
    }

    private fun top() = maxOf(30, height / 2 - 75)

    override fun init() {
        val left = width / 2 - W / 2
        var y = top()
        val nameBox = EditBox(font, left, y, W, 20, Component.literal("Name"))
        nameBox.setMaxLength(24)
        nameBox.setValue(name)
        nameBox.setResponder { name = it }
        addRenderableWidget(nameBox)
        y += 36
        for (i in 0..2) {
            val box = EditBox(font, left + i * (W / 3 + 1), y, W / 3 - 2, 20, Component.literal("XYZ"[i].toString()))
            box.setMaxLength(9)
            box.setValue(numbers[i])
            box.setResponder {
                numbers[i] = it
                box.setTextColor(if (Sums.number(it) == null) WRONG else NORMAL)
                save?.active = ready()
            }
            addRenderableWidget(box)
        }
        y += 26
        addRenderableWidget(Button.builder(Component.literal("Colour: ${Colours.name(colour)}")) {
            colour = Colours.after(colour)
            rebuildWidgets()
        }.bounds(left + 24, y, W - 24, 20).build())
        y += 24
        if (dimension == OVERWORLD || dimension == NETHER) {
            val toNether = dimension == OVERWORLD
            addRenderableWidget(Button.builder(Component.literal(if (toNether) "Move to the matching Nether spot" else "Move to the matching Overworld spot")) {
                convert(toNether)
            }.bounds(left, y, W, 20).build())
        }
        y += 28
        val button = Button.builder(Component.literal("Save")) { save() }.bounds(left, y, W / 2 - 2, 20).build()
        button.active = ready()
        save = button
        addRenderableWidget(button)
        addRenderableWidget(Button.builder(Component.literal("Cancel")) { onClose() }.bounds(left + W / 2 + 2, y, W / 2 - 2, 20).build())
        setInitialFocus(nameBox)
    }

    private fun ready() = numbers.all { Sums.number(it) != null }

    private fun convert(toNether: Boolean) {
        val x = Sums.number(numbers[0]) ?: return
        val z = Sums.number(numbers[2]) ?: return
        numbers[0] = Sums.convert(x, toNether).toString()
        numbers[2] = Sums.convert(z, toNether).toString()
        dimension = if (toNether) NETHER else OVERWORLD
        rebuildWidgets()
    }

    private fun save() {
        val x = Sums.number(numbers[0]) ?: return
        val y = Sums.number(numbers[1]) ?: return
        val z = Sums.number(numbers[2]) ?: return
        val mine = mod.store.of(mod.world())
        val title = name.trim().ifEmpty { "Waypoint ${mine.size + 1}" }
        val waypoint = old ?: Waypoint().also { mine += it }
        waypoint.name = title
        waypoint.colour = colour
        waypoint.dimension = dimension
        waypoint.x = x
        waypoint.y = y
        waypoint.z = z
        // changed by hand, so keep it
        waypoint.death = false
        mod.store.save()
        if (old == null) mod.say("Added $title")
        onClose()
    }

    override fun extractRenderState(g: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partial: Float) {
        super.extractRenderState(g, mouseX, mouseY, partial)
        val left = width / 2 - W / 2
        g.centeredText(font, title, width / 2, 8, 0xFFFFFFFF.toInt())
        g.text(font, "Name", left, top() - 10, GREY, false)
        g.text(font, "X, Y and Z in the ${dimensionName(dimension)}", left, top() + 26, GREY, false)
        val y = top() + 62
        g.fill(left, y, left + 20, y + 20, 0xFF000000.toInt())
        g.fill(left + 1, y + 1, left + 19, y + 19, Colours.read(colour))
    }

    override fun onClose() {
        minecraft.gui.setScreen(parent)
    }

    override fun isPauseScreen() = false
}
