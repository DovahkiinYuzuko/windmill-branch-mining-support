package io.github.dovahkiinyuzuko.wbms.client.render

import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.BufferBuilder
import com.mojang.blaze3d.vertex.BufferUploader
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import com.mojang.blaze3d.vertex.Tesselator
import com.mojang.blaze3d.vertex.VertexFormat
import io.github.dovahkiinyuzuko.wbms.client.WbmsClientState
import io.github.dovahkiinyuzuko.wbms.core.math.CornerMarker
import io.github.dovahkiinyuzuko.wbms.core.math.GuideSegment
import io.github.dovahkiinyuzuko.wbms.core.math.SegmentKind
import io.github.dovahkiinyuzuko.wbms.core.math.WindmillGeometry
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.GameRenderer
import org.joml.Matrix4f
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

object GuideRenderer {

    private val DIGIT_PATTERNS: Array<IntArray> = arrayOf(
        intArrayOf(0b111, 0b101, 0b101, 0b101, 0b111), // 0
        intArrayOf(0b010, 0b110, 0b010, 0b010, 0b111), // 1
        intArrayOf(0b111, 0b001, 0b111, 0b100, 0b111), // 2
        intArrayOf(0b111, 0b001, 0b111, 0b001, 0b111), // 3
        intArrayOf(0b101, 0b101, 0b111, 0b001, 0b001), // 4
        intArrayOf(0b111, 0b100, 0b111, 0b001, 0b111), // 5
        intArrayOf(0b111, 0b100, 0b111, 0b101, 0b111), // 6
        intArrayOf(0b111, 0b001, 0b001, 0b010, 0b010), // 7
        intArrayOf(0b111, 0b101, 0b111, 0b101, 0b111), // 8
        intArrayOf(0b111, 0b101, 0b111, 0b001, 0b111)  // 9
    )

    fun register() {
        WorldRenderEvents.AFTER_TRANSLUCENT.register(::render)
    }

    private fun render(context: WorldRenderContext) {
        val client = Minecraft.getInstance()
        val player = client.player ?: return

        val currentDim = player.level().dimension().location().toString()
        val visibleOrigins = WbmsClientState.repository.listVisibleInDimension(currentDim)
        if (visibleOrigins.isEmpty()) return

        val pos = player.blockPosition()
        val allSegments = mutableListOf<GuideSegment>()
        val allCorners = mutableListOf<CornerMarker>()

        for (origin in visibleOrigins) {
            val (segs, corners) = WindmillGeometry.buildVisibleGuide(
                origin = origin,
                playerX = pos.x,
                playerZ = pos.z,
                renderRadius = 48
            )
            allSegments += segs
            allCorners += corners
        }
        if (allSegments.isEmpty() && allCorners.isEmpty()) return

        val poseStack = context.matrixStack()
        val camera = context.camera().position

        poseStack.pushPose()
        poseStack.translate(-camera.x, -camera.y, -camera.z)
        val matrix = poseStack.last().pose()

        val tesselator = Tesselator.getInstance()
        val buffer = tesselator.builder
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR)

        for (seg in allSegments) {
            val (r, g, b, a) = when (seg.kind) {
                SegmentKind.ENTRY -> floatArrayOf(0.20f, 0.90f, 1.00f, 0.55f)
                SegmentKind.RING -> floatArrayOf(0.20f, 1.00f, 0.45f, 0.45f)
                SegmentKind.WING -> floatArrayOf(1.00f, 0.65f, 0.15f, 0.60f)
            }
            val minX = min(seg.start.x, seg.end.x) + 0.37f
            val maxX = max(seg.start.x, seg.end.x) + 0.63f
            val minZ = min(seg.start.z, seg.end.z) + 0.37f
            val maxZ = max(seg.start.z, seg.end.z) + 0.63f
            val minY = seg.y + 0.02f
            val maxY = seg.y + 0.08f
            renderBox(matrix, buffer, minX, minY, minZ, maxX, maxY, maxZ, r, g, b, a)
        }

        for (corner in allCorners) {
            val cx = corner.pos.x + 0.5f
            val cy = corner.y.toFloat()
            val cz = corner.pos.z + 0.5f

            renderBox(
                matrix, buffer,
                corner.pos.x + 0.15f, cy + 0.03f, corner.pos.z + 0.15f,
                corner.pos.x + 0.85f, cy + 0.11f, corner.pos.z + 0.85f,
                1.00f, 0.95f, 0.20f, 0.65f
            )

            val dx = (camera.x - cx).toFloat()
            val dz = (camera.z - cz).toFloat()
            val dist = hypot(dx, dz)
            if (dist in 0.01f..32f) {
                val rightX = dz / dist
                val rightZ = -dx / dist
                renderLapNumber(
                    matrix = matrix,
                    buffer = buffer,
                    lap = corner.lap,
                    centerX = cx,
                    baseY = cy + 0.90f,
                    centerZ = cz,
                    rightX = rightX,
                    rightZ = rightZ
                )
            }
        }

        RenderSystem.enableBlend()
        RenderSystem.defaultBlendFunc()
        RenderSystem.enableDepthTest()
        RenderSystem.depthMask(false)
        RenderSystem.disableCull()
        RenderSystem.setShader(GameRenderer::getPositionColorShader)

        BufferUploader.drawWithShader(buffer.end())

        RenderSystem.enableCull()
        RenderSystem.depthMask(true)
        RenderSystem.disableBlend()
        poseStack.popPose()
    }

    private fun renderLapNumber(
        matrix: Matrix4f,
        buffer: BufferBuilder,
        lap: Int,
        centerX: Float,
        baseY: Float,
        centerZ: Float,
        rightX: Float,
        rightZ: Float
    ) {
        val text = lap.toString()
        val pixelSize = 0.09f
        val digitCols = 3
        val gapCols = 1
        val totalCols = text.length * digitCols + (text.length - 1) * gapCols
        val startOffset = -totalCols * pixelSize * 0.5f

        text.forEachIndexed { idx, ch ->
            val digit = ch - '0'
            if (digit !in 0..9) return@forEachIndexed
            val pattern = DIGIT_PATTERNS[digit]
            val colBase = idx * (digitCols + gapCols)

            for (row in 0 until 5) {
                val bits = pattern[row]
                val yTop = baseY + (5 - row) * pixelSize
                val yBot = yTop - pixelSize
                for (col in 0 until digitCols) {
                    if ((bits and (1 shl (2 - col))) != 0) {
                        val h0 = startOffset + (colBase + col) * pixelSize
                        val h1 = h0 + pixelSize
                        val x0 = centerX + rightX * h0
                        val z0 = centerZ + rightZ * h0
                        val x1 = centerX + rightX * h1
                        val z1 = centerZ + rightZ * h1
                        renderQuad(
                            matrix, buffer,
                            x0, yBot, z0,
                            x1, yTop, z1,
                            1.00f, 1.00f, 0.30f, 0.90f
                        )
                    }
                }
            }
        }
    }

    private fun renderQuad(
        matrix: Matrix4f,
        buffer: BufferBuilder,
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        r: Float, g: Float, b: Float, a: Float
    ) {
        buffer.vertex(matrix, x0, y0, z0).color(r, g, b, a).endVertex()
        buffer.vertex(matrix, x1, y0, z1).color(r, g, b, a).endVertex()
        buffer.vertex(matrix, x1, y1, z1).color(r, g, b, a).endVertex()
        buffer.vertex(matrix, x0, y1, z0).color(r, g, b, a).endVertex()
    }

    private fun renderBox(
        m: Matrix4f,
        buf: BufferBuilder,
        minX: Float, minY: Float, minZ: Float,
        maxX: Float, maxY: Float, maxZ: Float,
        r: Float, g: Float, b: Float, a: Float
    ) {
        // Front
        buf.vertex(m, minX, minY, maxZ).color(r, g, b, a).endVertex()
        buf.vertex(m, maxX, minY, maxZ).color(r, g, b, a).endVertex()
        buf.vertex(m, maxX, maxY, maxZ).color(r, g, b, a).endVertex()
        buf.vertex(m, minX, maxY, maxZ).color(r, g, b, a).endVertex()
        // Back
        buf.vertex(m, maxX, minY, minZ).color(r, g, b, a).endVertex()
        buf.vertex(m, minX, minY, minZ).color(r, g, b, a).endVertex()
        buf.vertex(m, minX, maxY, minZ).color(r, g, b, a).endVertex()
        buf.vertex(m, maxX, maxY, minZ).color(r, g, b, a).endVertex()
        // Left
        buf.vertex(m, minX, minY, minZ).color(r, g, b, a).endVertex()
        buf.vertex(m, minX, minY, maxZ).color(r, g, b, a).endVertex()
        buf.vertex(m, minX, maxY, maxZ).color(r, g, b, a).endVertex()
        buf.vertex(m, minX, maxY, minZ).color(r, g, b, a).endVertex()
        // Right
        buf.vertex(m, maxX, minY, maxZ).color(r, g, b, a).endVertex()
        buf.vertex(m, maxX, minY, minZ).color(r, g, b, a).endVertex()
        buf.vertex(m, maxX, maxY, minZ).color(r, g, b, a).endVertex()
        buf.vertex(m, maxX, maxY, maxZ).color(r, g, b, a).endVertex()
        // Top
        buf.vertex(m, minX, maxY, maxZ).color(r, g, b, a).endVertex()
        buf.vertex(m, maxX, maxY, maxZ).color(r, g, b, a).endVertex()
        buf.vertex(m, maxX, maxY, minZ).color(r, g, b, a).endVertex()
        buf.vertex(m, minX, maxY, minZ).color(r, g, b, a).endVertex()
        // Bottom
        buf.vertex(m, minX, minY, minZ).color(r, g, b, a).endVertex()
        buf.vertex(m, maxX, minY, minZ).color(r, g, b, a).endVertex()
        buf.vertex(m, maxX, minY, maxZ).color(r, g, b, a).endVertex()
        buf.vertex(m, minX, minY, maxZ).color(r, g, b, a).endVertex()
    }
}
