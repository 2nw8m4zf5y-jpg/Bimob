package com.bimob.app.core.persistence

import com.bimob.app.core.dependency.*
import com.bimob.app.core.model.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class ProjectRepositoryRevisionTest {
    @Test fun projectRepositoryRejectsStorageWithoutDirectorySyncCapability() {
        val root=File(System.getProperty("java.io.tmpdir"),"bimob-no-dir-sync-"+System.nanoTime())
        val real=JvmAtomicStorage(root)
        val incomplete=object:AtomicStorage {
            override val capabilities=real.capabilities.copy(directorySync=false)
            override fun read(path:String)=real.read(path)
            override fun writeAtomically(path:String,bytes:ByteArray)=real.writeAtomically(path,bytes)
            override fun appendDurably(path:String,bytes:ByteArray)=real.appendDurably(path,bytes)
            override fun exists(path:String)=real.exists(path)
            override fun delete(path:String)=real.delete(path)
        }
        val project=Project(id=ModelId("no-dir-sync-project"),name="HOUSE",levels=listOf(Level(id=ModelId("no-dir-sync-level"),name="Level 1",elevationMeters=0.0,heightMeters=3.0)))
        try {
            ProjectRepository(incomplete).save("project.nas",project)
            fail("Project save must reject storage without directory fsync.")
        } catch(e:IllegalArgumentException) {
            assertTrue(e.message!!.contains("directory sync"))
        }
        assertFalse(real.exists("project.nas"))
        root.deleteRecursively()
    }

    @Test fun nasArchiveRoundTripsNativeCanonicalProjectSnapshot() {
        val root=File(System.getProperty("java.io.tmpdir"),"bimob-nas-native-snapshot-"+System.nanoTime())
        val repo=ProjectRepository(JvmAtomicStorage(root))
        val snapshot="""{"buildings":[],"elements":[],"joins":[],"levels":[{"elevationMeters":0,"heightMeters":3,"id":"nas-level-native","name":"Level 1"}],"materials":[],"name":"HOUSE NATIVE","projectId":"nas-native-project","schemaVersion":1,"site":{"id":"nas-site-native","name":"Site"},"types":[]}"""
        val project=CanonicalProjectJson.decode(snapshot.toByteArray(Charsets.UTF_8))
        val path=sha(project.id.value.toByteArray(Charsets.UTF_8))+".nas"
        repo.save(path,project)
        assertEquals(project,repo.load(path))
        assertEquals(project.id.value,repo.load(path).id.value)
        root.deleteRecursively()
    }

    @Test fun nasArchiveRepositoryUsesStableProjectIdsAndAllowsDuplicateNames() {
        val root=File(System.getProperty("java.io.tmpdir"),"bimob-nas-repository-"+System.nanoTime())
        val repo=ProjectRepository(JvmAtomicStorage(root))
        val first=Project(id=ModelId("nas-project-a"),name="HOUSE",levels=listOf(Level(id=ModelId("nas-level-a"),name="Level 1",elevationMeters=0.0,heightMeters=3.0)))
        val second=Project(id=ModelId("nas-project-b"),name="HOUSE",levels=listOf(Level(id=ModelId("nas-level-b"),name="Level 1",elevationMeters=0.0,heightMeters=3.0)))
        val firstPath=sha(first.id.value.toByteArray(Charsets.UTF_8))+".nas"
        val secondPath=sha(second.id.value.toByteArray(Charsets.UTF_8))+".nas"
        repo.save(firstPath,first);repo.save(secondPath,second)
        assertEquals(first,repo.load(firstPath));assertEquals(second,repo.load(secondPath))
        val renamed=first.copy(name="HOUSE RENAMED")
        repo.save(firstPath,renamed)
        assertEquals(renamed,repo.load(firstPath));assertEquals(second,repo.load(secondPath))
        root.deleteRecursively()
    }

    @Test fun nasArchiveRepositoryRejectsCorruptArchiveWithoutReturningPartialProject() {
        val root=File(System.getProperty("java.io.tmpdir"),"bimob-nas-corrupt-"+System.nanoTime())
        val storage=JvmAtomicStorage(root);val repo=ProjectRepository(storage)
        val project=Project(id=ModelId("nas-corrupt"),name="HOUSE",levels=listOf(Level(id=ModelId("nas-level-corrupt"),name="Level 1",elevationMeters=0.0,heightMeters=3.0)))
        val path=sha(project.id.value.toByteArray(Charsets.UTF_8))+".nas"
        repo.save(path,project);storage.writeAtomically(path,byteArrayOf(0x50,0x4b,0x03,0x04))
        try { repo.load(path);fail("Corrupt NAS archive must be rejected.") }
        catch(e:PersistenceException){assertTrue(e.message!!.isNotBlank())}
        root.deleteRecursively()
    }

    @Test fun atomicRepositoryRoundTripsRevisionSnapshot() {
        val root=File(System.getProperty("java.io.tmpdir"),"bimob-revision-test-"+System.nanoTime())
        val repo=ProjectRepository(JvmAtomicStorage(root))
        val key=EntityProperty(ModelId("entity"),PropertyAspect.HEIGHT)
        val graph=DependencyGraph.empty().withNode(key)
        val revision=ModelRevision(7,Project(id=ModelId("pid"),name="Saved"),graph,mapOf(key to DerivedValue.NumberValue(4.25)))
        val saved=repo.save("project/revision.bin",revision)
        assertTrue(saved.digest.isNotBlank())
        assertEquals(revision,repo.loadRevision("project/revision.bin"))
        root.deleteRecursively()
    }

    @Test fun legacySketchMigrationIsDeterministicAndValidated() {
        val json="""{"name":"Old","walls":[{"x1":0,"y1":0,"x2":3,"y2":0,"thickness":0.2}]}"""
        val first=LegacySketchMigrator.migrateJson(json)
        val second=LegacySketchMigrator.migrateJson(json)
        assertEquals(first,second)
        assertEquals("legacy-wall-0",first.elements.single().id.value)
        assertTrue(ModelValidator.validate(first).none { it.severity==ValidationSeverity.ERROR })
    }

    @Test fun legacySketchRejectsDegenerateWall() {
        val json="""{"name":"Old","walls":[{"x1":0,"y1":0,"x2":0,"y2":0}]}"""
        try { LegacySketchMigrator.migrateJson(json); fail("expected validation rejection") }
        catch (e: IllegalArgumentException) { assertTrue(e.message!!.contains("zero length")) }
    }
    @Test fun projectWallsAreDerivedFromLegacyElementsAcrossCopies() {
        val empty = Project(name = "Wall projection")
        val wall = WallElement(
            id = ModelId("wall-projection"),
            axis = WallAxis(Point2(0.0, 0.0), Point2(3.0, 0.0)),
            heightMeters = 2.7,
            thicknessMeters = 0.2
        )
        val withWall = empty.copy(elements = listOf(wall))
        assertEquals(1, withWall.walls.size)
        assertEquals(wall.id, withWall.walls.single().id)
        assertEquals(0, withWall.copy(elements = emptyList()).walls.size)
    }

    @Test fun sessionSavePersistsOneRevisionAndTracksSavedContent() {
        val root = File(System.getProperty("java.io.tmpdir"), "bimob-session-save-" + System.nanoTime())
        val repository = ProjectRepository(JvmAtomicStorage(root))
        val session = ModelSession.newProject("Save test")
        assertTrue(session.snapshot().hasUnsavedChanges)
        session.addWall("wall-1", 0.0, 0.0, 4.0, 0.0)
        session.save(repository, "projects/save.revision")
        assertFalse(session.snapshot().hasUnsavedChanges)
        assertEquals(1, repository.loadRevision("projects/save.revision").project.elements.size)
        session.moveWall("wall-1", 1.0, 0.0)
        assertTrue(session.snapshot().hasUnsavedChanges)
        session.undo()
        assertFalse(session.snapshot().hasUnsavedChanges)
        root.deleteRecursively()
    }
}
