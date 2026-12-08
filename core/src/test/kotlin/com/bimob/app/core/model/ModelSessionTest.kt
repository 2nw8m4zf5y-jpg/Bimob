package com.bimob.app.core.model

import com.bimob.app.core.dependency.*
import org.junit.Assert.*
import org.junit.Test

class ModelSessionTest {
    private fun wall(id: String, x: Double = 0.0) = WallElement(
        id = ModelId(id), axis = WallAxis(Point2(x, 0.0), Point2(x + 2.0, 0.0)),
        heightMeters = 2.7, thicknessMeters = 0.2
    )
    private fun project() = Project(name = "Session", elements = listOf(wall("w1")))

    @Test fun gesturePreviewPublishesSnapshotsButCommitsSingleUndoEntry() {
        val session = ModelSession(project(), initiallySaved = true)
        val initial = session.snapshot()
        assertTrue(session.beginGesture("Move wall"))
        repeat(30) { n ->
            assertTrue(session.updateGesture { p ->
                p.copy(elements = p.elements.map { e -> if (e.id.value == "w1") (e as WallElement).copy(axis = WallAxis(Point2(n.toDouble(),0.0),Point2(n+2.0,0.0))) else e })
            })
        }
        assertTrue(session.snapshot().gestureActive)
        assertEquals(0L, session.snapshot().revisionNumber)
        assertEquals(29.0, session.snapshot().walls.single().startX, 0.0)
        val result = session.endGesture()
        assertTrue(result is CommandResult.Committed)
        assertEquals(1L, session.snapshot().revisionNumber)
        assertTrue(session.snapshot().canUndo)
        assertTrue(session.snapshot().hasUnsavedChanges)
        assertTrue(session.undo() is CommandResult.Committed)
        assertEquals(initial.walls, session.snapshot().walls)
        assertFalse(session.snapshot().hasUnsavedChanges)
        assertTrue(session.redo() is CommandResult.Committed)
        assertEquals(29.0, session.snapshot().walls.single().startX, 0.0)
    }

    @Test fun gesturePreviewFreezesCallerOwnedCollections() {
        val session=ModelSession(project())
        assertTrue(session.beginGesture())
        val mutableElements=mutableListOf(wall("preview"))
        assertTrue(session.updateGesture { it.copy(elements=mutableElements) })
        mutableElements.clear()
        assertEquals(1,session.snapshot().walls.size)
        assertEquals("preview",session.snapshot().walls.single().id)
        session.cancelGesture()
    }

    @Test fun gestureCancelRestoresRevisionAndDoesNotCreateHistory() {
        val session = ModelSession(project(), initiallySaved = true)
        assertTrue(session.beginGesture("Draw wall"))
        session.updateGesture { it.copy(elements = it.elements + wall("w2")) }
        assertEquals(2, session.snapshot().walls.size)
        assertTrue(session.cancelGesture())
        assertEquals(1, session.snapshot().walls.size)
        assertEquals(0L, session.snapshot().revisionNumber)
        assertFalse(session.snapshot().canUndo)
        assertFalse(session.snapshot().hasUnsavedChanges)
    }

    @Test fun initializationProjectMigrationRunsThroughCommandBus() {
        val legacy = Project(name="Legacy",elements=listOf(wall("legacy-1")))
        val session = ModelSession(Project(name="Legacy"))
        val result = session.execute(ReplaceProjectMutation("Migrate legacy sketch",legacy))
        assertTrue(result is CommandResult.Committed)
        assertEquals(1,session.snapshot().walls.size)
        assertEquals(1L,session.snapshot().revisionNumber)
        assertTrue(session.snapshot().canUndo)
    }

    @Test fun engineBudgetFailureIsPublishedAndRollsBack() {
        val source = EntityProperty(ModelId("src"), PropertyAspect.PARAMETERS)
        val targets = (0..2).map { EntityProperty(ModelId("dst$it"), PropertyAspect.PARAMETERS) }
        val bus = CommandBus(project(), engineLimits = EngineLimits(maxGraphNodes = 3, maxGraphEdges = 2))
        val session = ModelSession(project(), commandBus = bus)
        val mutation = object : ModelMutation {
            override val label = "Exceed edge budget"
            override fun apply(before: Project) = before.copy(name = "candidate")
            override fun stage(before: Project, context: TransactionContext): Project {
                context.admitDependencies(targets.map { DependencyEdge(source, it) })
                return before.copy(name = "candidate")
            }
        }
        val result = session.execute(mutation) as CommandResult.Rejected
        assertEquals(CommandFailureCode.ENGINE_LIMIT_EXCEEDED, result.code)
        assertEquals(0L, session.snapshot().revisionNumber)
        assertEquals("Session", session.snapshot().projectName)
        assertEquals(1, session.snapshot().walls.size)
        assertEquals(CommandFailureCode.ENGINE_LIMIT_EXCEEDED, session.snapshot().diagnostic?.code)
    }

    @Test fun sessionSerializesUndoAgainstGestureByCancellingPreviewFirst() {
        val session = ModelSession(project(), initiallySaved = true)
        session.execute(ReplaceProjectMutation("Rename", project().copy(name = "Renamed")))
        assertTrue(session.beginGesture())
        session.updateGesture { it.copy(name = "Preview") }
        session.undo()
        assertFalse(session.snapshot().gestureActive)
        assertEquals("Session", session.snapshot().projectName)
    }
    @Test fun canvasScalarGestureApiCoalescesDrawAndMoveCommands() {
        val session = ModelSession.newProject("Canvas")
        assertTrue(session.beginGesture("Draw wall"))
        repeat(30) { frame -> assertTrue(session.previewDrawWall("wall", 0.0, 0.0, frame + 1.0, 0.0)) }
        assertEquals(30.0, session.snapshot().walls.single().endX, 0.0)
        assertTrue(session.endGesture() is CommandResult.Committed)
        assertEquals(1L, session.snapshot().revisionNumber)
        assertTrue(session.undo() is CommandResult.Committed)
        assertTrue(session.snapshot().walls.isEmpty())

        session.addWall("wall", 0.0, 0.0, 3.0, 0.0)
        assertTrue(session.beginGesture("Move wall"))
        repeat(10) { frame -> assertTrue(session.previewMoveWall("wall", frame.toDouble(), 2.0)) }
        val preview = session.snapshot().walls.single()
        assertEquals(9.0, preview.startX, 0.0); assertEquals(2.0, preview.startY, 0.0)
        assertEquals(12.0, preview.endX, 0.0); assertEquals(2.0, preview.endY, 0.0)
        assertTrue(session.endGesture() is CommandResult.Committed)
        assertEquals(preview, session.snapshot().walls.single())
        assertEquals(9.0, session.snapshot().walls.single().startX, 0.0)
        assertTrue(session.undo() is CommandResult.Committed)
        assertEquals(0.0, session.snapshot().walls.single().startX, 0.0)
    }

    @Test fun seededRotatedRoomExplicitDetachPreservesUnselectedCanonicalAxes() {
        val random = kotlin.random.Random(0x1228)
        repeat(200) { case ->
            try {
                val width = 2.0 + random.nextDouble() * 8.0
                val depth = 2.0 + random.nextDouble() * 8.0
                val angle = random.nextDouble() * 2.0 * Math.PI
                val cos = kotlin.math.cos(angle); val sin = kotlin.math.sin(angle)
                val tx = random.nextDouble() * 20.0 - 10.0
                val ty = random.nextDouble() * 20.0 - 10.0
                val local = listOf(
                    0.0 to 0.0, width to 0.0, width to depth, 0.0 to depth
                )
                val points = local.map { (x, y) ->
                    Point2(tx + cos * x - sin * y, ty + sin * x + cos * y)
                }
                val thickness = 0.1 + random.nextDouble() * 0.4
                val walls = (0 until 4).map { index ->
                    val next = (index + 1) % 4
                    WallElement(
                        id = ModelId("w$index"),
                        axis = WallAxis(points[index], points[next]),
                        heightMeters = 2.7,
                        thicknessMeters = thickness
                    )
                }
                val joins = (0 until 4).map { index ->
                    val next = (index + 1) % 4
                    WallJoin(ModelId("j$index"), ModelId("w$index"), true,
                        ModelId("w$next"), false, points[next])
                }
                val before = Project(name = "Rotated room $case", elements = walls, joins = joins)
                val selected = random.nextInt(4)
                val dx = random.nextDouble() * 6.0 - 3.0
                val dy = random.nextDouble() * 6.0 - 3.0
                val detached = DetachWallCommand(ModelId("w$selected")).apply(before)
                val after = MoveWallCommand(ModelId("w$selected"), dx, dy).apply(detached)
                val moved = after.elements.filterIsInstance<WallElement>().associateBy { it.id }
                val original = walls.associateBy { it.id }
                for (index in 0 until 4) {
                    val id = ModelId("w$index")
                    val actual = moved.getValue(id)
                    val expected = original.getValue(id)
                    if (index == selected) {
                        assertEquals(expected.axis.lengthMeters, actual.axis.lengthMeters, 1e-9)
                        assertEquals(expected.axis.start.xMeters + dx, actual.axis.start.xMeters, 1e-9)
                        assertEquals(expected.axis.start.yMeters + dy, actual.axis.start.yMeters, 1e-9)
                        assertEquals(expected.axis.end.xMeters + dx, actual.axis.end.xMeters, 1e-9)
                        assertEquals(expected.axis.end.yMeters + dy, actual.axis.end.yMeters, 1e-9)
                    } else {
                        assertEquals(expected, actual)
                    }
                    assertEquals(expected.thicknessMeters, actual.thicknessMeters, 0.0)
                }
                assertEquals(2, after.joins.size)
                assertEquals(2,after.detachedWallEndpoints.size)
                assertTrue(after.joins.none { it.wallA == ModelId("w$selected") || it.wallB == ModelId("w$selected") })
            } catch (failure: AssertionError) {
                throw AssertionError("seed=0x1228 case=$case", failure)
            }
        }
    }

    @Test fun concurrentCommandsAreSerializedAndRevisionsRemainMonotonic() {
        val session = ModelSession(project(), initiallySaved = true)
        val pool = java.util.concurrent.Executors.newFixedThreadPool(4)
        try {
            val tasks = (0 until 40).map { index ->
                java.util.concurrent.Callable {
                    session.execute(ReplaceProjectMutation("rename-$index", project().copy(name = "P$index")))
                }
            }
            val results = pool.invokeAll(tasks).map { it.get() }
            assertTrue(results.all { it is CommandResult.Committed })
            assertEquals(40L, session.snapshot().revisionNumber)
            assertTrue(session.snapshot().canUndo)
        } finally { pool.shutdownNow() }
    }



    @Test fun deleteWallPublishesOnlyUiSafeCanvasSnapshot() {
        val session = ModelSession.importedProject(project())
        assertEquals(listOf("w1"), session.snapshot().walls.map { it.id })
        assertTrue(session.deleteWall("w1") is CommandResult.Committed)
        assertTrue(session.snapshot().walls.isEmpty())
        assertEquals(1L, session.snapshot().revisionNumber)
    }

}