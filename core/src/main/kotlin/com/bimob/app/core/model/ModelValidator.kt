package com.bimob.app.core.model

import kotlin.math.abs
import kotlin.math.hypot

private const val PERSISTENT_JOIN_POINT_TOLERANCE_METERS = 1e-6

private fun pointOnFiniteAxis(point: Point2, axis: WallAxis): Boolean {
    val dx = axis.end.xMeters - axis.start.xMeters
    val dy = axis.end.yMeters - axis.start.yMeters
    val length = hypot(dx, dy)
    if (!point.xMeters.isFinite() || !point.yMeters.isFinite() || !length.isFinite() || length <= 0.0) return false
    val ux = dx / length
    val uy = dy / length
    val along = (point.xMeters - axis.start.xMeters) * ux + (point.yMeters - axis.start.yMeters) * uy
    if (!along.isFinite()) return false
    val t = (along / length).coerceIn(0.0, 1.0)
    val projectedX = axis.start.xMeters + t * dx
    val projectedY = axis.start.yMeters + t * dy
    return hypot(point.xMeters - projectedX, point.yMeters - projectedY) <= PERSISTENT_JOIN_POINT_TOLERANCE_METERS
}

enum class ValidationSeverity { ERROR, WARNING }

data class ValidationIssue(
    val code: String,
    val severity: ValidationSeverity,
    val message: String,
    val elementId: ModelId? = null
)

/**
 * Checks model invariants without mutating the project.
 * Validation is deterministic and safe to run before commands, geometry jobs, or persistence.
 */
object ModelValidator {
    private const val THICKNESS_TOLERANCE_METERS = 0.001

    fun validate(project: Project): List<ValidationIssue> {
        val issues = mutableListOf<ValidationIssue>()
        fun error(code: String, message: String, id: ModelId? = null) {
            issues += ValidationIssue(code, ValidationSeverity.ERROR, message, id)
        }
        fun warning(code: String, message: String, id: ModelId? = null) {
            issues += ValidationIssue(code, ValidationSeverity.WARNING, message, id)
        }

        if (project.schemaVersion < 1) error("project.schema_version", "Schema version must be at least 1.")
        val allIds = buildList {
            add(project.id); add(project.site.id)
            addAll(project.buildings.map { it.id })
            addAll(project.levels.map { it.id })
            addAll(project.elements.map { it.id })
            addAll(project.materials.map { it.id })
            addAll(project.types.map { it.id })
            addAll(project.joins.map { it.id })
        }
        if (allIds.any { it.value.isBlank() }) error("id.blank", "Model IDs must not be blank.")
        allIds.groupingBy { it }.eachCount().filterValues { it > 1 }.keys.forEach {
            error("id.duplicate", "Duplicate model ID: ${it.value}")
        }

        project.levels.forEach { level ->
            if (!level.elevationMeters.isFinite()) error("level.elevation.invalid", "Level elevation must be finite.", level.id)
            level.heightMeters?.let {
                if (!it.isFinite() || it <= 0.0) error("level.height.invalid", "Level height must be finite and positive.", level.id)
            }
        }
        project.materials.forEach { material ->
            material.densityKgPerCubicMeter?.let { if (!it.isFinite() || it <= 0.0) error("material.density.invalid", "Material density must be positive and finite.", material.id) }
            material.thermalConductivityWPerMeterKelvin?.let { if (!it.isFinite() || it < 0.0) error("material.conductivity.invalid", "Thermal conductivity must be finite and non-negative.", material.id) }
            material.costPerUnit?.let { if (!it.isFinite() || it < 0.0) error("material.cost.invalid", "Material cost must be finite and non-negative.", material.id) }
        }

        val levelIds = project.levels.map { it.id }.toSet()
        val typeById = project.types.associateBy { it.id }
        val materialIds = project.materials.map { it.id }.toSet()
        val elementIds = project.elements.map { it.id }.toSet()

        val wallsById = project.elements.filterIsInstance<WallElement>().associateBy { it.id }
        val wallIds = wallsById.keys
        val detachedKeys=mutableSetOf<Pair<ModelId,Boolean>>()
        project.detachedWallEndpoints.forEach { detached ->
            if(detached.wallId !in wallIds) error("wall.endpoint.detach.wall_missing","Detached endpoint references a missing wall.",detached.wallId)
            if(!detachedKeys.add(detached.wallId to detached.atEnd)) error("wall.endpoint.detach.duplicate","Detached endpoint marker must be unique.",detached.wallId)
        }

        project.joins.forEach { join ->
            if (join.wallA !in wallIds) error("wall.join.wall_a.missing", "Join references wall A that does not exist.", join.id)
            if (join.wallB !in wallIds) error("wall.join.wall_b.missing", "Join references wall B that does not exist.", join.id)
            if (join.wallA == join.wallB) error("wall.join.self", "A wall join must connect distinct walls.", join.id)
            val wallA = wallsById[join.wallA]
            val wallB = wallsById[join.wallB]
            if (wallA != null && wallB != null && wallA.levelId != wallB.levelId) {
                error("wall.join.level.mismatch", "Wall joins cannot connect walls on different levels.", join.id)
            }
            if (!join.point.xMeters.isFinite() || !join.point.yMeters.isFinite()) {
                error("wall.join.point.invalid", "Join point must be finite.", join.id)
            } else if (wallA != null && wallB != null &&
                (!pointOnFiniteAxis(join.point, wallA.axis) || !pointOnFiniteAxis(join.point, wallB.axis))) {
                error("wall.join.point.off_axis", "Persistent join point must lie on both finite wall axes.", join.id)
            }
        }

        project.elements.forEach { element ->
            if (element.levelId != null && element.levelId !in levelIds) {
                error("element.level.missing", "Element references a level that does not exist.", element.id)
            }
            element.typeId?.let { typeId ->
                val type = typeById[typeId]
                if (type == null) error("element.type.missing", "Element references a type that does not exist.", element.id)
                else if (type.category != element.category) warning("element.type.category_mismatch", "Element type category does not match element category.", element.id)
            }
            val duplicateParameters = element.parameters.groupingBy { it.definitionId }.eachCount().filterValues { it > 1 }
            if (duplicateParameters.isNotEmpty()) warning("parameter.duplicate", "Element has duplicate parameter values.", element.id)
            element.parameters.forEach { parameter ->
                if (parameter.value is ParameterValue.Reference && parameter.value.id !in elementIds) {
                    warning("parameter.reference.missing", "Parameter references an element that does not exist.", element.id)
                }
            }

            if (element is OpeningElement) {
                val o = element.opening
                val host = project.elements.filterIsInstance<WallElement>().firstOrNull { it.id == o.hostWallId }
                if (host == null) error("opening.host.missing", "Opening host wall does not exist.", o.id)
                if (!o.offsetAlongWall.isFinite() || o.offsetAlongWall < 0.0) error("opening.offset.invalid", "Opening offset must be finite and non-negative.", o.id)
                if (!o.width.isFinite() || o.width <= 0.0) error("opening.width.invalid", "Opening width must be finite and positive.", o.id)
                if (!o.height.isFinite() || o.height <= 0.0) error("opening.height.invalid", "Opening height must be finite and positive.", o.id)
                if (!o.sillHeight.isFinite() || o.sillHeight < 0.0) error("opening.sill.invalid", "Opening sill must be finite and non-negative.", o.id)
                if (host != null && o.offsetAlongWall + o.width > host.lengthMeters + 1e-9) error("opening.bounds.wall", "Opening extends beyond host wall.", o.id)
                if (host != null && o.sillHeight + o.height > host.heightMeters + 1e-9) error("opening.bounds.height", "Opening extends beyond host wall height.", o.id)
            }
            if (element is CatalogInstanceElement) {
                val c = element.instance
                if (project.elements.none { it is WallElement && it.id == c.hostWallId }) error("catalog.host.missing", "Catalog host wall does not exist.", c.id)
                if (!c.position.xMeters.isFinite() || !c.position.yMeters.isFinite() || !c.rotationRadians.isFinite()) error("catalog.transform.invalid", "Catalog transform must be finite.", c.id)
                listOf(c.targetWidth to c.bounds.width, c.targetDepth to c.bounds.depth, c.targetHeight to c.bounds.height).forEach { (target, b) ->
                    if (!b.min.isFinite() || !b.max.isFinite() || b.min <= 0.0 || b.max < b.min) error("catalog.bounds.invalid", "Catalog dimension bounds invalid.", c.id)
                    if (!target.isFinite() || target < b.min || target > b.max) error("catalog.dimension.invalid", "Target dimension outside bounds.", c.id)
                }
            }
            if (element is WallElement) {
                val axis = element.axis
                val coordinates = listOf(axis.start.xMeters, axis.start.yMeters, axis.end.xMeters, axis.end.yMeters)
                if (coordinates.any { !it.isFinite() }) error("wall.axis.invalid", "Wall axis coordinates must be finite.", wallId(element))
                if (!element.lengthMeters.isFinite() || element.lengthMeters <= 0.0) error("wall.axis.zero_length", "Wall axis must have a positive finite length.", element.id)
                if (!element.heightMeters.isFinite() || element.heightMeters <= 0.0) error("wall.height.invalid", "Wall height must be positive and finite.", element.id)
                if (!element.thicknessMeters.isFinite() || element.thicknessMeters <= 0.0) error("wall.thickness.invalid", "Wall thickness must be positive and finite.", element.id)
                if (!element.baseElevationMeters.isFinite()) error("wall.base.invalid", "Wall base elevation must be finite.", element.id)
                element.topElevationMeters?.let {
                    if (!it.isFinite() || it <= element.baseElevationMeters) error("wall.top.invalid", "Wall top must be finite and above its base.", element.id)
                    else if (abs((it - element.baseElevationMeters) - element.heightMeters) > THICKNESS_TOLERANCE_METERS) {
                        warning("wall.height.top_mismatch", "Explicit top elevation differs from base elevation plus wall height.", element.id)
                    }
                }
                element.layers.forEach { layer ->
                    if (!layer.thicknessMeters.isFinite() || layer.thicknessMeters <= 0.0) error("wall.layer.thickness.invalid", "Wall layer thickness must be positive and finite.", element.id)
                    if (layer.materialId != null && layer.materialId !in materialIds) error("wall.layer.material.missing", "Wall layer references a material that does not exist.", element.id)
                }
                if (element.layers.isNotEmpty() && element.layers.all { it.thicknessMeters.isFinite() && it.thicknessMeters > 0.0 }) {
                    val layerTotal = element.layers.sumOf { it.thicknessMeters }
                    if (abs(layerTotal - element.thicknessMeters) > THICKNESS_TOLERANCE_METERS) {
                        warning("wall.layers.total_mismatch", "Wall layer total differs from overall wall thickness.", element.id)
                    }
                }
            }
        }
        return issues
    }

    private fun wallId(wall: WallElement) = wall.id
}
