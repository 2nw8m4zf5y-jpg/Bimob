package com.bimob.app.ui.workspace

import com.bimob.app.editor.NativeTopologyNode
import com.bimob.app.editor.TypedGeometry
import com.bimob.app.editor.Vec2
import kotlin.math.hypot

/**
 * Workspace cursor snap preview. It only snaps the viewport cursor to real wall-axis
 * endpoints first, then interior wall-axis projections for T-junction placement.
 */
internal fun snapWorkspaceEndpoint(raw: Vec2, geometry: TypedGeometry?, zoomPxPerMeter: Float, thresholdPx: Float): Vec2 {
    if (geometry == null || !zoomPxPerMeter.isFinite() || zoomPxPerMeter <= 0f || !thresholdPx.isFinite() || thresholdPx <= 0f) return raw
    val thresholdMeters = thresholdPx / zoomPxPerMeter
    var bestEndpoint: Vec2? = null
    var bestEndpointDistance = thresholdMeters.toDouble()
    geometry.walls.forEach { wall ->
        listOf(wall.axisStart, wall.axisEnd).forEach { endpoint ->
            val distance = hypot(raw.x - endpoint.x, raw.y - endpoint.y)
            if (distance < bestEndpointDistance) {
                bestEndpointDistance = distance
                bestEndpoint = endpoint
            }
        }
    }
    if (bestEndpoint != null) return bestEndpoint
    var bestProjection: Vec2? = null
    var bestProjectionDistance = thresholdMeters.toDouble()
    geometry.walls.forEach { wall ->
        val dx = wall.axisEnd.x - wall.axisStart.x
        val dy = wall.axisEnd.y - wall.axisStart.y
        val lengthSquared = dx * dx + dy * dy
        if (!lengthSquared.isFinite() || lengthSquared <= 1e-18) return@forEach
        val t = ((raw.x - wall.axisStart.x) * dx + (raw.y - wall.axisStart.y) * dy) / lengthSquared
        if (!t.isFinite() || t <= 1e-9 || t >= 1.0 - 1e-9) return@forEach
        val projection = Vec2(wall.axisStart.x + t * dx, wall.axisStart.y + t * dy)
        val distance = hypot(raw.x - projection.x, raw.y - projection.y)
        if (distance < bestProjectionDistance) {
            bestProjectionDistance = distance
            bestProjection = projection
        }
    }
    return bestProjection ?: raw
}


internal fun resolveWallEndpoint(start: Vec2, candidate: Vec2, ortho: Boolean): Vec2 {
    if (!ortho) return candidate
    return if (kotlin.math.abs(candidate.x - start.x) >= kotlin.math.abs(candidate.y - start.y)) Vec2(candidate.x, start.y)
    else Vec2(start.x, candidate.y)
}


internal data class WallEndpointOperationState(
    val start: Vec2,
    val snapTarget: Vec2,
    val resolvedEndpoint: Vec2
)

internal fun beginWallEndpointOperation(start: Vec2, snapTarget: Vec2, ortho: Boolean): WallEndpointOperationState =
    WallEndpointOperationState(start, snapTarget, resolveWallEndpoint(start, snapTarget, ortho))

internal fun updateWallEndpointOperation(
    operation: WallEndpointOperationState,
    snapTarget: Vec2,
    ortho: Boolean
): WallEndpointOperationState =
    operation.copy(snapTarget = snapTarget, resolvedEndpoint = resolveWallEndpoint(operation.start, snapTarget, ortho))

/** Commit consumes the exact endpoint retained by preview state; it never re-reads raw pointer coordinates. */
internal fun commitWallEndpointOperation(operation: WallEndpointOperationState): Vec2 = operation.resolvedEndpoint

data class ViewportTransform(val zoom: Float, val panX: Float, val panY: Float)

/** Applies a two-pointer transform while preserving the world point under the gesture centroid. */
internal fun transformViewport(
    zoom: Float, panX: Float, panY: Float,
    centroidX: Float, centroidY: Float,
    panDeltaX: Float, panDeltaY: Float, zoomFactor: Float,
    viewportWidth: Float, viewportHeight: Float
): ViewportTransform {
    require(listOf(zoom, panX, panY, centroidX, centroidY, panDeltaX, panDeltaY, zoomFactor, viewportWidth, viewportHeight).all { it.isFinite() })
    require(zoom > 0f && zoomFactor > 0f && viewportWidth > 0f && viewportHeight > 0f)
    val nextZoom = (zoom * zoomFactor).coerceIn(12f, 240f)
    val worldX = (centroidX - viewportWidth / 2f - panX) / zoom
    val worldY = (viewportHeight / 2f - centroidY + panY) / zoom
    val nextPanX = centroidX + panDeltaX - viewportWidth / 2f - worldX * nextZoom
    val nextPanY = centroidY + panDeltaY - viewportHeight / 2f + worldY * nextZoom
    return ViewportTransform(nextZoom, nextPanX, nextPanY)
}


/** UI hit testing only: this radius never changes geometric snap tolerance or coordinates. */
internal fun nearestTopologyNodeHit(point: Vec2, nodes: List<NativeTopologyNode>, zoomPxPerMeter: Float, hitRadiusPx: Float): NativeTopologyNode? {
    if (!zoomPxPerMeter.isFinite() || zoomPxPerMeter <= 0f || !hitRadiusPx.isFinite() || hitRadiusPx <= 0f) return null
    val radiusMeters = hitRadiusPx / zoomPxPerMeter
    val limitSquared = radiusMeters * radiusMeters
    return nodes.asSequence().map { node ->
        val dx = point.x - node.xMeters
        val dy = point.y - node.yMeters
        Triple(node, dx * dx + dy * dy, node.id)
    }.filter { it.second <= limitSquared }
        .minWithOrNull(compareBy<Triple<NativeTopologyNode, Double, String>> { it.second }.thenBy { it.third })?.first
}
