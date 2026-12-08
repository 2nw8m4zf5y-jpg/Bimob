package com.bimob.app.core.model

import com.bimob.app.core.dependency.WallGeometry
import com.bimob.app.core.dependency.OpeningCut
import com.bimob.app.core.dependency.EntityProperty
import com.bimob.app.core.dependency.PropertyAspect

/** Typed wall mutations intended to be portable across Kotlin and the future native command ABI. */
data class AddWallCommand(val wall: WallElement) : ModelMutation {
    override val label = "Add wall"
    override fun apply(before: Project): Project {
        require(before.elements.none { it.id == wall.id }) { "Wall ID already exists: ${wall.id.value}" }
        return before.copy(elements = before.elements + wall)
    }
}

data class MoveWallCommand(val wallId: ModelId, val deltaX: Double, val deltaY: Double) : ModelMutation {
    override val label = "Move wall"
    override fun apply(before: Project): Project {
        require(deltaX.isFinite() && deltaY.isFinite())
        val wall = before.elements.filterIsInstance<WallElement>().firstOrNull { it.id == wallId }
            ?: error("Wall does not exist: ${wallId.value}")
        val translatedAxis = WallAxis(
            Point2(wall.axis.start.xMeters + deltaX, wall.axis.start.yMeters + deltaY),
            Point2(wall.axis.end.xMeters + deltaX, wall.axis.end.yMeters + deltaY)
        )
        // Whole-wall translation is a detach operation. Keep every neighboring axis
        // unchanged and remove only joins incident to this wall. Endpoint edits remain
        // the explicit propagation path through MoveWallEndpointMutation.
        return before.copy(
            elements = before.elements.map { if (it.id == wallId) wall.copy(axis = translatedAxis) else it },
            joins = before.joins.filterNot { it.wallA == wallId || it.wallB == wallId }
        )
    }
}

data class DeleteWallCommand(val wallId: ModelId) : ModelMutation {
    override val label = "Delete wall"
    override fun apply(before: Project): Project = cascade(before)
    override fun stage(before: Project, context: TransactionContext): Project {
        before.openings.filter { it.hostWallId == wallId }.forEach { context.removeDependencyNode(OpeningCut(it.id)) }
        before.catalogInstances.filter { it.hostWallId == wallId }.forEach { context.removeDependencyNode(EntityProperty(it.id, PropertyAspect.HOST)) }
        context.removeDependencyNode(WallGeometry(wallId))
        return cascade(before)
    }
    private fun cascade(before: Project): Project {
        require(before.elements.any { it is WallElement && it.id == wallId }) { "Wall does not exist: ${wallId.value}" }
        return before.copy(
            elements = before.elements.filterNot { e ->
                e.id == wallId || (e is OpeningElement && e.opening.hostWallId == wallId) ||
                    (e is CatalogInstanceElement && e.instance.hostWallId == wallId)
            },
            // Joins are project relations, not wall-owned child elements. Remove every
            // relation touching the deleted wall in the same candidate transaction.
            joins = before.joins.filterNot { it.wallA == wallId || it.wallB == wallId }
        )
    }
}

data class SetWallThicknessCommand(val wallId: ModelId, val thicknessMeters: Double) : ModelMutation {
    override val label = "Change wall thickness"
    override fun apply(before: Project): Project {
        require(thicknessMeters.isFinite() && thicknessMeters > 0.0)
        return before.copy(elements = before.elements.map { element ->
            if (element is WallElement && element.id == wallId) element.copy(thicknessMeters = thicknessMeters) else element
        })
    }
}
