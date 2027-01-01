package com.bimob.app.persistence

import java.security.MessageDigest
import java.io.File
import java.io.IOException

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

    /** Deletes only the canonical NAS file derived from the stable project ID. */
    fun deleteProjectFile(root: File, projectId: String): Boolean {
        require(projectId.isNotBlank()) { "projectId must not be blank." }
        val canonicalRoot = root.canonicalFile
        val target = File(canonicalRoot, fileName(projectId))
        require(target.canonicalPath.startsWith(canonicalRoot.path + File.separator)) {
            "Project file resolves outside the project storage root."
        }
        if (!target.isFile) return false
        if (!target.delete() || target.exists()) {
            throw IOException("Unable to delete the project archive.")
        }
        return true
    }

    fun indexKey(projectId: String): String {
        require(projectId.isNotBlank()) { "projectId must not be blank." }
        return "project::$projectId"
    }
}
