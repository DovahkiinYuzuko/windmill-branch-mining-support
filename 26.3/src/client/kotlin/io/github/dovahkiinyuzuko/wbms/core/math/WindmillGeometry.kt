package io.github.dovahkiinyuzuko.wbms.core.math

import io.github.dovahkiinyuzuko.wbms.core.model.MiningOrigin
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class BlockPos2D(val x: Int, val z: Int)

enum class SegmentKind {
    ENTRY,   // 起点から1周目への導入通路
    RING,    // 各周の外周通路
    WING     // 角から次の周へ突き出す風車の羽根
}

data class GuideSegment(
    val start: BlockPos2D,
    val end: BlockPos2D,
    val y: Int,
    val lap: Int,
    val kind: SegmentKind
)

data class CornerMarker(
    val pos: BlockPos2D,
    val y: Int,
    val lap: Int
)

data class TrackProgress(
    val origin: MiningOrigin,
    val lap: Int,
    val distanceToNextCorner: Int,
    val segmentKind: SegmentKind,
    val atCorner: Boolean
)

object WindmillGeometry {

    /**
     * ローカル座標 (u, v) をワールド座標 (x, z) に変換する。
     * v軸: initialDirection 方向
     * u軸: initialDirection から rotation 方向へ90度回した方向
     */
    fun toWorld(origin: MiningOrigin, u: Int, v: Int): BlockPos2D {
        val fwd = origin.initialDirection
        val side = fwd.turn(origin.rotation)
        val wx = origin.x + u * side.dx + v * fwd.dx
        val wz = origin.z + u * side.dz + v * fwd.dz
        return BlockPos2D(wx, wz)
    }

    /** ワールド座標 (x, z) をローカル座標 (u, v) に変換する */
    fun toLocal(origin: MiningOrigin, worldX: Int, worldZ: Int): Pair<Int, Int> {
        val dx = worldX - origin.x
        val dz = worldZ - origin.z
        val fwd = origin.initialDirection
        val side = fwd.turn(origin.rotation)
        val u = dx * side.dx + dz * side.dz
        val v = dx * fwd.dx + dz * fwd.dz
        return u to v
    }

    /**
     * プレイヤー周囲 renderRadius ブロック以内に含まれるガイド線分と角マーカーを生成する。
     */
    fun buildVisibleGuide(
        origin: MiningOrigin,
        playerX: Int,
        playerZ: Int,
        renderRadius: Int = 48
    ): Pair<List<GuideSegment>, List<CornerMarker>> {
        val s = origin.pitch
        val (pu, pv) = toLocal(origin, playerX, playerZ)
        val segments = mutableListOf<GuideSegment>()
        val corners = mutableListOf<CornerMarker>()

        fun addSegmentIfNear(u1: Int, v1: Int, u2: Int, v2: Int, lap: Int, kind: SegmentKind) {
            if (segmentIntersectsBox(u1, v1, u2, v2, pu, pv, renderRadius)) {
                segments += GuideSegment(
                    start = toWorld(origin, u1, v1),
                    end = toWorld(origin, u2, v2),
                    y = origin.y,
                    lap = lap,
                    kind = kind
                )
            }
        }

        fun addCornerIfNear(u: Int, v: Int, lap: Int) {
            if (abs(u - pu) <= renderRadius && abs(v - pv) <= renderRadius) {
                corners += CornerMarker(
                    pos = toWorld(origin, u, v),
                    y = origin.y,
                    lap = lap
                )
            }
        }

        // 導入通路: (0, 0) -> (0, s)
        addSegmentIfNear(0, 0, 0, s, lap = 1, kind = SegmentKind.ENTRY)

        val maxDist = max(abs(pu), abs(pv))
        val minLap = max(1, (maxDist - renderRadius) / s - 1)
        val maxLap = max(1, (maxDist + renderRadius) / s + 1)

        for (lap in minLap..maxLap) {
            val r = lap * s

            // 正方形の4辺（進行方向順: 上 -> 右 -> 下 -> 左）
            addSegmentIfNear(-r, r, r, r, lap, SegmentKind.RING)
            addSegmentIfNear(r, r, r, -r, lap, SegmentKind.RING)
            addSegmentIfNear(r, -r, -r, -r, lap, SegmentKind.RING)
            addSegmentIfNear(-r, -r, -r, r, lap, SegmentKind.RING)

            // 各角から外へ長さ s 突き出す4本の羽根
            addSegmentIfNear(r, r, r, r + s, lap, SegmentKind.WING)
            addSegmentIfNear(r, -r, r + s, -r, lap, SegmentKind.WING)
            addSegmentIfNear(-r, -r, -r, -r - s, lap, SegmentKind.WING)
            addSegmentIfNear(-r, r, -r - s, r, lap, SegmentKind.WING)

            // 4つの角に周回数マーカーを配置
            addCornerIfNear(r, r, lap)
            addCornerIfNear(r, -r, lap)
            addCornerIfNear(-r, -r, lap)
            addCornerIfNear(-r, r, lap)
        }

        return segments to corners
    }

    /**
     * プレイヤーが軌道上にいる場合、今いる周と「次の角までの残りブロック数」を返す。
     * 軌道外または Y 許容範囲外なら null。
     */
    fun findTrackProgress(
        origin: MiningOrigin,
        playerX: Int,
        playerY: Int,
        playerZ: Int,
        yTolerance: Int = 2
    ): TrackProgress? {
        if (abs(playerY - origin.y) > yTolerance) return null

        val s = origin.pitch
        val (u, v) = toLocal(origin, playerX, playerZ)

        // 1. 導入通路上: u == 0, v in 0..s-1
        if (u == 0 && v in 0 until s) {
            return TrackProgress(
                origin = origin,
                lap = 1,
                distanceToNextCorner = s - v,
                segmentKind = SegmentKind.ENTRY,
                atCorner = false
            )
        }

        // 2. 正方形の辺上（k >= 1）
        // 上辺: v = +R, u in [-R, +R] (進行方向 +u -> 角 (+R, +R))
        if (v > 0 && v % s == 0) {
            val lap = v / s
            val r = lap * s
            if (u in -r..r) {
                val dist = r - u
                return TrackProgress(origin, lap, dist, SegmentKind.RING, atCorner = (dist == 0))
            }
        }
        // 右辺: u = +R, v in [-R, +R] (進行方向 -v -> 角 (+R, -R))
        if (u > 0 && u % s == 0) {
            val lap = u / s
            val r = lap * s
            if (v in -r..r) {
                val dist = v + r
                return TrackProgress(origin, lap, dist, SegmentKind.RING, atCorner = (dist == 0))
            }
        }
        // 下辺: v = -R, u in [-R, +R] (進行方向 -u -> 角 (-R, -R))
        if (v < 0 && (-v) % s == 0) {
            val lap = (-v) / s
            val r = lap * s
            if (u in -r..r) {
                val dist = u + r
                return TrackProgress(origin, lap, dist, SegmentKind.RING, atCorner = (dist == 0))
            }
        }
        // 左辺: u = -R, v in [-R, +R] (進行方向 +v -> 角 (-R, +R))
        if (u < 0 && (-u) % s == 0) {
            val lap = (-u) / s
            val r = lap * s
            if (v in -r..r) {
                val dist = r - v
                return TrackProgress(origin, lap, dist, SegmentKind.RING, atCorner = (dist == 0))
            }
        }

        // 3. 羽根の上（各角から外へ長さ s、先端は次周の辺上なので上で判定済み）
        // 角0の羽根: u = +R, v in (R+1)..(R+s-1) -> 先端 (+R, R+s) まで
        if (u > 0 && u % s == 0) {
            val lap = u / s
            val r = lap * s
            if (v in (r + 1) until (r + s)) {
                return TrackProgress(origin, lap, (r + s) - v, SegmentKind.WING, atCorner = false)
            }
        }
        // 角1の羽根: v = -R, u in (R+1)..(R+s-1) -> 先端 (R+s, -R) まで
        if (v < 0 && (-v) % s == 0) {
            val lap = (-v) / s
            val r = lap * s
            if (u in (r + 1) until (r + s)) {
                return TrackProgress(origin, lap, (r + s) - u, SegmentKind.WING, atCorner = false)
            }
        }
        // 角2の羽根: u = -R, v in -(R+s-1)..-(R+1) -> 先端 (-R, -(R+s)) まで
        if (u < 0 && (-u) % s == 0) {
            val lap = (-u) / s
            val r = lap * s
            if (v in -(r + s - 1)..-(r + 1)) {
                return TrackProgress(origin, lap, v + r + s, SegmentKind.WING, atCorner = false)
            }
        }
        // 角3の羽根: v = +R, u in -(R+s-1)..-(R+1) -> 先端 (-(R+s), +R) まで
        if (v > 0 && v % s == 0) {
            val lap = v / s
            val r = lap * s
            if (u in -(r + s - 1)..-(r + 1)) {
                return TrackProgress(origin, lap, u + r + s, SegmentKind.WING, atCorner = false)
            }
        }

        return null
    }

    private fun segmentIntersectsBox(
        u1: Int, v1: Int, u2: Int, v2: Int,
        centerU: Int, centerV: Int, halfSize: Int
    ): Boolean {
        val segMinU = min(u1, u2)
        val segMaxU = max(u1, u2)
        val segMinV = min(v1, v2)
        val segMaxV = max(v1, v2)
        return segMaxU >= centerU - halfSize &&
            segMinU <= centerU + halfSize &&
            segMaxV >= centerV - halfSize &&
            segMinV <= centerV + halfSize
    }
}