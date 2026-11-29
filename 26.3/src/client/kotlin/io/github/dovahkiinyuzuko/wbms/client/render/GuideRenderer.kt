package io.github.dovahkiinyuzuko.wbms.client.render

import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.VertexConsumer
import com.mojang.renderpearl.api.commands.RenderPass
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology
import com.mojang.renderpearl.api.pipeline.RenderPipeline
import io.github.dovahkiinyuzuko.wbms.client.WbmsClientState
import io.github.dovahkiinyuzuko.wbms.core.math.CornerMarker
import io.github.dovahkiinyuzuko.wbms.core.math.GuideSegment
import io.github.dovahkiinyuzuko.wbms.core.math.SegmentKind
import io.github.dovahkiinyuzuko.wbms.core.math.WindmillGeometry
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionContext
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelTerrainRenderContext
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.client.renderer.StagedVertexBuffer
import org.joml.Matrix4f
import org.joml.Matrix4fc
import org.joml.Vector3f
import org.joml.Vector4f
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

object GuideRenderer {

    private val GUIDE_PIPELINE: RenderPipeline = RenderPipelines.DEBUG_FILLED_BOX

    private val COLOR_MODULATOR = Vector4f(1f, 1f, 1f, 1f)
    private val MODEL_OFFSET = Vector3f()
    private val TEXTURE_MATRIX = Matrix4f()
    private val STAGED_BUFFER = StagedVertexBuffer({ "WBMS Guide Buffer" }, 262144)

    @Volatile
    private var extractedState: ExtractedGuideState = ExtractedGuideState.EMPTY
    private var currentDraw: StagedVertexBuffer.Draw? = null

    private data class ExtractedGuideState(
        val segments: List<GuideSegment>,
        val corners: List<CornerMarker>
    ) {
        val isEmpty: Boolean get() = segments.isEmpty() && corners.isEmpty()

        companion object {
            val EMPTY = ExtractedGuideState(emptyList(), emptyList())
        }
    }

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
        GuideRenderHooks.register(::draw, ::close)
        LevelExtractionEvents.END_EXTRACTION.register(::extract)
        LevelRenderEvents.BEFORE_RENDER_PASS.register(::prepare)
        LevelRenderEvents.END_MAIN.register { STAGED_BUFFER.endFrame() }
    }

    private fun extract(context: LevelExtractionContext) {
        val client = Minecraft.getInstance()
        val player = client.player
        if (player == null) {
            extractedState = ExtractedGuideState.EMPTY
            return
        }

        val currentDim = player.level().dimension().identifier().toString()
        val visibleOrigins = WbmsClientState.repository.listVisibleInDimension(currentDim)
        if (visibleOrigins.isEmpty()) {
            extractedState = ExtractedGuideState.EMPTY
            return
        }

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

        extractedState = ExtractedGuideState(allSegments, allCorners)
    }

    private fun prepare(context: LevelTerrainRenderContext) {
        val state = extractedState
        if (state.isEmpty) {
            currentDraw = null
            return
        }

        val formatBinding = GUIDE_PIPELINE.getVertexFormatBinding(0) ?: return
        val primitive = GUIDE_PIPELINE.primitiveTopology
        val draw = STAGED_BUFFER.appendDraw(
            formatBinding,
            primitive,
            if (primitive == PrimitiveTopology.QUADS) RenderSystem.getProjectionType().vertexSorting() else null
        )

        val camera = context.levelState().cameraRenderState.pos
        val matrix = Matrix4f().translate((-camera.x).toFloat(), (-camera.y).toFloat(), (-camera.z).toFloat())
        val builder = STAGED_BUFFER.getVertexBuilder(draw)

        for (seg in state.segments) {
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
            renderBox(matrix, builder, minX, minY, minZ, maxX, maxY, maxZ, r, g, b, a)
        }

        for (corner in state.corners) {
            val cx = corner.pos.x + 0.5f
            val cy = corner.y.toFloat()
            val cz = corner.pos.z + 0.5f

            renderBox(
                matrix, builder,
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
                    buffer = builder,
                    lap = corner.lap,
                    centerX = cx,
                    baseY = cy + 0.90f,
                    centerZ = cz,
                    rightX = rightX,
                    rightZ = rightZ
                )
            }
        }

        STAGED_BUFFER.upload()
        currentDraw = draw
    }

    private fun draw(renderPass: RenderPass) {
        val draw = currentDraw ?: return
        val info = STAGED_BUFFER.getExecuteInfo(draw) ?: return

        val dynamicTransforms = RenderSystem.getDynamicUniforms()
            .writeTransform(RenderSystem.getModelViewMatrixCopy(), COLOR_MODULATOR, MODEL_OFFSET, TEXTURE_MATRIX)

        renderPass.pushDebugGroup { "WBMS Guide Rendering" }
        renderPass.setPipeline(RenderSystem.getCompiledPipeline(GUIDE_PIPELINE))
        RenderSystem.bindDefaultUniforms(renderPass)
        renderPass.setUniform("DynamicTransforms", dynamicTransforms)
        renderPass.setVertexBuffer(0, info.vertexBuffer().slice())
        renderPass.setIndexBuffer(info.indexBuffer(), info.indexType())
        renderPass.drawIndexed(info.indexCount(), 1, info.firstIndex(), info.baseVertex(), 0)
        renderPass.popDebugGroup()
    }

    private fun close() {
        STAGED_BUFFER.close()
    }

    private fun renderLapNumber(
        matrix: Matrix4fc,
        buffer: VertexConsumer,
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
                        renderDoubleSidedQuad(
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

    private fun renderDoubleSidedQuad(
        matrix: Matrix4fc,
        buffer: VertexConsumer,
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        r: Float, g: Float, b: Float, a: Float
    ) {
        buffer.addVertex(matrix, x0, y0, z0).setColor(r, g, b, a)
        buffer.addVertex(matrix, x1, y0, z1).setColor(r, g, b, a)
        buffer.addVertex(matrix, x1, y1, z1).setColor(r, g, b, a)
        buffer.addVertex(matrix, x0, y1, z0).setColor(r, g, b, a)
        buffer.addVertex(matrix, x1, y0, z1).setColor(r, g, b, a)
        buffer.addVertex(matrix, x0, y0, z0).setColor(r, g, b, a)
        buffer.addVertex(matrix, x0, y1, z0).setColor(r, g, b, a)
        buffer.addVertex(matrix, x1, y1, z1).setColor(r, g, b, a)
    }

    private fun renderBox(
        m: Matrix4fc,
        buf: VertexConsumer,
        minX: Float, minY: Float, minZ: Float,
        maxX: Float, maxY: Float, maxZ: Float,
        r: Float, g: Float, b: Float, a: Float
    ) {
        buf.addVertex(m, minX, minY, maxZ).setColor(r, g, b, a)
        buf.addVertex(m, maxX, minY, maxZ).setColor(r, g, b, a)
        buf.addVertex(m, maxX, maxY, maxZ).setColor(r, g, b, a)
        buf.addVertex(m, minX, maxY, maxZ).setColor(r, g, b, a)
        buf.addVertex(m, maxX, minY, minZ).setColor(r, g, b, a)
        buf.addVertex(m, minX, minY, minZ).setColor(r, g, b, a)
        buf.addVertex(m, minX, maxY, minZ).setColor(r, g, b, a)
        buf.addVertex(m, maxX, maxY, minZ).setColor(r, g, b, a)
        buf.addVertex(m, minX, minY, minZ).setColor(r, g, b, a)
        buf.addVertex(m, minX, minY, maxZ).setColor(r, g, b, a)
        buf.addVertex(m, minX, maxY, maxZ).setColor(r, g, b, a)
        buf.addVertex(m, minX, maxY, minZ).setColor(r, g, b, a)
        buf.addVertex(m, maxX, minY, maxZ).setColor(r, g, b, a)
        buf.addVertex(m, maxX, minY, minZ).setColor(r, g, b, a)
        buf.addVertex(m, maxX, maxY, minZ).setColor(r, g, b, a)
        buf.addVertex(m, maxX, maxY, maxZ).setColor(r, g, b, a)
        buf.addVertex(m, minX, maxY, maxZ).setColor(r, g, b, a)
        buf.addVertex(m, maxX, maxY, maxZ).setColor(r, g, b, a)
        buf.addVertex(m, maxX, maxY, minZ).setColor(r, g, b, a)
        buf.addVertex(m, minX, maxY, minZ).setColor(r, g, b, a)
        buf.addVertex(m, minX, minY, minZ).setColor(r, g, b, a)
        buf.addVertex(m, maxX, minY, minZ).setColor(r, g, b, a)
        buf.addVertex(m, maxX, minY, maxZ).setColor(r, g, b, a)
        buf.addVertex(m, minX, minY, maxZ).setColor(r, g, b, a)
    }
}