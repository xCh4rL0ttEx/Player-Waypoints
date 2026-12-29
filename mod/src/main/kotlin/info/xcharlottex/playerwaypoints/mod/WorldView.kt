package info.xcharlottex.playerwaypoints.mod

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.renderer.rendertype.RenderTypes
import net.minecraft.world.phys.Vec3
import org.joml.Matrix4f
import org.joml.Vector4f
import kotlin.math.abs
import kotlin.math.roundToInt

/** The beams and labels in the world. */
internal class WorldView(private val mod: WaypointsMod) {

    private companion object {
        const val WHITE = 0xFFFFFFFF.toInt()
        const val BLACK = 0xFF000000.toInt()
        const val BEHIND_TEXT = 0x80000000.toInt()
        const val WIDTH = 0.2f
        const val TALL = 256f
        const val SEE_THROUGH = 90
        // names only show near the middle of the screen, so they don't cover everything
        const val NEAR_MIDDLE = 70
    }

    // the camera this frame, so labels line up with the world
    private val camera = Matrix4f()
    private var eye = Vec3.ZERO

    fun beams(context: LevelRenderContext) {
        val state = context.levelState().cameraRenderState
        eye = state.pos
        camera.set(state.projectionMatrix).mul(state.viewRotationMatrix)
        if (!mod.store.beams) return
        val poses = context.poseStack()
        for (place in mod.inWorld()) {
            val there = middle(place).subtract(eye)
            val away = there.length()
            val alpha = (SEE_THROUGH * Sums.fade(away)).roundToInt()
            if (alpha <= 0) continue
            val closer = Sums.closer(away)
            val colour = (place.colour() and 0xFFFFFF) or (alpha shl 24)
            poses.pushPose()
            poses.translate(there.x * closer, there.y * closer, there.z * closer)
            context.submitNodeCollector().submitCustomGeometry(poses, RenderTypes.debugFilledBox()) { pose, buffer -> beam(pose, buffer, colour) }
            poses.popPose()
        }
    }

    private fun beam(pose: PoseStack.Pose, buffer: VertexConsumer, colour: Int) {
        fun side(x1: Float, z1: Float, x2: Float, z2: Float) {
            buffer.addVertex(pose, x1, 0f, z1).setColor(colour)
            buffer.addVertex(pose, x2, 0f, z2).setColor(colour)
            buffer.addVertex(pose, x2, TALL, z2).setColor(colour)
            buffer.addVertex(pose, x1, TALL, z1).setColor(colour)
        }
        val w = WIDTH
        side(-w, -w, w, -w)
        side(w, w, -w, w)
        side(-w, w, -w, -w)
        side(w, -w, w, w)
    }

    private fun middle(place: Place) = Vec3(place.x() + 0.5, place.y() + 0.5, place.z() + 0.5)

    fun labels(g: GuiGraphicsExtractor) {
        val font = Minecraft.getInstance().font
        // furthest first, so close ones go on top
        val places = mod.inWorld().map { it to middle(it).add(0.0, 1.0, 0.0).subtract(eye) }.sortedByDescending { it.second.length() }
        for ((place, there) in places) {
            val away = there.length()
            val p = camera.transform(Vector4f(there.x.toFloat(), there.y.toFloat(), there.z.toFloat(), 1f))
            val at = Sums.onScreen(p.x, p.y, p.w) ?: continue
            if (abs(at[0]) > 1.05f || abs(at[1]) > 1.05f) continue
            val x = ((at[0] + 1) / 2 * g.guiWidth()).roundToInt()
            val y = ((1 - at[1]) / 2 * g.guiHeight()).roundToInt()
            val looking = abs(x - g.guiWidth() / 2) < NEAR_MIDDLE && abs(y - g.guiHeight() / 2) < NEAR_MIDDLE
            label(g, font, place, x, y, away, looking)
        }
    }

    private fun label(g: GuiGraphicsExtractor, font: Font, place: Place, x: Int, y: Int, away: Double, looking: Boolean) {
        val letter = place.letter()
        g.fill(x - 6, y - 6, x + 6, y + 6, BLACK)
        g.fill(x - 5, y - 5, x + 5, y + 5, place.colour())
        g.text(font, letter, x - font.width(letter) / 2, y - 4, Colours.textOn(place.colour()), false)
        line(g, font, Sums.distance(away), x, y + 9)
        if (looking) line(g, font, place.name(), x, y - 17)
    }

    private fun line(g: GuiGraphicsExtractor, font: Font, text: String, x: Int, y: Int) {
        val w = font.width(text)
        g.fill(x - w / 2 - 2, y - 1, x - w / 2 + w + 1, y + 9, BEHIND_TEXT)
        g.text(font, text, x - w / 2, y, WHITE, false)
    }
}
