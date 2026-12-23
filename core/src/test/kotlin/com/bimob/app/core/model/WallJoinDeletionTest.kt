package com.bimob.app.core.model

import org.junit.Assert.*
import org.junit.Test

class WallJoinDeletionTest {
    private fun wall(id: String, start: Point2, end: Point2) = WallElement(
        id = ModelId(id), axis = WallAxis(start, end),
        heightMeters = 2.7, thicknessMeters = 0.2
    )

    private data class Fixture(
        val project: Project,
        val wallA: WallElement,
        val wallB: WallElement,
        val wallC: WallElement,
        val wallD: WallElement,
        val joinAB: WallJoin,
        val joinBC: WallJoin,
        val joinCD: WallJoin
    )

    private fun fixture(): Fixture {
        // Every join point is exactly the selected endpoint on both incident walls.
        val a = wall("wall-a", Point2(0.0, 0.0), Point2(2.0, 0.0))
        val b = wall("wall-b", Point2(2.0, 0.0), Point2(2.0, 2.0))
        val c = wall("wall-c", Point2(2.0, 2.0), Point2(4.0, 2.0))
        val d = wall("wall-d", Point2(4.0, 2.0), Point2(6.0, 2.0))
        val ab = WallJoin(ModelId("join-ab"), a.id, true, b.id, false, Point2(2.0, 0.0))
        val bc = WallJoin(ModelId("join-bc"), b.id, true, c.id, false, Point2(2.0, 2.0))
        val cd = WallJoin(ModelId("join-cd"), c.id, true, d.id, false, Point2(4.0, 2.0))
        val project = Project(
            name = "WallJoin deletion",
            elements = listOf(a, b, c, d),
            joins = listOf(ab, bc, cd)
        )
        return Fixture(project, a, b, c, d, ab, bc, cd)
    }

    @Test fun deletingWallAsWallAOrWallBRemovesEveryIncidentJoinAndPreservesOthers() {
        val f = fixture()
        val bus = CommandBus(f.project)

        // wall-b is wallB in join-ab and wallA in join-bc.
        val result = bus.execute(DeleteWallCommand(f.wallB.id))
        assertTrue(result is CommandResult.Committed)
        val actual = bus.snapshot().project
        assertEquals(listOf(f.wallA, f.wallC, f.wallD), actual.elements)
        assertEquals(listOf(f.joinCD), actual.joins)
        assertTrue(actual.joins.none { it.wallA == f.wallB.id || it.wallB == f.wallB.id })
        assertEquals(1L, bus.snapshot().number)
    }

    @Test fun deletingWallWithOneIncidentJoinRemovesOnlyThatJoin() {
        val f = fixture()
        val bus = CommandBus(f.project)

        assertTrue(bus.execute(DeleteWallCommand(f.wallA.id)) is CommandResult.Committed)

        val actual = bus.snapshot().project
        assertEquals(listOf(f.wallB, f.wallC, f.wallD), actual.elements)
        assertEquals(listOf(f.joinBC, f.joinCD), actual.joins)
    }

    @Test fun undoRestoresExactProjectAndRedoReappliesExactDeletion() {
        val f = fixture()
        val bus = CommandBus(f.project)

        assertTrue(bus.execute(DeleteWallCommand(f.wallB.id)) is CommandResult.Committed)
        val expectedAfterDelete = f.project.copy(
            elements = listOf(f.wallA, f.wallC, f.wallD),
            joins = listOf(f.joinCD)
        )
        assertEquals(expectedAfterDelete, bus.snapshot().project)

        assertTrue(bus.undo() is CommandResult.Committed)
        assertEquals(f.project, bus.snapshot().project)

        assertTrue(bus.redo() is CommandResult.Committed)
        assertEquals(expectedAfterDelete, bus.snapshot().project)
    }

    @Test fun rejectedDeleteLeavesProjectAndHistoryUnchanged() {
        val f = fixture()
        val bus = CommandBus(f.project)
        val before = bus.snapshot()

        val result = bus.execute(DeleteWallCommand(ModelId("missing-wall")))

        assertTrue(result is CommandResult.Rejected)
        assertEquals(before.project, bus.snapshot().project)
        assertEquals(before.number, bus.snapshot().number)
        assertEquals(0, bus.undoDepth())
        assertEquals(0, bus.redoDepth())
    }
}
