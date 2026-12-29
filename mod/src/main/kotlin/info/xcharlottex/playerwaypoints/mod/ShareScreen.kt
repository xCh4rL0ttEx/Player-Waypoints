package info.xcharlottex.playerwaypoints.mod

import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.EditBox
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component

/** Shares a waypoint with your team or one player. The plugin does the work, through its commands. */
internal class ShareScreen(private val mod: WaypointsMod, private val waypoint: Waypoint, private val parent: Screen) :
    Screen(Component.literal("Share ${waypoint.name}")) {

    private companion object {
        const val W = 200
        val PLAYER = Regex("[.*A-Za-z0-9_]{1,20}")
    }

    private var player = ""

    override fun init() {
        val left = width / 2 - W / 2
        var y = height / 2 - 40
        val team = Button.builder(Component.literal(if (mod.sent.teams()) "With your team" else "With your team (you're not in one)")) { send("team") }
            .bounds(left, y, W, 20).build()
        team.active = mod.sent.teams()
        addRenderableWidget(team)
        y += 40
        val send = Button.builder(Component.literal("Send")) { send("give $player") }.bounds(left + W - 50, y, 50, 20).build()
        send.active = PLAYER.matches(player)
        val box = EditBox(font, left, y, W - 54, 20, Component.literal("Player"))
        box.setMaxLength(20)
        box.setValue(player)
        box.setResponder {
            player = it.trim()
            send.active = PLAYER.matches(player)
        }
        addRenderableWidget(box)
        addRenderableWidget(send)
        addRenderableWidget(Button.builder(Component.literal("Cancel")) { onClose() }.bounds(left, y + 30, W, 20).build())
    }

    private fun send(how: String) {
        val w = waypoint
        minecraft.player?.connection?.sendCommand("waypoint $how ${w.x} ${w.y} ${w.z} ${Colours.hex(Colours.read(w.colour))} ${w.name}")
        minecraft.gui.setScreen(null)
    }

    override fun extractRenderState(g: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partial: Float) {
        super.extractRenderState(g, mouseX, mouseY, partial)
        g.centeredText(font, title, width / 2, height / 2 - 60, 0xFFFFFFFF.toInt())
        g.text(font, "Or a player's name", width / 2 - W / 2, height / 2 - 11, 0xFFA0A0A0.toInt(), false)
    }

    override fun onClose() {
        minecraft.gui.setScreen(parent)
    }

    override fun isPauseScreen() = false
}
