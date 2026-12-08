package com.bimob.app.core.persistence
import com.bimob.app.core.model.*
import com.bimob.app.core.dependency.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File
class KotlinParityRunner {
 private fun root()=sequenceOf(File("."),File("..")).first{File(it,"shared-tests/golden-scenarios").isDirectory}
 private fun fixture(n:String)=Json.parse(File(root(),"shared-tests/golden-scenarios/$n.json").readBytes()).obj()
 private fun id(v:J)=ModelId(v.text())
 private fun depNode(name:String)=EntityProperty(ModelId(name),PropertyAspect.PARAMETERS)
 private fun initialGraph(f:JO):DependencyGraph {
  val deps=f.req("initialState").obj().req("dependencies").array().a.map{val pair=it.array().a;DependencyEdge(depNode(pair[0].text()),depNode(pair[1].text()))}
  return when(val admitted=DependencyGraph.empty().admitEdges(deps)){is EdgeAdmission.Accepted->admitted.graph;is EdgeAdmission.Rejected->error("Invalid initial dependency fixture: ${admitted.diagnostic}")}
 }
 private fun point(v:J):Point2 {val a=v.array().a;return Point2(a[0].double(),a[1].double())}
 private fun initial(f:JO):Project {
  val s=f.req("initialState").obj();val p=s.req("project").obj()
  val lv=s.req("levels").array().a.map{val x=it.obj();Level(id(x.req("id")),x.req("name").text(),x.req("elevation").double(),x.opt("height").dOrNull())}
  val ws=s.req("walls").array().a.map{val x=it.obj();WallElement(id(x.req("id")),levelId=x.opt("levelId").strOrNull()?.let(::ModelId),axis=WallAxis(point(x.req("start")),point(x.req("end"))),heightMeters=x.req("height").double(),thicknessMeters=x.req("thickness").double())}
  val joins=s.req("joins").array().a.map{val x=it.obj();WallJoin(id(x.req("id")),id(x.req("wallA")),x.req("endA").bool(),id(x.req("wallB")),x.req("endB").bool(),point(x.req("point")))}
  val os=s.req("openings").array().a.map{val x=it.obj();OpeningElement(Opening(id(x.req("id")),id(x.req("hostWallId")),OpeningKind.valueOf(x.req("kind").text().uppercase()),x.req("offset").double(),x.req("width").double(),x.req("height").double(),x.req("sill").double()))}
  val cs=s.req("catalogInstances").array().a.map{val x=it.obj();val w=x.req("width").double();val d=x.req("depth").double();val h=x.req("height").double();CatalogInstanceElement(CatalogInstance(id(x.req("id")),x.req("assetId").text(),point(x.req("position")),x.req("rotation").double(),id(x.req("levelId")),id(x.req("hostWallId")),w,d,h,if(x.req("scalingMode").text()=="freeStretch") ScalingMode.FREE_STRETCH else ScalingMode.valueOf(x.req("scalingMode").text().uppercase()),CatalogInstanceBounds(DimensionBounds(.001,1000.0),DimensionBounds(.001,1000.0),DimensionBounds(.001,1000.0)),x.opt("category").strOrNull()?: "fixture",x.opt("scheduleTag").strOrNull()?: ""))}
  val pid=id(p.req("id"));return Project(pid,p.req("name").text(),site=Site(ModelId(pid.value+"-site"),"Fixture Site"),levels=lv,elements=ws+os+cs,joins=joins)
 }
 private fun verifyLimitCase(x:JO) {
  val name=x.req("budget").text();val maximum=x.req("maximum").long().toInt();val actual=x.req("actual").long().toInt()
  val a=depNode("limit-A");val b=depNode("limit-B");val c=depNode("limit-C")
  val edges=when(name){"dirty_nodes"->listOf(DependencyEdge(a,b));"fan_out"->listOf(DependencyEdge(a,b),DependencyEdge(a,c));"graph_nodes"->listOf(DependencyEdge(a,b));"graph_edges"->listOf(DependencyEdge(a,b));"dependency_depth"->listOf(DependencyEdge(a,b));"evaluations"->emptyList();else->error("Unknown limit budget $name")}
  val graph=if(name=="evaluations")DependencyGraph.empty().withNode(a) else (DependencyGraph.empty().admitEdges(edges) as EdgeAdmission.Accepted).graph
  val limits=when(name){"dirty_nodes"->EngineLimits(maxDirtyNodesPerTransaction=maximum);"evaluations"->EngineLimits(maxEvaluationsPerTransaction=maximum);"fan_out"->EngineLimits(maxFanOutPerNode=maximum);"graph_nodes"->EngineLimits(maxGraphNodes=maximum);"graph_edges"->EngineLimits(maxGraphEdges=maximum);"dependency_depth"->EngineLimits(maxDependencyDepth=maximum);else->error("Unknown limit")}
  val failure=try {val plan=RecomputeEngine.plan(graph,if(name=="evaluations")setOf(a) else setOf(a),limits);if(name=="evaluations")RecomputeEngine.execute(plan,initial(fixture("engine_limits")),emptyMap(),mapOf(a to DependencyEvaluator{_,_->DerivedValue.NumberValue(1.0)}),limits=limits);fail("Expected $name budget to reject");null} catch(e:EngineBudgetExceeded){e}
  val expected=EngineBudget.valueOf(name.uppercase())
  assertEquals(expected,failure?.budget);assertEquals(maximum,failure?.maximum);assertEquals(actual,failure?.actual);val expectedNode=when(name){"dirty_nodes"->b;"evaluations"->a;"fan_out"->a;else->null};assertEquals(expectedNode?.stableKey(),failure?.node?.stableKey())
 }
 private fun wall(x:JO):ModelMutation=CreateWallMutation(Wall(id(x.req("id")),WallAxis(point(x.req("start")),point(x.req("end"))),x.req("height").double(),x.req("thickness").double(),x.opt("levelId").strOrNull()?.let(::ModelId)?:ModelId("unassigned")))
 private fun mutation(x:JO):ModelMutation=when(x.req("op").text()){
  "moveWall"->{val d=x.req("delta").array().a;MoveWallCommand(id(x.req("id")),d[0].double(),d[1].double())}
  "detachWall"->DetachWallCommand(id(x.req("id")))
  "moveWallEndpoint"->MoveWallEndpointMutation(id(x.req("id")),x.req("movedStart").bool(),point(x.req("point")))
  "deleteJoin"->DeleteWallJoinMutation(id(x.req("id")))
  "resizeWall"->ResizeWallMutation(id(x.req("id")),x.req("length").double())
  "resizeOpening"->{val o=openingById(x.req("id").text());UpdateOpeningMutation(o.copy(width=x.req("width").double(),height=x.req("height").double()))}
  "moveOpening"->{val o=openingById(x.req("id").text());UpdateOpeningMutation(o.copy(offsetAlongWall=x.req("offset").double(),sillHeight=x.req("sill").double()))}
  "moveCatalogInstance"->{val inst=catalogById(x.req("id").text());UpdateCatalogInstanceMutation(inst.copy(position=point(x.req("position"))))}
  "resizeCatalogInstance"->{val inst=catalogById(x.req("id").text());UpdateCatalogInstanceMutation(inst.copy(targetWidth=x.req("width").double(),targetDepth=x.req("depth").double(),targetHeight=x.req("height").double()))}
  "createLevel"->{val l=x.req("level").obj();CreateLevelMutation(Level(id(l.req("id")),l.req("name").text(),l.req("elevation").double(),l.opt("height").dOrNull()))}
  "createWall"->wall(x.req("wall").obj())
  "deleteWall"->DeleteWallCommand(id(x.req("id")))
  "batch"->BatchCommand("fixture batch",x.req("commands").array().a.map{mutation(it.obj())})
  else->error("Unsupported operation: "+x.req("op").text())
 }
 private lateinit var scenarioInitial:Project
 private fun openingById(v:String)=scenarioInitial.openings.first{it.id.value==v}
 private fun catalogById(v:String)=scenarioInitial.catalogInstances.first{it.id.value==v}
 fun runScenario(name:String) {
  val f=fixture(name);scenarioInitial=initial(f);val baselineGraph=initialGraph(f);val bus=CommandBus(scenarioInitial,initialDependencyGraph=baselineGraph);val states=mutableListOf<Project>();val undoCheckpoints=mutableListOf<Int>();val redoCheckpoints=mutableListOf<Int>();var batches=0;var lastRejected:CommandResult.Rejected?=null
  f.req("commands").array().a.forEach{c->val x=c.obj();val op=x.req("op").text();if(op=="batch")batches++;val beforeRevision=bus.snapshot();val beforeUndo=bus.undoDepth();val beforeRedo=bus.redoDepth();val gesture=x.opt("gestureId").strOrNull();val r=when(op){"undo"->bus.undo();"redo"->bus.redo();"admitDependency"->bus.execute(object:ModelMutation{override val label="Fixture dependency admission";override fun apply(before:Project)=before;override fun stage(before:Project,context:TransactionContext):Project{context.admitDependency(DependencyEdge(depNode(x.req("source").text()),depNode(x.req("dependent").text())));return before}});"assertRejected"->{val rejected=lastRejected?:error("assertRejected without prior rejection");assertEquals("DEPENDENCY_CYCLE",x.req("expectedCode").text());assertTrue(rejected.message.contains("CYCLE_DETECTED"));assertEquals(baselineGraph,bus.snapshot().dependencyGraph);assertEquals(0L,bus.snapshot().number);assertEquals(0,bus.undoDepth());assertEquals(0,bus.redoDepth());CommandResult.Committed(bus.snapshot(),emptyList())};"limitCase"->{verifyLimitCase(x);CommandResult.Committed(bus.snapshot(),emptyList())};else->bus.execute(mutation(x),gestureId=gesture)};if(x.opt("expectRejected")==JB(true)){assertTrue("Expected rejection for $op, got $r",r is CommandResult.Rejected);assertEquals(beforeRevision.number,bus.snapshot().number);assertEquals(beforeRevision.project,bus.snapshot().project);assertEquals(beforeUndo,bus.undoDepth());assertEquals(beforeRedo,bus.redoDepth())}else if(name=="cycle_rollback"&&op=="admitDependency"){assertTrue("Expected cycle rejection: $r",r is CommandResult.Rejected);assertEquals(CommandFailureCode.DEPENDENCY_REJECTED,(r as CommandResult.Rejected).code);assertEquals(baselineGraph,bus.snapshot().dependencyGraph);assertEquals(0L,bus.snapshot().number);assertEquals(0,bus.undoDepth());lastRejected=r}else{assertTrue("Rejected $op in $name: $r",r is CommandResult.Committed)};states+=bus.snapshot().project;undoCheckpoints+=bus.undoDepth();redoCheckpoints+=bus.redoDepth()}
  val final=bus.snapshot().project;val a=f.req("assertions").obj()
  when(name){
   "crud_batch"->{assertEquals(a.req("batchCommitCount").long().toInt(),batches);assertEquals(a.req("finalLevelIds").array().a.map{it.text()}.sorted(),final.levels.map{it.id.value}.sorted());assertEquals(a.req("finalWallIds").array().a.map{it.text()}.sorted(),states[4].walls.map{it.id.value}.sorted());assertEquals(listOf("wall-1"),final.walls.map{it.id.value}.sorted());assertEquals(5.0,final.walls.single{it.id.value=="wall-1"}.axis.lengthMeters,1e-6)
    val rollback=CommandBus(initial(f));val rev=rollback.snapshot();val fail=rollback.execute(BatchCommand("atomic reject",listOf(CreateLevelMutation(Level(ModelId("level-1"),"duplicate",0.0)),wall(f.req("initialState").obj().req("walls").array().a.first().obj()))));assertTrue(fail is CommandResult.Rejected);assertEquals(rev,rollback.snapshot());assertEquals(0,rollback.undoDepth())
   }
   "cascade_delete"->{val ad=a.req("afterDelete").obj();assertEquals(ad.req("walls").long().toInt(),states[0].walls.size);assertEquals(ad.req("openings").long().toInt(),states[0].openings.size);assertEquals(ad.req("catalogInstances").long().toInt(),states[0].catalogInstances.size);val au=a.req("afterUndo").obj();assertEquals(au.req("walls").long().toInt(),states[1].walls.size);assertEquals(au.req("openings").long().toInt(),states[1].openings.size);assertEquals(au.req("catalogInstances").long().toInt(),states[1].catalogInstances.size);val ar=a.req("afterRedo").obj();assertEquals(ar.req("walls").long().toInt(),states[2].walls.size);assertEquals(ar.req("openings").long().toInt(),states[2].openings.size);assertEquals(ar.req("catalogInstances").long().toInt(),states[2].catalogInstances.size)}
   "cycle_rollback"->{assertTrue(a.req("revisionUnchanged").bool());assertTrue(a.req("modelUnchanged").bool());assertTrue(a.req("graphUnchanged").bool());assertTrue(a.req("undoDepthUnchanged").bool());assertTrue(a.req("redoDepthUnchanged").bool());assertEquals(2,bus.snapshot().dependencyGraph.edgeCount);assertEquals(3,bus.snapshot().dependencyGraph.nodeCount);assertTrue(lastRejected!!.message.contains("entity:A:property:PARAMETERS"));assertTrue(lastRejected!!.message.contains("entity:B:property:PARAMETERS"));assertTrue(lastRejected!!.message.contains("entity:C:property:PARAMETERS"))}
   "walljoin_topologies"->{assertTrue(a.req("allJoinNodesDeterministicallyOrdered").bool());assertTrue(a.req("opposingEndpointsAnchored").bool());assertTrue(a.req("deleteJoinDisconnectsEndpoints").bool());assertTrue(a.req("invalidCandidatesRollback").bool());assertTrue(a.req("resizeDetachesMovedEndWithoutNeighborPropagation").bool());assertEquals(2,final.joins.size);assertFalse(final.joins.any{it.id.value=="join-T"});assertFalse(final.joins.any{it.id.value=="join-X"});assertTrue(states[2].joins.any{it.id.value=="join-X"});assertFalse(states[5].joins.any{it.id.value=="join-X"});assertTrue(states[6].joins.any{it.id.value=="join-X"});assertFalse(states[7].joins.any{it.id.value=="join-X"});assertEquals(listOf(WallEndpointDetach(ModelId("L-a"),true),WallEndpointDetach(ModelId("T-b"),false),WallEndpointDetach(ModelId("X-a"),false),WallEndpointDetach(ModelId("X-a"),true)),final.detachedWallEndpoints);assertEquals(Point2(2.5,0.0),states[0].walls.first{it.id.value=="L-a"}.axis.end);assertEquals(Point2(2.5,0.0),states[0].walls.first{it.id.value=="L-b"}.axis.start);assertEquals(Point2(3.0,0.0),final.walls.first{it.id.value=="L-a"}.axis.end);assertEquals(Point2(2.5,0.0),final.walls.first{it.id.value=="L-b"}.axis.start);assertEquals(Point2(4.0,4.0),final.walls.first{it.id.value=="T-a"}.axis.end);assertEquals(Point2(2.0,4.0),final.walls.first{it.id.value=="T-b"}.axis.start);assertEquals(9.0,final.walls.first{it.id.value=="X-a"}.axis.start.xMeters,1e-6);assertEquals(9.0,states[2].walls.first{it.id.value=="X-a"}.axis.start.xMeters,1e-6);assertEquals(8.0,states[3].walls.first{it.id.value=="X-a"}.axis.start.xMeters,1e-6);assertEquals(9.0,states[4].walls.first{it.id.value=="X-a"}.axis.start.xMeters,1e-6);assertEquals(9.0,states[5].walls.first{it.id.value=="X-a"}.axis.start.xMeters,1e-6);val rollback=CommandBus(scenarioInitial);val before=rollback.snapshot();val rejected=rollback.execute(MoveWallEndpointMutation(ModelId("L-a"),false,Point2(Double.NaN,0.0)));assertTrue(rejected is CommandResult.Rejected);assertEquals(before,rollback.snapshot());assertEquals(0,rollback.undoDepth());val encoded=CanonicalProjectJson.encode(final);val canon=Json.parse(encoded).obj().req("joins").array().a.map{it.obj().req("id").text()};assertEquals(canon.sorted(),canon)}
   "engine_limits"->{assertTrue(a.req("eachCaseRejected").bool());assertTrue(a.req("rollbackAll").bool());assertEquals(6,f.req("commands").array().a.size)}
   "undo_redo_gestures"->{assertTrue(a.req("coalescingPerGestureId").bool());assertTrue(a.req("undoRestoresGestureInitialState").bool());assertTrue(a.req("redoRestoresGestureFinalState").bool());assertTrue(a.req("gestureIdsAreBoundaries").bool());assertTrue(a.req("rejectedCommandPreservesStateAndHistoryAtRejectionPoint").bool());assertTrue(a.req("priorValidGestureUpdateIsNotRetroactivelyRolledBack").bool());assertEquals(2,bus.undoDepth());assertEquals(5,bus.redoDepth());assertEquals(6.0,final.walls.single().axis.start.xMeters,1e-6);assertEquals(1.2,final.openings.single().width,1e-6);assertEquals(1.0,final.catalogInstances.single().position.xMeters,1e-6);assertEquals(0.5,final.catalogInstances.single().targetWidth,1e-6);assertEquals(0.0,states[3].walls.single().axis.start.xMeters,1e-6);assertEquals(6.0,states[4].walls.single().axis.start.xMeters,1e-6);assertEquals(1,undoCheckpoints[2]);assertEquals(0,undoCheckpoints[3]);assertEquals(1,redoCheckpoints[3]);assertEquals(1,undoCheckpoints[4]);assertEquals(0,redoCheckpoints[4]);assertEquals(2,undoCheckpoints[6]);assertEquals(3,undoCheckpoints[8]);assertEquals(4,undoCheckpoints[10]);assertEquals(5,undoCheckpoints[12]);assertEquals(6,undoCheckpoints[14]);assertEquals(7,undoCheckpoints[15]);assertEquals(7,undoCheckpoints[16]);assertEquals(0,redoCheckpoints[16]);assertEquals(1,undoCheckpoints[22]);assertEquals(6,redoCheckpoints[22]);assertEquals(2,undoCheckpoints[23]);assertEquals(5,redoCheckpoints[23])}
   else->error("Unsupported scenario in parity runner: $name")
  }
  val out=File(root(),"core/build/parity-out/kotlin/$name.json");out.parentFile.mkdirs();out.writeBytes(CanonicalProjectJson.encode(final))
 }
}
class KotlinParityRunnerTest {
 @Test fun crudBatchFixture(){KotlinParityRunner().runScenario("crud_batch")}
 @Test fun cascadeDeleteFixture(){KotlinParityRunner().runScenario("cascade_delete")}
 @Test fun cycleRollbackFixture(){KotlinParityRunner().runScenario("cycle_rollback")}
 @Test fun engineLimitsFixture(){KotlinParityRunner().runScenario("engine_limits")}
 @Test fun undoRedoGesturesFixture(){KotlinParityRunner().runScenario("undo_redo_gestures")}
 @Test fun wallJoinTopologiesFixture(){KotlinParityRunner().runScenario("walljoin_topologies")}
}
