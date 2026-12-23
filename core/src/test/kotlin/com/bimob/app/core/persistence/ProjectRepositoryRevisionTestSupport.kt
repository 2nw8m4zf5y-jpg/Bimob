package com.bimob.app.core.persistence

import com.bimob.app.core.model.ModelRevision
import java.security.MessageDigest

/** Test-only compatibility adapter for the retired Kotlin revision store. */
fun ProjectRepository.save(path: String, revision: ModelRevision): SaveResult {
    val caps = storage.capabilities
    require(caps.atomicReplace && caps.durableFileSync && caps.stagedReadbackVerification && caps.directorySync) {
        "Storage does not satisfy atomic revision-save durability requirements."
    }
    val bytes = ModelRevisionCodec.encode(revision)
    require(ModelRevisionCodec.decode(bytes) == revision) { "Revision round-trip mismatch." }
    storage.writeAtomically(path, bytes)
    val readBack = storage.read(path)
    require(readBack.contentEquals(bytes)) { "Revision read-back bytes mismatch." }
    require(ModelRevisionCodec.decode(readBack) == revision) { "Revision read-back model mismatch." }
    val digest = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
    return SaveResult(digest)
}

fun ProjectRepository.loadRevision(path: String): ModelRevision = ModelRevisionCodec.decode(storage.read(path))
fun ProjectRepository.revisionExists(path: String): Boolean = storage.exists(path)
