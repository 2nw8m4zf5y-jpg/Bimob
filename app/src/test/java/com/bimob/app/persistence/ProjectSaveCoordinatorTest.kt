package com.bimob.app.persistence

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Test

class ProjectPersistenceCoordinatorTest {
    @Test
    fun concurrentSnapshotsCannotOverlapOrWriteOutOfOrder() = runBlocking {
        val coordinator = ProjectPersistenceCoordinator()
        val firstEntered = CompletableDeferred<Unit>()
        val releaseFirst = CompletableDeferred<Unit>()
        val writeOrder = mutableListOf<String>()

        val olderSave = async {
            coordinator.withExclusiveOperation {
                writeOrder += "older-start"
                firstEntered.complete(Unit)
                releaseFirst.await()
                writeOrder += "older-end"
            }
        }
        firstEntered.await()

        val newerSave = async {
            coordinator.withExclusiveOperation {
                writeOrder += "newer-save"
            }
        }
        yield()
        assertEquals(listOf("older-start"), writeOrder)

        releaseFirst.complete(Unit)
        olderSave.await()
        newerSave.await()
        assertEquals(listOf("older-start", "older-end", "newer-save"), writeOrder)
    }
}
