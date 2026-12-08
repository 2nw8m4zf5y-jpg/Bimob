package com.bimob.app.persistence

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import java.nio.file.Files
import org.junit.Assert.assertTrue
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
}
