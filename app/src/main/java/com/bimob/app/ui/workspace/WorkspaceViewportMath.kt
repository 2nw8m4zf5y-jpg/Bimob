package com.bimob.app.ui.workspace

import com.bimob.app.editor.NativeTopologyNode
import com.bimob.app.editor.TypedGeometry
import com.bimob.app.editor.Vec2
import kotlin.math.abs
import kotlin.math.hypot

internal enum class WorkspaceSnapKind { NONE, ENDPOINT, EDGE }
internal data class WorkspaceSnapResult(val point: Vec2, val kind: WorkspaceSnapKind, val wallId: String? = null)

internal fun clearedWorkspaceSnap(): WorkspaceSnapResult =
    WorkspaceSnapResult(Vec2(0.0, 0.0), WorkspaceSnapKind.NONE)
private data class SnapCandidate(val point: Vec2, val kind: WorkspaceSnapKind, val wallId: String, val parameter: Double, val distancePx: Double)

/** Screen-space acquisition radius converted to world metres for the current camera. */
internal fun snapRadiusWorldMeters(screenRadiusPx: Float, cameraZoomPxPerMeter: Float): Double? =
    if (screenRadiusPx.isFinite() && screenRadiusPx > 0f && cameraZoomPxPerMeter.isFinite() && cameraZoomPxPerMeter > 0f)
        screenRadiusPx.toDouble() / cameraZoomPxPerMeter.toDouble() else null

/**
 * Endpoint priority is a strict screen-space tie: endpoint distance must be < nearest edge + tie.
 * The comparison is performed on the computed Double distances directly with eps = 0px (no
 * ULP dead band), so adjacent representable values on either side remain distinct.
 * Acquisition/priority radii and drag hysteresis are separate policies.
 */
internal fun endpointHasSnapPriority(
    endpointDistancePx: Double,
    nearestEdgeDistancePx: Double,
    endpointPriorityLimitPx: Double,
    tiePx: Double = 4.0
): Boolean {
    if (!endpointDistancePx.isFinite() || !endpointPriorityLimitPx.isFinite() ||
        !tiePx.isFinite() || tiePx < 0.0 || endpointDistancePx > endpointPriorityLimitPx) {
        return false
    }
    return nearestEdgeDistancePx == Double.POSITIVE_INFINITY ||
        (nearestEdgeDistancePx.isFinite() && nearestEdgeDistancePx >= 0.0 &&
            endpointDistancePx < nearestEdgeDistancePx + tiePx)
}

/**
 * Snap acquisition is evaluated in screen pixels. Endpoint bias is limited to the priority zone
 * (12px by default) and a strict 4px distance tie threshold; stable IDs break ties.
 * An endpoint wins only when it is strictly closer than nearestEdgeDistance + 4px.
 * Equality at the 4px boundary is not a tie: the nearer edge wins. This is a UI acquisition
 * policy, not geometric tolerance.
 */
internal fun snapWorkspaceCandidate(raw: Vec2, geometry: TypedGeometry?, zoomPxPerMeter: Float, thresholdPx: Float, endpointPriorityRadiusPx: Float = 12f, previousSnap: WorkspaceSnapResult? = null, hysteresisPx: Float = 6f, excludeWallId: String? = null, currentLevelId: String? = null): WorkspaceSnapResult {
    if (geometry == null || !zoomPxPerMeter.isFinite() || zoomPxPerMeter <= 0f ||
        !thresholdPx.isFinite() || thresholdPx <= 0f || !endpointPriorityRadiusPx.isFinite() || endpointPriorityRadiusPx <= 0f || !hysteresisPx.isFinite() || hysteresisPx < 0f || !raw.x.isFinite() || !raw.y.isFinite()) {
        return WorkspaceSnapResult(raw, WorkspaceSnapKind.NONE)
    }
    val zoom = zoomPxPerMeter.toDouble()
    val radiusWorld = snapRadiusWorldMeters(thresholdPx, zoomPxPerMeter) ?: return WorkspaceSnapResult(raw, WorkspaceSnapKind.NONE)
    val hysteresisWorld = hysteresisPx.toDouble() / zoom
    // Drag-only hysteresis: retain the active wall/endpoint up to threshold+hysteresis.
    // The target is recomputed on that wall; stale or deleted targets are not retained.
    previousSnap?.takeIf { it.kind != WorkspaceSnapKind.NONE && it.wallId != null && it.wallId != excludeWallId }?.let { previous ->
        val wall = geometry.walls.firstOrNull { it.id == previous.wallId }
        if (wall != null && (currentLevelId == null || wall.levelId == currentLevelId)) {
            val releaseLimitWorld = radiusWorld + hysteresisWorld
            if (previous.kind == WorkspaceSnapKind.ENDPOINT) {
                val endpoint = listOf(wall.axisStart, wall.axisEnd).firstOrNull {
                    hypot(it.x - previous.point.x, it.y - previous.point.y) <= 1e-6
                }
                if (endpoint != null && hypot(raw.x - endpoint.x, raw.y - endpoint.y) <= releaseLimitWorld) {
                    return WorkspaceSnapResult(endpoint, WorkspaceSnapKind.ENDPOINT, wall.id)
                }
            } else if (previous.kind == WorkspaceSnapKind.EDGE) {
                val a = wall.axisStart; val b = wall.axisEnd
                val dx = b.x - a.x; val dy = b.y - a.y; val lengthSquared = dx * dx + dy * dy
                if (lengthSquared > 1e-18 && lengthSquared.isFinite()) {
                    val t = ((raw.x - a.x) * dx + (raw.y - a.y) * dy) / lengthSquared
                    if (t.isFinite() && t in 0.0..1.0) {
                        val projected = Vec2(a.x + t * dx, a.y + t * dy)
                        if (hypot(raw.x - projected.x, raw.y - projected.y) <= releaseLimitWorld) {
                            return WorkspaceSnapResult(projected, WorkspaceSnapKind.EDGE, wall.id)
                        }
                    }
                }
            }
        }
    }
    val limitPx = thresholdPx.toDouble()
    val endpointPriorityLimitPx = minOf(endpointPriorityRadiusPx.toDouble(), limitPx)
    val candidates = ArrayList<SnapCandidate>()
    geometry.walls.forEach { wall ->
        if (wall.id == excludeWallId) return@forEach
        if (currentLevelId != null && wall.levelId != currentLevelId) return@forEach
        val a = wall.axisStart
        val b = wall.axisEnd
        val dx = b.x - a.x
        val dy = b.y - a.y
        val lengthSquared = dx * dx + dy * dy
        if (!lengthSquared.isFinite() || lengthSquared <= 1e-18) return@forEach
        listOf(Triple(a, 0.0, "A"), Triple(b, 1.0, "B")).forEach { (endpoint, t, _) ->
            val distanceWorld = hypot(raw.x - endpoint.x, raw.y - endpoint.y)
            val distancePx = distanceWorld * zoom
            if (distanceWorld.isFinite() && distanceWorld <= radiusWorld) {
                candidates += SnapCandidate(endpoint, WorkspaceSnapKind.ENDPOINT, wall.id, t, distancePx)
            }
        }
        val rawT = ((raw.x - a.x) * dx + (raw.y - a.y) * dy) / lengthSquared
        if (rawT.isFinite() && rawT in 0.0..1.0) {
            val t = rawT.coerceIn(0.0, 1.0)
            val projected = Vec2(a.x + t * dx, a.y + t * dy)
            val distanceWorld = hypot(raw.x - projected.x, raw.y - projected.y)
            val distancePx = distanceWorld * zoom
            if (distanceWorld.isFinite() && distanceWorld <= radiusWorld) {
                candidates += SnapCandidate(projected, WorkspaceSnapKind.EDGE, wall.id, t, distancePx)
            }
        }
    }
    val nearestEdgeDistancePx = candidates.asSequence()
        .filter { it.kind == WorkspaceSnapKind.EDGE }
        .minOfOrNull { it.distancePx } ?: Double.POSITIVE_INFINITY
    val endpointPriorityTieThresholdPx = 4.0
    val endpointPriorityWins = { candidate: SnapCandidate ->
        candidate.kind == WorkspaceSnapKind.ENDPOINT &&
            endpointHasSnapPriority(
                candidate.distancePx,
                nearestEdgeDistancePx,
                endpointPriorityLimitPx,
                endpointPriorityTieThresholdPx
            )
    }
    val best = candidates.minWithOrNull(
        compareBy<SnapCandidate> {
            if (endpointPriorityWins(it)) 0 else 1
        }
            .thenBy { it.distancePx }
            .thenBy { if (it.kind == WorkspaceSnapKind.ENDPOINT) 0 else 1 }
            .thenBy { it.wallId }
            .thenBy { it.parameter }
    ) ?: return WorkspaceSnapResult(raw, WorkspaceSnapKind.NONE)
    return WorkspaceSnapResult(best.point, best.kind, best.wallId)
}

/** Compatibility convenience for callers that only need the resolved cursor point. */
internal fun snapWorkspaceEndpoint(raw: Vec2, geometry: TypedGeometry?, zoomPxPerMeter: Float, thresholdPx: Float, endpointPriorityRadiusPx: Float = 12f): Vec2 =
    snapWorkspaceCandidate(raw, geometry, zoomPxPerMeter, thresholdPx, endpointPriorityRadiusPx).point

/**
 * One authoritative inverse transform for the active workspace Canvas.
 * Inputs and outputs are local Canvas pixels and world metres; pan is in pixels.
 */
internal fun workspaceScreenToWorld(
    screenX: Double, screenY: Double, canvasWidthPx: Double, canvasHeightPx: Double,
    zoomPxPerMeter: Double, panXpx: Double, panYpx: Double
): Vec2 {
    if (!listOf(screenX, screenY, canvasWidthPx, canvasHeightPx, zoomPxPerMeter, panXpx, panYpx).all { it.isFinite() } ||
        canvasWidthPx <= 0.0 || canvasHeightPx <= 0.0 || zoomPxPerMeter <= 0.0) return Vec2(Double.NaN, Double.NaN)
    return Vec2(
        (screenX - canvasWidthPx / 2.0 - panXpx) / zoomPxPerMeter,
        (canvasHeightPx / 2.0 + panYpx - screenY) / zoomPxPerMeter
    )
}

internal fun workspaceWorldToScreen(
    point: Vec2, canvasWidthPx: Double, canvasHeightPx: Double,
    zoomPxPerMeter: Double, panXpx: Double, panYpx: Double
): Vec2 {
    if (!listOf(point.x, point.y, canvasWidthPx, canvasHeightPx, zoomPxPerMeter, panXpx, panYpx).all { it.isFinite() } ||
        canvasWidthPx <= 0.0 || canvasHeightPx <= 0.0 || zoomPxPerMeter <= 0.0) return Vec2(Double.NaN, Double.NaN)
    return Vec2(
        canvasWidthPx / 2.0 + panXpx + point.x * zoomPxPerMeter,
        canvasHeightPx / 2.0 + panYpx - point.y * zoomPxPerMeter
    )
}

internal fun resolveWallEndpoint(start: Vec2, snap: WorkspaceSnapResult, ortho: Boolean): Vec2 {
    // A selected snap is an authoritative geometric target. Ortho must not move it after
    // acquisition; doing so made the reticle and committed T-junction disagree.
    if (snap.kind != WorkspaceSnapKind.NONE || !ortho) return snap.point
    val candidate = snap.point
    return if (abs(candidate.x - start.x) >= abs(candidate.y - start.y)) Vec2(candidate.x, start.y)
    else Vec2(start.x, candidate.y)
}

internal data class WallEndpointOperationState(
    val start: Vec2,
    val snapTarget: Vec2,
    val snapKind: WorkspaceSnapKind,
    val resolvedEndpoint: Vec2
)

internal fun beginWallEndpointOperation(start: Vec2, snap: WorkspaceSnapResult, ortho: Boolean): WallEndpointOperationState =
    WallEndpointOperationState(start, snap.point, snap.kind, resolveWallEndpoint(start, snap, ortho))

internal fun updateWallEndpointOperation(
    operation: WallEndpointOperationState,
    snap: WorkspaceSnapResult,
    ortho: Boolean
): WallEndpointOperationState =
    operation.copy(snapTarget = snap.point, snapKind = snap.kind, resolvedEndpoint = resolveWallEndpoint(operation.start, snap, ortho))

/** Commit consumes the exact endpoint retained by preview state; it never re-reads raw pointer coordinates. */
internal fun commitWallEndpointOperation(operation: WallEndpointOperationState): Vec2 = operation.resolvedEndpoint

/** Resolve pointer-up's final snap before commit; it may differ from the last move event. */
internal fun commitWallEndpointOperation(operation: WallEndpointOperationState, tapSnap: WorkspaceSnapResult, ortho: Boolean): Vec2 =
    commitWallEndpointOperation(updateWallEndpointOperation(operation, tapSnap, ortho))

internal data class WorkspaceWallMoveSnapContext(
    val wallId: String,
    val pointerStart: Vec2,
    val originalAxisStart: Vec2,
    val originalAxisEnd: Vec2
)

internal data class WorkspaceDragSnapState(
    val lastResolvedPoint: Vec2,
    val previousSnap: WorkspaceSnapResult,
    val excludeWallId: String? = null,
    val wallMoveContext: WorkspaceWallMoveSnapContext? = null,
    val lastAppliedMoveDelta: Vec2 = Vec2(0.0, 0.0)
)

internal data class WorkspaceDragSnapUpdate(
    val state: WorkspaceDragSnapState,
    val delta: Vec2,
    val resolved: WorkspaceSnapResult
)

/** Resolves each drag position, including the final pointer-up position, through the same snap policy. */
internal fun updateWorkspaceDragSnap(
    state: WorkspaceDragSnapState,
    raw: Vec2,
    geometry: TypedGeometry?,
    zoomPxPerMeter: Float,
    thresholdPx: Float,
    endpointPriorityRadiusPx: Float,
    hysteresisPx: Float,
    snapEnabled: Boolean,
    currentLevelId: String? = null
): WorkspaceDragSnapUpdate {
    val pointerSnap = if (snapEnabled) {
        snapWorkspaceCandidate(
            raw, geometry, zoomPxPerMeter, thresholdPx, endpointPriorityRadiusPx,
            previousSnap = state.previousSnap, hysteresisPx = hysteresisPx,
            excludeWallId = state.excludeWallId, currentLevelId = currentLevelId
        )
    } else {
        WorkspaceSnapResult(raw, WorkspaceSnapKind.NONE)
    }
    val moveContext = state.wallMoveContext
    if (moveContext != null) {
        val rawTotalDelta = resolvedWorldDragDelta(moveContext.pointerStart, raw)
        if (!rawTotalDelta.x.isFinite() || !rawTotalDelta.y.isFinite()) {
            return WorkspaceDragSnapUpdate(
                state.copy(lastResolvedPoint = pointerSnap.point, previousSnap = clearedWorkspaceSnap()),
                Vec2(Double.NaN, Double.NaN),
                pointerSnap
            )
        }
        val proposedStart = Vec2(moveContext.originalAxisStart.x + rawTotalDelta.x, moveContext.originalAxisStart.y + rawTotalDelta.y)
        val proposedEnd = Vec2(moveContext.originalAxisEnd.x + rawTotalDelta.x, moveContext.originalAxisEnd.y + rawTotalDelta.y)
        val moveCandidates = ArrayList<Triple<WorkspaceSnapResult, Double, Int>>()
        if (snapEnabled && zoomPxPerMeter.isFinite() && zoomPxPerMeter > 0f) {
            listOf(proposedStart, proposedEnd).forEachIndexed { endpointIndex, proposed ->
                val candidate = snapWorkspaceCandidate(
                    proposed, geometry, zoomPxPerMeter, thresholdPx, endpointPriorityRadiusPx,
                    previousSnap = state.previousSnap, hysteresisPx = hysteresisPx,
                    excludeWallId = moveContext.wallId, currentLevelId = currentLevelId
                )
                if (candidate.kind != WorkspaceSnapKind.NONE) {
                    val distancePx = hypot(proposed.x - candidate.point.x, proposed.y - candidate.point.y) * zoomPxPerMeter.toDouble()
                    if (distancePx.isFinite()) moveCandidates += Triple(candidate, distancePx, endpointIndex)
                }
            }
        }
        val chosen = moveCandidates.minWithOrNull(
            compareBy<Triple<WorkspaceSnapResult, Double, Int>> { it.second }
                .thenBy { it.first.wallId.orEmpty() }
                .thenBy { it.third }
        )
        val appliedTotalDelta = chosen?.let { target ->
            val proposed = if (target.third == 0) proposedStart else proposedEnd
            Vec2(
                rawTotalDelta.x + target.first.point.x - proposed.x,
                rawTotalDelta.y + target.first.point.y - proposed.y
            )
        } ?: rawTotalDelta
        val resolved = chosen?.first ?: pointerSnap
        val nextState = state.copy(
            lastResolvedPoint = pointerSnap.point,
            previousSnap = chosen?.first ?: clearedWorkspaceSnap(),
            lastAppliedMoveDelta = appliedTotalDelta
        )
        return WorkspaceDragSnapUpdate(
            nextState,
            resolvedWorldDragDelta(state.lastAppliedMoveDelta, appliedTotalDelta),
            resolved
        )
    }
    val delta = resolvedWorldDragDelta(state.lastResolvedPoint, pointerSnap.point)
    return WorkspaceDragSnapUpdate(
        state.copy(lastResolvedPoint = pointerSnap.point, previousSnap = pointerSnap),
        delta,
        pointerSnap
    )
}

/** Delta between consecutive resolved world-space pointer targets; independent of raw MotionEvent delta. */
internal fun resolvedWorldDragDelta(previous: Vec2, current: Vec2): Vec2 =
    if (previous.x.isFinite() && previous.y.isFinite() && current.x.isFinite() && current.y.isFinite())
        Vec2(current.x - previous.x, current.y - previous.y)
    else Vec2(Double.NaN, Double.NaN)

internal fun shouldApplyWorldDragDelta(delta: Vec2, epsilonMeters: Double = 1e-9): Boolean =
    delta.x.isFinite() && delta.y.isFinite() && epsilonMeters.isFinite() && epsilonMeters >= 0.0 && hypot(delta.x, delta.y) > epsilonMeters

/** A canvas drag only clears wall construction when it was an actual MOVE gesture. */
internal fun shouldClearEndpointPreviewAfterWorldDrag(moveGestureActive: Boolean): Boolean = moveGestureActive

data class ViewportTransform(val zoom: Float, val panX: Float, val panY: Float)

/**
 * Applies a two-pointer transform. centroid is the current centroid and panDelta is
 * current-minus-previous centroid. Preserve the world point under the previous centroid
 * at the current centroid after zoom; do not add panDelta a second time.
 */
internal fun transformViewport(
    zoom: Float, panX: Float, panY: Float,
    centroidX: Float, centroidY: Float,
    panDeltaX: Float, panDeltaY: Float, zoomFactor: Float,
    viewportWidth: Float, viewportHeight: Float
): ViewportTransform {
    require(listOf(zoom, panX, panY, centroidX, centroidY, panDeltaX, panDeltaY, zoomFactor, viewportWidth, viewportHeight).all { it.isFinite() })
    require(zoom > 0f && zoomFactor > 0f && viewportWidth > 0f && viewportHeight > 0f)
    val nextZoom = (zoom * zoomFactor).coerceIn(12f, 240f)
    val previousCentroidX = centroidX - panDeltaX
    val previousCentroidY = centroidY - panDeltaY
    val worldX = (previousCentroidX - viewportWidth / 2f - panX) / zoom
    val worldY = (viewportHeight / 2f + panY - previousCentroidY) / zoom
    val nextPanX = centroidX - viewportWidth / 2f - worldX * nextZoom
    val nextPanY = centroidY - viewportHeight / 2f + worldY * nextZoom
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
