package com.bimob.app.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelValidatorTest {
    @Test fun validSimpleWallHasNoIssues() {
        val level = Level(name = "Ground", elevationMeters = 0.0)
        val wall = WallElement(
            levelId = level.id,
            axis = WallAxis(Point2(0.0, 0.0), Point2(4.0, 0.0)),
            heightMeters = 2.7,
            thicknessMeters = 0.2
        )
        val issues = ModelValidator.validate(Project(name = "Test", levels = listOf(level), elements = listOf(wall)))
        assertTrue(issues.isEmpty())
    }

    @Test fun reportsInvalidWallDimensionsAndMissingLevel() {
        val wall = WallElement(
            levelId = ModelId("missing-level"),
            axis = WallAxis(Point2(0.0, 0.0), Point2(0.0, 0.0)),
            heightMeters = 0.0,
            thicknessMeters = -0.1
        )
        val codes = ModelValidator.validate(Project(name = "Test", elements = listOf(wall))).map { it.code }
        assertTrue(codes.contains("element.level.missing"))
        assertTrue(codes.contains("wall.axis.zero_length"))
        assertTrue(codes.contains("wall.height.invalid"))
        assertTrue(codes.contains("wall.thickness.invalid"))
    }

    @Test fun layerTotalMismatchIsWarning() {
        val wall = WallElement(
            axis = WallAxis(Point2(0.0, 0.0), Point2(3.0, 0.0)),
            heightMeters = 2.5,
            thicknessMeters = 0.2,
            layers = listOf(WallLayer(null, 0.1, WallLayerFunction.STRUCTURE))
        )
        val issues = ModelValidator.validate(Project(name = "Test", elements = listOf(wall)))
        val mismatch = issues.single { it.code == "wall.layers.total_mismatch" }
        assertEquals(ValidationSeverity.WARNING, mismatch.severity)
    }
    private fun interiorTProject(): Project {
        val level = Level(id = ModelId("level"), name = "Ground", elevationMeters = 0.0, heightMeters = 3.0)
        val host = WallElement(
            id = ModelId("host"), levelId = level.id,
            axis = WallAxis(Point2(0.0, 0.0), Point2(4.0, 0.0)),
            heightMeters = 2.7, thicknessMeters = 0.2
        )
        val branch = WallElement(
            id = ModelId("branch"), levelId = level.id,
            axis = WallAxis(Point2(2.0, 1.0), Point2(2.0, 0.0)),
            heightMeters = 2.7, thicknessMeters = 0.2
        )
        val join = WallJoin(ModelId("interior-join"), host.id, false, branch.id, true, Point2(2.0, 0.0))
        return Project(name = "Interior T", levels = listOf(level), elements = listOf(host, branch), joins = listOf(join))
    }

    @Test fun interiorTJoinRemainsValidPersistentTopology() {
        assertTrue(ModelValidator.validate(interiorTProject()).none { it.code.startsWith("wall.join.") })
    }

    @Test fun endpointMoveRejectsWhenInteriorJoinWouldLeaveHostAxis() {
        val project = interiorTProject()
        var rejected = false
        try {
            MoveWallEndpointMutation(ModelId("host"), true, Point2(0.0, 0.5)).apply(project)
        } catch (_: IllegalArgumentException) {
            rejected = true
        }
        assertTrue(rejected)
        assertEquals(Point2(0.0, 0.0), project.walls.single { it.id == ModelId("host") }.axis.start)
        assertEquals(Point2(2.0, 0.0), project.walls.single { it.id == ModelId("branch") }.axis.end)
        assertEquals(Point2(2.0, 0.0), project.joins.single().point)
    }

    @Test fun reportsInteriorJoinOffAxisAfterEndpointMove() {
        val project = interiorTProject()
        val host = project.elements.filterIsInstance<WallElement>().single { it.id == ModelId("host") }
        val movedHost = host.copy(axis = WallAxis(Point2(0.0, 0.5), Point2(4.0, 0.0)))
        val elements: List<BimElement> = project.elements.map { element ->
            if (element.id == host.id) movedHost else element
        }
        val candidate = project.copy(elements = elements)
        assertTrue(ModelValidator.validate(candidate).any { it.code == "wall.join.point.off_axis" })
    }

    @Test fun finiteAxisToleranceIsMeasuredInMetersForShortWall() {
        fun project(jointX: Double): Project {
            val level = Level(id = ModelId("level"), name = "Ground", elevationMeters = 0.0, heightMeters = 3.0)
            val host = WallElement(
                id = ModelId("host"), levelId = level.id,
                axis = WallAxis(Point2(0.0, 0.0), Point2(0.001, 0.0)),
                heightMeters = 2.7, thicknessMeters = 0.2
            )
            val branch = WallElement(
                id = ModelId("branch"), levelId = level.id,
                axis = WallAxis(Point2(jointX, 0.0), Point2(jointX, 1.0)),
                heightMeters = 2.7, thicknessMeters = 0.2
            )
            val join = WallJoin(ModelId("join"), host.id, false, branch.id, false, Point2(jointX, 0.0))
            return Project(name = "Short axis tolerance", levels = listOf(level), elements = listOf(host, branch), joins = listOf(join))
        }
        assertTrue(ModelValidator.validate(project(-0.5e-6)).none { it.code == "wall.join.point.off_axis" })
        assertTrue(ModelValidator.validate(project(-2.0e-6)).any { it.code == "wall.join.point.off_axis" })
    }

    @Test fun validEndpointJoinRemainsValid() {
        val level = Level(id = ModelId("level"), name = "Ground", elevationMeters = 0.0, heightMeters = 3.0)
        val host = WallElement(
            id = ModelId("host"), levelId = level.id,
            axis = WallAxis(Point2(0.0, 0.0), Point2(4.0, 0.0)),
            heightMeters = 2.7, thicknessMeters = 0.2
        )
        val branch = WallElement(
            id = ModelId("branch"), levelId = level.id,
            axis = WallAxis(Point2(4.0, 0.0), Point2(4.0, 1.0)),
            heightMeters = 2.7, thicknessMeters = 0.2
        )
        val join = WallJoin(ModelId("corner"), host.id, true, branch.id, false, Point2(4.0, 0.0))
        val project = Project(name = "Endpoint join", levels = listOf(level), elements = listOf(host, branch), joins = listOf(join))
        assertTrue(ModelValidator.validate(project).isEmpty())
    }
}
