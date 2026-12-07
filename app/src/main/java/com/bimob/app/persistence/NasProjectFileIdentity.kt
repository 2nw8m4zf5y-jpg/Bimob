package com.bimob.app.persistence

import java.security.MessageDigest

/** Stable NAS storage identity; display names are never used as project keys. */
internal object NasProjectFileIdentity {
    fun fileName(projectId: String): String {
        require(projectId.isNotBlank()) { "projectId must not be blank." }
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(projectId.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        return "$digest.nas"
    }

    fun deterministicLegacyMigrationId(legacyName: String, legacyBytes: ByteArray): String {
        require(legacyName.isNotBlank()) { "Legacy project name must not be blank." }
        val fingerprint = MessageDigest.getInstance("SHA-256").digest(legacyBytes)
            .joinToString("") { "%02x".format(it) }
        val digest = MessageDigest.getInstance("SHA-256")
            .digest((legacyName + "|" + fingerprint).toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        return "legacy-" + digest.take(32)
    }

    fun indexKey(projectId: String): String {
        require(projectId.isNotBlank()) { "projectId must not be blank." }
        return "project::$projectId"
    }
}
