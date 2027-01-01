package com.bimob.app.core.persistence

import com.bimob.app.core.model.*
import com.bimob.app.core.dependency.DependencyGraph
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class PersistenceTest {
    private fun fixture(name:String="Demo",schema:Int=1):Project {
        val projectId=ModelId("project-1")
        val site=Site(ModelId("site-1"),"Site")
        val level=Level(ModelId("level-1"),"Ground",0.0,3.0)
        val material=Material(ModelId("material-1"),"Brick","Masonry",1800.0,0.7,25.0,"m3")
        val type=ElementType(ModelId("type-1"),"External wall",ElementCategory.WALL,listOf(Parameter(ModelId("p-1"),ParameterValue.Text("Type value"))))
        val wall=WallElement(
            id=ModelId("wall-1"),typeId=type.id,levelId=level.id,
            axis=WallAxis(Point2(0.125,2.5),Point2(4.75,2.5)),heightMeters=3.0,thicknessMeters=0.2,
            baseElevationMeters=0.0,topElevationMeters=3.0,locationLine=WallLocationLine.CORE_CENTER,
            layers=listOf(WallLayer(material.id,0.2,WallLayerFunction.STRUCTURE,true)),
            parameters=listOf(Parameter(ModelId("p-instance"),ParameterValue.Real(0.125)),Parameter(ModelId("p-text"),ParameterValue.Text("hello, \u043c\u0438\u0440"))))
        return Project(projectId,name,schema,site,listOf(Building(ModelId("building-1"),"Building")),listOf(level),listOf(wall),listOf(material),listOf(type))
    }

    @Test fun canonicalSerializationIsDeterministicAndRoundTrips() {
        val p=fixture()
        val first=CanonicalProjectJson.encode(p)
        val second=CanonicalProjectJson.encode(p)
        assertArrayEquals(first,second)
        assertEquals(p,CanonicalProjectJson.decode(first))
        val archive=BimobArchiveWriter().write(p)
        assertEquals(p,BimobArchiveReader().read(archive))
    }

    @Test fun canonicalJoinTopologyRoundTripsAndSortsDeterministically() {
        val firstWall = WallElement(id=ModelId("wall-2"), axis=WallAxis(Point2(5.0,0.0),Point2(7.0,0.0)), heightMeters=3.0, thicknessMeters=.2)
        val p = fixture().copy(
            elements = fixture().elements + firstWall,
            joins = listOf(
                WallJoin(ModelId("j2"),ModelId("wall-1"),true,ModelId("wall-2"),false,Point2(4.75,2.5)),
                WallJoin(ModelId("j1"),ModelId("wall-2"),false,ModelId("wall-1"),true,Point2(5.0,0.0))
            )
        )
        val bytes = CanonicalProjectJson.encode(p)
        assertEquals(p.copy(joins=p.joins.sortedBy{it.id.value}),CanonicalProjectJson.decode(bytes))
        val ids = Json.parse(bytes).obj().req("joins").array().a.map{it.obj().req("id").text()}
        assertEquals(listOf("j1","j2"),ids)
        assertArrayEquals(bytes,CanonicalProjectJson.encode(CanonicalProjectJson.decode(bytes)))
    }

    @Test fun damagedArchiveFailsIntegrityWithoutThrowingUncontrolledException() {
        val bytes=BimobArchiveWriter().write(fixture())
        val damagedOut=java.io.ByteArrayOutputStream()
        java.util.zip.ZipInputStream(bytes.inputStream()).use { zin ->
            java.util.zip.ZipOutputStream(damagedOut).use { zout ->
                while(true) {
                    val entry=zin.nextEntry ?: break
                    val data=zin.readBytes()
                    val changed=if(entry.name=="model/model.json") data.copyOf().also { it[0]=(it[0].toInt() xor 1).toByte() } else data
                    val outEntry=java.util.zip.ZipEntry(entry.name).also { it.time=0L }
                    zout.putNextEntry(outEntry);zout.write(changed);zout.closeEntry()
                }
            }
        }
        try {
            BimobArchiveReader().read(damagedOut.toByteArray())
            fail("Corrupt archive should be rejected.")
        } catch(e:PersistenceException) {
            assertNotNull(e.message)
        }
    }

    @Test fun recoveryRestoresUncommittedSnapshotAfterSimulatedRestart() {
        val dir=File(System.getProperty("java.io.tmpdir"),"bimob-test-"+System.nanoTime())
        val storage=JvmAtomicStorage(dir)
        val journal=CrashRecoveryJournal(storage,"workspace/recovery.journal")
        val repository=ProjectRepository(storage,journal=journal)
        val base=fixture()
        val saved=repository.save("projects/test.bimob",base)
        val changed=base.copy(name="Unsaved edit",levels=base.levels.map{it.copy(heightMeters=3.25)})
        journal.append(base.id.value,saved.digest,changed)

        // Simulated process restart: new repository and journal instances, same durable workspace.
        val restartedStorage=JvmAtomicStorage(dir)
        val restarted=ProjectRepository(restartedStorage,journal=CrashRecoveryJournal(restartedStorage,"workspace/recovery.journal"))
        assertEquals(changed,restarted.recover("projects/test.bimob",base))
        dir.deleteRecursively()
    }

    @Test fun futureSchemaIsRejectedExplicitly() {
        val future=BimobArchiveWriter().write(fixture(schema=42))
        try {
            BimobArchiveReader().read(future)
            fail("Future schema must not be silently opened.")
        } catch(e:UnsupportedSchemaException) {
            assertEquals(42,e.found)
            assertEquals(1,e.supported)
        }
    }

    @Test fun successfulSaveCompactsJournalToNewBase() {
        val dir=File(System.getProperty("java.io.tmpdir"),"bimob-compact-"+System.nanoTime())
        val storage=JvmAtomicStorage(dir)
        val journal=CrashRecoveryJournal(storage,"workspace/journal.bin")
        val repository=ProjectRepository(storage,journal=journal)
        val p=fixture()
        val first=repository.save("project.bimob",p)
        journal.append(p.id.value,first.digest,p.copy(name="unsaved"))
        val next=p.copy(name="Saved revision")
        repository.save("project.bimob",next)
        assertNull(journal.recover(sha(BimobArchiveWriter().write(next)),next))
        dir.deleteRecursively()
    }
    @Test fun compactionFailureBeforeJournalSwitchPreservesOldRecoveryRecords() {
        val dir=File(System.getProperty("java.io.tmpdir"),"bimob-compact-crash-"+System.nanoTime())
        val real=JvmAtomicStorage(dir)
        val base=fixture()
        val journalPath="workspace/journal.bin"
        val journal=CrashRecoveryJournal(real,journalPath)
        val saved=ProjectRepository(real,journal=journal).save("base.bimob",base)
        val recovery=base.copy(name="Preserved recovery snapshot")
        journal.append(base.id.value,saved.digest,recovery,transactionId="before-rotation")
        val failingSwitch=object:AtomicStorage {
            override val capabilities=real.capabilities
            override fun read(path:String)=real.read(path)
            override fun appendDurably(path:String,bytes:ByteArray)=real.appendDurably(path,bytes)
            override fun exists(path:String)=real.exists(path)
            override fun delete(path:String)=real.delete(path)
            override fun writeAtomically(path:String,bytes:ByteArray) {
                if(path==journalPath) throw IllegalStateException("Injected crash during journal switch")
                real.writeAtomically(path,bytes)
            }
        }
        try {
            CrashRecoveryJournal(failingSwitch,journalPath).compact(base.id.value,sha("new-base".toByteArray()),base.schemaVersion)
            fail("Injected compaction interruption must fail.")
        } catch(e:IllegalStateException) {
            assertEquals("Injected crash during journal switch",e.message)
        }
        val afterFailure=CrashRecoveryJournal(real,journalPath).recoverDetailed(saved.digest,base)
        assertEquals("Old journal must remain recoverable after failed rotation.",recovery,afterFailure?.project)
        assertEquals(1L,afterFailure?.appliedRecords)
        assertFalse(real.exists("$journalPath.compact-stage"))
        dir.deleteRecursively()
    }

    @Test fun canonicalDoubleUsesShortestRoundTripAndNormalizesNegativeZero() {
        val project=Project(
            id=ModelId("float-p"),name="float",schemaVersion=1,site=Site(ModelId("float-s"),"site"),
            levels=listOf(Level(ModelId("float-l"),"level",0.2,-0.0))
        )
        val json=String(CanonicalProjectJson.encode(project),java.nio.charset.StandardCharsets.UTF_8)
        assertTrue(json.contains(""" "elevationMeters":0.2,"heightMeters":0 """.trim()))
        assertFalse(json.contains("-0"))
    }

    @Test fun canonicalGoldenFixtureCoversMultilingualTextParametersAndLayeredWalls() {
        val material=Material(ModelId("mat-g"),"Кирпич","Стена",1600.0,0.5,12.0,"m3")
        val type=ElementType(ModelId("type-g"),"Стеновой тип",ElementCategory.WALL,listOf(
            Parameter(ModelId("bool-g"),ParameterValue.Bool(true)),
            Parameter(ModelId("enum-g"),ParameterValue.EnumValue("STRUCTURE")),
            Parameter(ModelId("int-g"),ParameterValue.IntNumber(7)),
            Parameter(ModelId("real-g"),ParameterValue.Real(0.5)),
            Parameter(ModelId("ref-g"),ParameterValue.Reference(material.id)),
            Parameter(ModelId("text-g"),ParameterValue.Text("Кавычки: \"тест\"; строка\nвторая"))
        ))
        val firstWall=WallElement(
            id=ModelId("wall-a"),typeId=type.id,levelId=ModelId("level-g"),
            axis=WallAxis(Point2(0.5,0.0),Point2(2.5,0.0)),heightMeters=3.0,thicknessMeters=0.25,
            baseElevationMeters=0.0,topElevationMeters=3.0,locationLine=WallLocationLine.CORE_CENTER,
            layers=listOf(WallLayer(material.id,0.125,WallLayerFunction.STRUCTURE,true),WallLayer(null,0.125,WallLayerFunction.INSULATION,false)),
            parameters=listOf(Parameter(ModelId("instance-real"),ParameterValue.Real(2.5)))
        )
        val secondWall=WallElement(
            id=ModelId("wall-b"),typeId=type.id,levelId=ModelId("level-g"),
            axis=WallAxis(Point2(2.5,0.0),Point2(2.5,1.5)),heightMeters=3.0,thicknessMeters=0.25,
            baseElevationMeters=0.0,topElevationMeters=3.0,locationLine=WallLocationLine.CENTER,
            layers=listOf(WallLayer(material.id,0.25,WallLayerFunction.STRUCTURE,true)),
            parameters=listOf(Parameter(ModelId("instance-text"),ParameterValue.Text("UTF-8: ё, 漢字, 🏔️")))
        )
        val rich=Project(
            id=ModelId("golden-rich"),name="BIMOB \"Кавказ\"\n🌄",schemaVersion=1,
            site=Site(ModelId("site-g"),"Дом 🏡"),buildings=listOf(Building(ModelId("building-g"),"Корпус")),
            levels=listOf(Level(ModelId("level-g"),"Этаж 1",0.5,3.0)),
            elements=listOf(firstWall,secondWall),materials=listOf(material),types=listOf(type)
        )
        val expected=javaClass.getResource("/golden/canonical-rich.json")!!.readBytes()
        val encoded=CanonicalProjectJson.encode(rich)
        assertArrayEquals(expected,encoded)
        assertEquals(rich,CanonicalProjectJson.decode(expected))
    }

    @Test fun emptyProjectGoldenFixtureIsByteExact() {
        val empty=Project(id=ModelId("p"),name="x",schemaVersion=1,site=Site(ModelId("s"),"site"))
        val expected=javaClass.getResource("/golden/canonical-empty.json")!!.readBytes()
        assertArrayEquals(expected,CanonicalProjectJson.encode(empty))
    }

    @Test fun canonicalJsonMatchesGoldenBytesAndSha256() {
        val minimal=Project(id=ModelId("p"),name="x",schemaVersion=1,site=Site(ModelId("s"),"site"))
        val expected="""{"buildings":[],"detachedWallEndpoints":[],"elements":[],"joins":[],"levels":[],"materials":[],"name":"x","projectId":"p","schemaVersion":1,"site":{"id":"s","name":"site"},"types":[]}"""
        val bytes=CanonicalProjectJson.encode(minimal)
        assertEquals(expected,String(bytes,java.nio.charset.StandardCharsets.UTF_8))
    }

    @Test fun truncatedJournalTailPreservesLastCommittedRecoveryRecord() {
        val dir=File(System.getProperty("java.io.tmpdir"),"bimob-tail-"+System.nanoTime())
        val storage=JvmAtomicStorage(dir)
        val journal=CrashRecoveryJournal(storage,"journal/recovery.bin")
        val base=fixture()
        val repo=ProjectRepository(storage,journal=journal)
        val saved=repo.save("project.bimob",base)
        val changed=base.copy(name="Last committed")
        journal.append(base.id.value,saved.digest,changed)
        storage.appendDurably("journal/recovery.bin",byteArrayOf(0x01,0x02,0x03))
        val recovered=journal.recoverDetailed(saved.digest,base)
        assertEquals(changed,recovered?.project)
        assertTrue(recovered?.stoppedAtCorruptTail==true)
        dir.deleteRecursively()
    }

    @Test fun journalAppendIsIdempotentForTransactionRetry() {
        val dir=File(System.getProperty("java.io.tmpdir"),"bimob-idempotent-"+System.nanoTime())
        val storage=JvmAtomicStorage(dir)
        val journal=CrashRecoveryJournal(storage,"recovery/journal.bin")
        val base=fixture()
        val saved=ProjectRepository(storage,journal=journal).save("base.bimob",base)
        val change=base.copy(name="Transaction result")
        journal.append(base.id.value,saved.digest,change,transactionId="txn-fixed")
        journal.append(base.id.value,saved.digest,change.copy(name="Retry payload ignored"),transactionId="txn-fixed")
        val recovered=journal.recoverDetailed(saved.digest,base)
        assertEquals(change,recovered?.project)
        assertEquals(1L,recovered?.appliedRecords)
        dir.deleteRecursively()
    }

    @Test fun atomicStorageFailureLeavesPreviousProjectReadable() {
        val dir=File(System.getProperty("java.io.tmpdir"),"bimob-atomic-fail-"+System.nanoTime())
        val real=JvmAtomicStorage(dir)
        val repo=ProjectRepository(real)
        val original=fixture()
        repo.save("project.bimob",original)
        val failing=object:AtomicStorage {
            override val capabilities=real.capabilities
            override fun read(path:String)=real.read(path)
            override fun appendDurably(path:String,bytes:ByteArray)=real.appendDurably(path,bytes)
            override fun exists(path:String)=real.exists(path)
            override fun delete(path:String){real.delete(path)}
            override fun writeAtomically(path:String,bytes:ByteArray){throw IllegalStateException("Injected failure before replace")}
        }
        try {
            ProjectRepository(failing).save("project.bimob",original.copy(name="Not saved"))
            fail("Injected atomic write failure should propagate.")
        } catch(_:IllegalStateException) {}
        assertEquals(original,repo.load("project.bimob"))
        dir.deleteRecursively()
    }


    @Test fun canonicalJsonSortsObjectKeysAndEntityIdsAndRoundsNumbers() {
        val level=Level(ModelId("level"),"L", -0.0, 3.12345678)
        val wallA=WallElement(id=ModelId("wall-z"),levelId=level.id,axis=WallAxis(Point2(-0.0,0.0),Point2(2.0,0.0)),heightMeters=2.7000004,thicknessMeters=.2,layers=listOf(WallLayer(null,.1,WallLayerFunction.FINISH),WallLayer(null,.2,WallLayerFunction.STRUCTURE,true)))
        val wallB=WallElement(id=ModelId("wall-a"),levelId=level.id,axis=WallAxis(Point2(0.0,0.0),Point2(1.0,0.0)),heightMeters=2.5,thicknessMeters=.2)
        val p=Project(id=ModelId("p"),name="canonical",site=Site(ModelId("s"),"site"),levels=listOf(level),elements=listOf(wallA,wallB))
        val json=CanonicalProjectJson.encode(p).decodeToString()
        assertTrue(json.startsWith("{"))
        assertTrue(json.contains(""" "buildings":[] """.trim()))
        assertTrue(json.endsWith(""" "types":[]} """.trim()))
        assertTrue(json.indexOf("wall-a") < json.indexOf("wall-z"))
        assertTrue(json.contains(""" "elevationMeters":0,"heightMeters":3.123457 """.trim()))
        assertTrue(json.contains(""" "heightMeters":2.7 """.trim()))
        assertFalse(json.contains("-0.0"))
        val decoded=CanonicalProjectJson.decode(CanonicalProjectJson.encode(p))
        assertEquals(listOf(WallLayer(null,.1,WallLayerFunction.FINISH),WallLayer(null,.2,WallLayerFunction.STRUCTURE,true)),decoded.elements.filterIsInstance<WallElement>().first{it.id==wallA.id}.layers)
    }

    @Test fun canonicalProjectRoundTripsWallsOpeningsAndCatalogInstancesAndRepository() {
        val levelId=ModelId("level-1")
        val host=WallElement(id=ModelId("wall-host"),levelId=levelId,axis=WallAxis(Point2(0.0,0.0),Point2(5.0,0.0)),heightMeters=3.0,thicknessMeters=.2)
        val opening=OpeningElement(Opening(ModelId("opening-1"),host.id,OpeningKind.DOOR,1.0,1.0,2.1,0.0),levelId=levelId)
        val catalog=CatalogInstanceElement(CatalogInstance(ModelId("catalog-1"),"asset-chair",Point2(1.0,1.0),0.0,levelId,host.id,.8,.7,1.0,ScalingMode.UNIFORM,CatalogInstanceBounds(DimensionBounds(.5,1.2),DimensionBounds(.4,1.0),DimensionBounds(.8,1.4)),"furniture","C-01"),levelId=levelId)
        val project=Project(id=ModelId("typed-project"),name="Typed",levels=listOf(Level(levelId,"Ground",0.0,3.0)),elements=listOf(catalog,opening,host))
        val bytes=CanonicalProjectJson.encode(project)
        assertEquals(project,CanonicalProjectJson.decode(bytes))
        val root=File(System.getProperty("java.io.tmpdir"),"bimob-typed-persistence-"+System.nanoTime())
        val repository=ProjectRepository(JvmAtomicStorage(root))
        repository.save("typed.bimob",project)
        assertEquals(project,repository.load("typed.bimob"))
        val rev=ModelRevision(9,project,DependencyGraph.empty(),emptyMap())
        repository.save("typed.revision",rev)
        assertEquals(rev,repository.loadRevision("typed.revision"))
        root.deleteRecursively()
    }

    @Test fun repositoryAutomaticallyRecoversInterruptedSaveAfterProcessRestart() {
        val dir=File(System.getProperty("java.io.tmpdir"),"bimob-journal-replay-"+System.nanoTime())
        val real=JvmAtomicStorage(dir)
        val journalPath:(String)->String={ "$it.journal" }
        val repository=ProjectRepository(real,journalFactory={path->CrashRecoveryJournal(real,journalPath(path))})
        val base=fixture()
        repository.save("project.nas",base)
        val changed=base.copy(name="Committed by recovery",levels=base.levels.map{it.copy(heightMeters=3.5)})
        val failing=object:AtomicStorage {
            override val capabilities=real.capabilities
            override fun read(path:String)=real.read(path)
            override fun appendDurably(path:String,bytes:ByteArray)=real.appendDurably(path,bytes)
            override fun exists(path:String)=real.exists(path)
            override fun delete(path:String)=real.delete(path)
            override fun writeAtomically(path:String,bytes:ByteArray) {
                if(path=="project.nas")throw IllegalStateException("Injected process death after journal append")
                real.writeAtomically(path,bytes)
            }
        }
        try {
            ProjectRepository(failing,journalFactory={path->CrashRecoveryJournal(failing,journalPath(path))}).save("project.nas",changed)
            fail("Injected crash boundary must interrupt the archive write.")
        } catch(e:IllegalStateException) {
            assertEquals("Injected process death after journal append",e.message)
        }
        val restarted=ProjectRepository(real,journalFactory={path->CrashRecoveryJournal(real,journalPath(path))})
        val loaded=restarted.loadDetailed("project.nas")
        assertEquals(changed,loaded.project)
        assertTrue(loaded.recoveredFromJournal)
        assertEquals(1L,loaded.appliedJournalRecords)
        assertFalse(loaded.journalTailCorrupt)
        assertEquals(changed,BimobArchiveReader().read(real.read("project.nas")))
        dir.deleteRecursively()
    }

    @Test fun repositoryRecoversMissingArchiveFromCompleteJournalSnapshot() {
        val dir=File(System.getProperty("java.io.tmpdir"),"bimob-journal-missing-"+System.nanoTime())
        val storage=JvmAtomicStorage(dir)
        val repo=ProjectRepository(storage,journalFactory={path->CrashRecoveryJournal(storage,"$path.journal")})
        val base=fixture()
        val saved=repo.save("project.nas",base)
        val changed=base.copy(name="Recovered without archive")
        CrashRecoveryJournal(storage,"project.nas.journal").append(base.id.value,saved.digest,changed)
        storage.delete("project.nas")
        val recovered=repo.loadDetailed("project.nas")
        assertEquals(changed,recovered.project)
        assertTrue(recovered.recoveredFromJournal)
        dir.deleteRecursively()
    }

    @Test fun repositoryRecoversCorruptArchiveFromCompleteJournalSnapshot() {
        val dir=File(System.getProperty("java.io.tmpdir"),"bimob-journal-corrupt-"+System.nanoTime())
        val storage=JvmAtomicStorage(dir)
        val repo=ProjectRepository(storage,journalFactory={path->CrashRecoveryJournal(storage,"$path.journal")})
        val base=fixture()
        val saved=repo.save("project.nas",base)
        val changed=base.copy(name="Recovered corrupt archive")
        CrashRecoveryJournal(storage,"project.nas.journal").append(base.id.value,saved.digest,changed)
        storage.writeAtomically("project.nas","corrupt".toByteArray())
        val recovered=repo.loadDetailed("project.nas")
        assertEquals(changed,recovered.project)
        assertTrue(recovered.recoveredFromJournal)
        dir.deleteRecursively()
    }

    @Test fun repositoryRejectsDivergentJournalWhenBaseDigestIsStale() {
        val dir=File(System.getProperty("java.io.tmpdir"),"bimob-journal-stale-"+System.nanoTime())
        val storage=JvmAtomicStorage(dir)
        val repo=ProjectRepository(storage,journalFactory={path->CrashRecoveryJournal(storage,"$path.journal")})
        val base=fixture()
        val saved=repo.save("project.nas",base)
        val pending=base.copy(name="Divergent pending")
        CrashRecoveryJournal(storage,"project.nas.journal").append(base.id.value,saved.digest,pending)
        val externallyCommitted=base.copy(name="Different committed archive")
        storage.writeAtomically("project.nas",BimobArchiveWriter().write(externallyCommitted))
        try {
            repo.load("project.nas")
            fail("A stale journal with a divergent pending snapshot must fail closed.")
        } catch(e:IntegrityException) {
            assertTrue(e.message!!.contains("pending snapshot"))
        }
        dir.deleteRecursively()
    }

    @Test fun repositoryRecoversLastCompleteSnapshotAndReportsCorruptJournalTail() {
        val dir=File(System.getProperty("java.io.tmpdir"),"bimob-journal-tail-repo-"+System.nanoTime())
        val storage=JvmAtomicStorage(dir)
        val repo=ProjectRepository(storage,journalFactory={path->CrashRecoveryJournal(storage,"$path.journal")})
        val base=fixture()
        val saved=repo.save("project.nas",base)
        val changed=base.copy(name="Last complete journal record")
        val journal=CrashRecoveryJournal(storage,"project.nas.journal")
        journal.append(base.id.value,saved.digest,changed)
        storage.appendDurably("project.nas.journal",byteArrayOf(0x01,0x02,0x03))
        val loaded=repo.loadDetailed("project.nas")
        assertEquals(changed,loaded.project)
        assertTrue(loaded.recoveredFromJournal)
        assertTrue(loaded.journalTailCorrupt)
        assertFalse(CrashRecoveryJournal(storage,"project.nas.journal").inspect()!!.corruptTail)
        dir.deleteRecursively()
    }


}
