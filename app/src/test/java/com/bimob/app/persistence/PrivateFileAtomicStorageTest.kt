package com.bimob.app.persistence

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.fail
import org.junit.Test
import java.io.File
import java.nio.file.Files

class PrivateFileAtomicStorageTest {
    @Test
    fun atomicWriteReplacesExistingProjectAndReadsBackExactBytes() {
        val root = Files.createTempDirectory("nagaplas-atomic-storage").toFile()
        try {
            val storage = PrivateFileAtomicStorage(root)
            val path = "projects/example.nas"
            val first = """{"projectId":"p1","revision":1}""".toByteArray(Charsets.UTF_8)
            val replacement = """{"projectId":"p1","revision":2}""".toByteArray(Charsets.UTF_8)

            storage.writeAtomically(path, first)
            assertArrayEquals(first, storage.read(path))

            storage.writeAtomically(path, replacement)
            assertArrayEquals(replacement, storage.read(path))
            assertEquals(replacement.size.toLong(), File(root, path).length())
            assertFalse(
                File(root, "projects").listFiles().orEmpty().any {
                    it.name.startsWith("example.nas.tmp-")
                }
            )
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun atomicWriteRejectsPathTraversalWithoutChangingStoredProject() {
        val root = Files.createTempDirectory("nagaplas-atomic-storage").toFile()
        try {
            val storage = PrivateFileAtomicStorage(root)
            val original = "stable".toByteArray(Charsets.UTF_8)
            storage.writeAtomically("project.nas", original)

            val escapedName = "${root.name}-outside.nas"
            try {
                storage.writeAtomically("../$escapedName", "invalid".toByteArray(Charsets.UTF_8))
                fail("Path traversal must be rejected.")
            } catch (_: IllegalArgumentException) {
                // Expected: the storage adapter rejects paths outside its private root.
            }

            assertArrayEquals(original, storage.read("project.nas"))
            assertFalse(File(root.parentFile, escapedName).exists())
        } finally {
            root.deleteRecursively()
        }
    }
}
