package com.bimob.app.persistence

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Serializes project archive replacements so an older asynchronous snapshot cannot win a write race. */
internal class ProjectSaveCoordinator {
    private val mutex = Mutex()

    suspend fun <T> withExclusiveSave(block: suspend () -> T): T = mutex.withLock {
        block()
    }
}
