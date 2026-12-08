package com.bimob.app.persistence

import kotlinx.coroutines.sync.Mutex

/** Serializes save/load/delete operations on project archives to prevent stale writes and file resurrection. */
internal class ProjectPersistenceCoordinator {
    private val mutex = Mutex()

    suspend fun <T> withExclusiveOperation(block: suspend () -> T): T {
        mutex.lock()
        try {
            return block()
        } finally {
            mutex.unlock()
        }
    }
}
