package io.github.dovahkiinyuzuko.wbms.client.hud

import io.github.dovahkiinyuzuko.wbms.client.WbmsClientState
import io.github.dovahkiinyuzuko.wbms.core.math.SegmentKind
import io.github.dovahkiinyuzuko.wbms.core.math.WindmillGeometry
import io.github.dovahkiinyuzuko.wbms.core.model.HudPosition
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.network.chat.Component

object DistanceHudRenderer {

    fun register() {
        HudRenderCallback.EVENT.register { graphics, _ ->
            render(graphics)
        }
    }

    private fun render(graphics: GuiGraphics) {
        val hudPosition = WbmsClientState.settings.hudPosition
        if (hudPosition == HudPosition.OFF) return

        val client = Minecraft.getInstance()
        val player = client.player ?: return
        if (client.options.hideGui) return

        val currentDim = player.level().dimension().location().toString()
        val visibleOrigins = WbmsClientState.repository.listVisibleInDimension(currentDim)
        if (visibleOrigins.isEmpty()) return

        val pos = player.blockPosition()
        val progress = visibleOrigins.firstNotNullOfOrNull { origin ->
            WindmillGeometry.findTrackProgress(origin, pos.x, pos.y, pos.z, yTolerance = 2)
        } ?: return

        val label: Component = when {
            progress.atCorner ->
                Component.translatable("hud.wbms.corner", progress.origin.id, progress.lap, progress.origin.pitch)
            progress.segmentKind == SegmentKind.WING ->
                Component.translatable("hud.wbms.wing", progress.origin.id, progress.lap, progress.distanceToNextCorner)
            progress.segmentKind == SegmentKind.ENTRY ->
                Component.translatable("hud.wbms.entry", progress.origin.id, progress.distanceToNextCorner)
            else ->
                Component.translatable("hud.wbms.ring", progress.origin.id, progress.lap, progress.distanceToNextCorner)
        }

        val font = client.font
        val pad = 4
        val margin = 10
        val textWidth = font.width(label)
        val textHeight = font.lineHeight
        val screenWidth = graphics.guiWidth()
        val screenHeight = graphics.guiHeight()

        val (x, y) = when (hudPosition) {
            HudPosition.TOP_LEFT -> margin to margin
            HudPosition.TOP_RIGHT -> (screenWidth - textWidth - margin) to margin
            HudPosition.BOTTOM_LEFT -> margin to (screenHeight - textHeight - margin)
            HudPosition.BOTTOM_RIGHT -> (screenWidth - textWidth - margin) to (screenHeight - textHeight - margin)
            HudPosition.ABOVE_HOTBAR -> ((screenWidth - textWidth) / 2) to (screenHeight - 58)
            HudPosition.OFF -> return
        }

        graphics.fill(x - pad, y - pad, x + textWidth + pad, y + textHeight + pad, 0x90000000.toInt())
        val color = if (progress.atCorner) 0xFFFFFF55.toInt() else 0xFFFFFFFF.toInt()
        graphics.drawString(font, label, x, y, color, true)
    }
}
