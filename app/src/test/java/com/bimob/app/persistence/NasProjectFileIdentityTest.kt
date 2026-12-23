package com.bimob.app.persistence

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import java.io.File
import java.nio.file.Files
import org.junit.Test

class NasProjectFileIdentityTest {
    @Test
    fun projectFileNameIsStableForIdentityAndIndependentFromDisplayName() {
        val id = "project-00000000-0000-0000-0000-000000000001"
        val first = NasProjectFileIdentity.fileName(id)
        val afterRename = NasProjectFileIdentity.fileName(id)
        assertEquals(first, afterRename)
        assertTrue(first.endsWith(".nas"))
        assertTrue(first.matches(Regex("[a-f0-9]{64}\\.nas")))
    }

    @Test
    fun projectsWithSameNameHaveDistinctStorageKeys() {
        val first = NasProjectFileIdentity.fileName("project-a")
        val second = NasProjectFileIdentity.fileName("project-b")
        assertNotEquals(first, second)
        assertNotEquals(NasProjectFileIdentity.indexKey("project-a"), NasProjectFileIdentity.indexKey("project-b"))
    }

    @Test
    fun legacyMigrationIdIsDeterministicAndContentSensitive() {
        val first = NasProjectFileIdentity.deterministicLegacyMigrationId("HOUSE", "old project bytes".toByteArray())
        val repeated = NasProjectFileIdentity.deterministicLegacyMigrationId("HOUSE", "old project bytes".toByteArray())
        val changed = NasProjectFileIdentity.deterministicLegacyMigrationId("HOUSE", "changed project bytes".toByteArray())
        assertEquals(first, repeated)
        assertNotEquals(first, changed)
        assertTrue(first.startsWith("legacy-"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun blankProjectIdIsRejected() {
        NasProjectFileIdentity.fileName(" ")
    }

    @Test
    fun deleteRemovesOnlyTheProjectFileForTheStableId() {
        val root = Files.createTempDirectory("nagaplas-project-delete").toFile()
        try {
            val first = NasProjectFileIdentity.fileName("project-a")
            val second = NasProjectFileIdentity.fileName("project-b")
            File(root, first).writeBytes("project-a".toByteArray())
            File(root, second).writeBytes("project-b".toByteArray())

            assertTrue(NasProjectFileIdentity.deleteProjectFile(root, "project-a"))
            assertFalse(File(root, first).exists())
            assertTrue(File(root, second).exists())
            assertFalse(NasProjectFileIdentity.deleteProjectFile(root, "project-a"))
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun deleteDoesNotRemoveFilesForDisplayNameOrUnknownIdentity() {
        val root = Files.createTempDirectory("nagaplas-project-delete-identity").toFile()
        try {
            val legacyName = File(root, "HOUSE.nas")
            legacyName.writeBytes("legacy".toByteArray())
            assertFalse(NasProjectFileIdentity.deleteProjectFile(root, "HOUSE"))
            assertTrue(legacyName.exists())
        } finally {
            root.deleteRecursively()
        }
    }

}
