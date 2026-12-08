package com.bimob.app.core.model
import com.bimob.app.core.dependency.*
import org.junit.Assert.*
import org.junit.Test
class TypedModelCommandsTest {
 private val lvl=ModelId("lvl")
 private fun wall(len:Double=4.0)=Wall(ModelId("w"),WallAxis(Point2(0.0,0.0),Point2(len,0.0)),2.7,0.2,lvl)
 private fun opening(off:Double=1.0)=Opening(ModelId("o"),ModelId("w"),OpeningKind.WINDOW,off,1.0,1.2,0.8)
 private fun item()=CatalogInstance(ModelId("c"),"asset",Point2(1.0,0.0),0.0,lvl,ModelId("w"),0.8,0.5,1.0,bounds=CatalogInstanceBounds(DimensionBounds(0.2,2.0),DimensionBounds(0.2,2.0),DimensionBounds(0.2,2.0)),category="furniture",scheduleTag="A")
 private fun project()=Project(name="T",levels=listOf(Level(lvl,"L",0.0)),elements=listOf(WallElement(ModelId("w"),levelId=lvl,axis=wall().axis,heightMeters=2.7,thicknessMeters=0.2)))
 @Test fun endpointEditIsTransactionalAndUndoable(){val b=CommandBus(project());val initial=b.snapshot();assertTrue(b.execute(MoveWallEndpointMutation(ModelId("w"),false,Point2(5.0,1.0))) is CommandResult.Committed);assertEquals(Point2(5.0,1.0),b.snapshot().project.walls.single().axis.end);assertTrue(b.undo() is CommandResult.Committed);assertEquals(initial.project.walls.single().axis,b.snapshot().project.walls.single().axis);assertTrue(b.redo() is CommandResult.Committed);assertEquals(Point2(5.0,1.0),b.snapshot().project.walls.single().axis.end);assertTrue(b.execute(MoveWallEndpointMutation(ModelId("w"),true,Point2(Double.NaN,0.0))) is CommandResult.Rejected);assertEquals(Point2(5.0,1.0),b.snapshot().project.walls.single().axis.end)}
  @Test fun wallJoinTopologyDeleteAndUndo(){val join=WallJoin(ModelId("j"),ModelId("w"),false,ModelId("w2"),true,Point2(2.0,0.0));val second=WallElement(ModelId("w2"),levelId=lvl,axis=WallAxis(Point2(2.0,0.0),Point2(2.0,2.0)),heightMeters=2.7,thicknessMeters=.2);val p=project().copy(elements=project().elements+second,joins=listOf(join));val b=CommandBus(p);assertTrue(b.execute(DeleteWallJoinMutation(join.id)) is CommandResult.Committed);assertTrue(b.snapshot().project.joins.isEmpty());assertEquals(p.walls,b.snapshot().project.walls);assertTrue(b.undo() is CommandResult.Committed);assertEquals(listOf(join),b.snapshot().project.joins);assertTrue(b.redo() is CommandResult.Committed);assertTrue(b.snapshot().project.joins.isEmpty())}
 @Test fun endpointMutationPropagatesPersistentJoinAndUndoable(){
  val w1=WallElement(ModelId("w1"),levelId=lvl,axis=WallAxis(Point2(0.0,0.0),Point2(2.0,0.0)),heightMeters=2.7,thicknessMeters=.2)
  val w2=WallElement(ModelId("w2"),levelId=lvl,axis=WallAxis(Point2(2.0,0.0),Point2(2.0,2.0)),heightMeters=2.7,thicknessMeters=.2)
  val join=WallJoin(ModelId("j"),w1.id,true,w2.id,false,Point2(2.0,0.0))
  val p=Project(name="joined",levels=listOf(Level(lvl,"L",0.0)),elements=listOf(w1,w2),joins=listOf(join))
  val b=CommandBus(p)
  assertTrue(b.execute(MoveWallEndpointMutation(w1.id,false,Point2(2.5,0.0))) is CommandResult.Committed)
  assertEquals(Point2(2.5,0.0),b.snapshot().project.walls.single{it.id==w1.id}.axis.end)
  assertEquals(Point2(2.5,0.0),b.snapshot().project.walls.single{it.id==w2.id}.axis.start)
  assertEquals(Point2(2.5,0.0),b.snapshot().project.joins.single().point)
  assertTrue(b.undo() is CommandResult.Committed)
  assertEquals(Point2(2.0,0.0),b.snapshot().project.walls.single{it.id==w2.id}.axis.start)
  assertEquals(Point2(2.0,0.0),b.snapshot().project.joins.single().point)
 }
 @Test fun invalidInteriorJoinEndpointEditDoesNotCommitOrConsumeRedo(){
  val host=WallElement(ModelId("host"),levelId=lvl,axis=WallAxis(Point2(0.0,0.0),Point2(4.0,0.0)),heightMeters=2.7,thicknessMeters=.2)
  val branch=WallElement(ModelId("branch"),levelId=lvl,axis=WallAxis(Point2(2.0,1.0),Point2(2.0,0.0)),heightMeters=2.7,thicknessMeters=.2)
  val join=WallJoin(ModelId("interior"),host.id,false,branch.id,true,Point2(2.0,0.0))
  val p=Project(name="interior T",levels=listOf(Level(lvl,"L",0.0)),elements=listOf(host,branch),joins=listOf(join))
  val bus=CommandBus(p)
  assertTrue(bus.execute(SetWallThicknessCommand(branch.id,.3)) is CommandResult.Committed)
  assertTrue(bus.undo() is CommandResult.Committed)
  val beforeRejected=bus.snapshot()
  val undoBefore=bus.undoDepth();val redoBefore=bus.redoDepth()
  assertTrue(bus.execute(MoveWallEndpointMutation(host.id,true,Point2(0.0,.5))) is CommandResult.Rejected)
  assertEquals(beforeRejected,bus.snapshot())
  assertEquals(undoBefore,bus.undoDepth());assertEquals(redoBefore,bus.redoDepth())
  assertTrue(bus.redo() is CommandResult.Committed)
  assertEquals(.3,bus.snapshot().project.elements.filterIsInstance<WallElement>().single{it.id==branch.id}.thicknessMeters,0.0)
 }
 @Test fun moveWallCommandKeepsJoinedEndpointAndUpdatesNeighborIntersection(){
  val w1=WallElement(ModelId("w1"),levelId=lvl,axis=WallAxis(Point2(0.0,0.0),Point2(2.0,0.0)),heightMeters=2.7,thicknessMeters=.2)
  val w2=WallElement(ModelId("w2"),levelId=lvl,axis=WallAxis(Point2(2.0,0.0),Point2(2.0,2.0)),heightMeters=2.7,thicknessMeters=.2)
  val join=WallJoin(ModelId("j"),w1.id,true,w2.id,false,Point2(2.0,0.0))
  val p=Project(name="joined",levels=listOf(Level(lvl,"L",0.0)),elements=listOf(w1,w2),joins=listOf(join))
  val b=CommandBus(p)
  assertTrue(b.execute(MoveWallCommand(w1.id,0.0,1.0)) is CommandResult.Committed)
  val moved=b.snapshot().project
  assertEquals(Point2(0.0,1.0),moved.walls.single{it.id==w1.id}.axis.start)
  assertEquals(Point2(2.0,1.0),moved.walls.single{it.id==w1.id}.axis.end)
  assertEquals(Point2(2.0,1.0),moved.walls.single{it.id==w2.id}.axis.start)
  assertEquals(Point2(2.0,1.0),moved.joins.single().point)
  assertTrue(b.undo() is CommandResult.Committed)
  assertEquals(p.walls,b.snapshot().project.walls);assertEquals(listOf(join),b.snapshot().project.joins)
  assertTrue(b.redo() is CommandResult.Committed)
  assertEquals(Point2(2.0,1.0),b.snapshot().project.walls.single{it.id==w2.id}.axis.start)
  assertEquals(listOf(join.copy(point=Point2(2.0,1.0))),b.snapshot().project.joins)
 }
 @Test fun movingOneRoomWallKeepsItsAxisAndExtendsTwoAdjacentAxes(){
  val bottom=WallElement(ModelId("bottom"),levelId=lvl,axis=WallAxis(Point2(0.0,0.0),Point2(4.0,0.0)),heightMeters=2.7,thicknessMeters=.2)
  val right=WallElement(ModelId("right"),levelId=lvl,axis=WallAxis(Point2(4.0,0.0),Point2(4.0,4.0)),heightMeters=2.7,thicknessMeters=.2)
  val top=WallElement(ModelId("top"),levelId=lvl,axis=WallAxis(Point2(4.0,4.0),Point2(0.0,4.0)),heightMeters=2.7,thicknessMeters=.2)
  val left=WallElement(ModelId("left"),levelId=lvl,axis=WallAxis(Point2(0.0,4.0),Point2(0.0,0.0)),heightMeters=2.7,thicknessMeters=.2)
  val joins=listOf(WallJoin(ModelId("j-br"),bottom.id,true,right.id,false,Point2(4.0,0.0)),WallJoin(ModelId("j-tr"),right.id,true,top.id,false,Point2(4.0,4.0)),WallJoin(ModelId("j-tl"),top.id,true,left.id,false,Point2(0.0,4.0)),WallJoin(ModelId("j-bl"),left.id,true,bottom.id,false,Point2(0.0,0.0)))
  val p=Project(name="square",levels=listOf(Level(lvl,"L",0.0)),elements=listOf(bottom,right,top,left),joins=joins);val bus=CommandBus(p)
  assertTrue(bus.execute(MoveWallCommand(bottom.id,0.0,-1.0)) is CommandResult.Committed)
  val moved=bus.snapshot().project
  assertEquals(4.0,moved.walls.single{it.id==bottom.id}.axis.lengthMeters,0.0)
  assertEquals(5.0,moved.walls.single{it.id==right.id}.axis.lengthMeters,0.0);assertEquals(5.0,moved.walls.single{it.id==left.id}.axis.lengthMeters,0.0)
  assertEquals(4.0,moved.walls.single{it.id==top.id}.axis.lengthMeters,0.0);assertEquals(4,moved.joins.size)
  assertEquals(Point2(4.0,-1.0),moved.walls.single{it.id==right.id}.axis.start);assertEquals(Point2(0.0,-1.0),moved.walls.single{it.id==left.id}.axis.end)
  assertTrue(ModelValidator.validate(moved).isEmpty())
 }
 @Test fun explicitDetachKeepsNeighborAxisAndStableUnconnectedCorners(){
  val w1=WallElement(ModelId("w1"),levelId=lvl,axis=WallAxis(Point2(0.0,0.0),Point2(2.0,0.0)),heightMeters=2.7,thicknessMeters=.2)
  val w2=WallElement(ModelId("w2"),levelId=lvl,axis=WallAxis(Point2(2.0,0.0),Point2(2.0,2.0)),heightMeters=2.7,thicknessMeters=.2)
  val join=WallJoin(ModelId("j"),w1.id,true,w2.id,false,Point2(2.0,0.0))
  val p=Project(name="detach",levels=listOf(Level(lvl,"L",0.0)),elements=listOf(w1,w2),joins=listOf(join));val bus=CommandBus(p)
  assertTrue(bus.execute(DetachWallCommand(w1.id)) is CommandResult.Committed);assertEquals(2,bus.snapshot().project.detachedWallEndpoints.size);assertTrue(bus.execute(MoveWallCommand(w1.id,1.0,0.0)) is CommandResult.Committed)
  val moved=bus.snapshot().project;assertEquals(w2.axis,moved.walls.single{it.id==w2.id}.axis);assertTrue(moved.joins.isEmpty())
 }
 @Test fun createWallJoinMutationRequiresMatchingEndpointsAndIsUndoable(){
  val w1=WallElement(ModelId("w1"),levelId=lvl,axis=WallAxis(Point2(0.0,0.0),Point2(2.0,0.0)),heightMeters=2.7,thicknessMeters=.2)
  val w2=WallElement(ModelId("w2"),levelId=lvl,axis=WallAxis(Point2(2.0,0.0),Point2(2.0,2.0)),heightMeters=2.7,thicknessMeters=.2)
  val p=Project(name="corner",levels=listOf(Level(lvl,"L",0.0)),elements=listOf(w1,w2))
  val join=WallJoin(ModelId("j"),w1.id,true,w2.id,false,Point2(2.0,0.0));val b=CommandBus(p)
  assertTrue(b.execute(CreateWallJoinMutation(join)) is CommandResult.Committed)
  assertEquals(listOf(join),b.snapshot().project.joins)
  assertTrue(b.undo() is CommandResult.Committed);assertTrue(b.snapshot().project.joins.isEmpty())
  assertTrue(b.redo() is CommandResult.Committed);assertEquals(listOf(join),b.snapshot().project.joins)
  val before=b.snapshot()
  assertTrue(b.execute(CreateWallJoinMutation(join.copy(id=ModelId("duplicate")))) is CommandResult.Rejected)
  assertEquals(before.project,b.snapshot().project)
  assertTrue(b.execute(CreateWallJoinMutation(join.copy(id=ModelId("bad"),point=Point2(2.0,.01)))) is CommandResult.Rejected)
  assertEquals(before.project,b.snapshot().project)
 }
 @Test fun crossLevelJoinRejectedWithoutMutation(){
  val upper=ModelId("upper")
  val w1=WallElement(ModelId("w1"),levelId=lvl,axis=WallAxis(Point2(0.0,0.0),Point2(2.0,0.0)),heightMeters=2.7,thicknessMeters=.2)
  val w2=WallElement(ModelId("w2"),levelId=upper,axis=WallAxis(Point2(2.0,0.0),Point2(2.0,2.0)),heightMeters=2.7,thicknessMeters=.2)
  val join=WallJoin(ModelId("cross-level"),w1.id,true,w2.id,false,Point2(2.0,0.0))
  val p=Project(name="cross-level",levels=listOf(Level(lvl,"Lower",0.0),Level(upper,"Upper",3.0)),elements=listOf(w1,w2),joins=listOf(join))
  assertTrue(ModelValidator.validate(p).any{it.code=="wall.join.level.mismatch"})
  var endpointRejected=false
  try { MoveWallEndpointMutation(w1.id,false,Point2(2.5,0.0)).apply(p) }
  catch (_:IllegalArgumentException) { endpointRejected=true }
  assertTrue(endpointRejected)
  val validBase=p.copy(joins=emptyList());val b=CommandBus(validBase);val before=b.snapshot()
  val invalidJoinMutation=object:ModelMutation {
   override val label="Add cross-level join"
   override fun apply(before:Project)=before.copy(joins=listOf(join))
  }
  assertTrue(b.execute(invalidJoinMutation) is CommandResult.Rejected)
  assertEquals(before.project,b.snapshot().project)
  assertEquals(before.number,b.snapshot().number)
 }
 @Test fun wallCrudAndHistory(){val b=CommandBus(Project(name="Empty",levels=listOf(Level(lvl,"L",0.0))));assertTrue(b.execute(CreateWallMutation(wall())) is CommandResult.Committed);assertTrue(b.execute(UpdateWallMutation(wall(5.0))) is CommandResult.Committed);assertEquals(5.0,b.snapshot().project.walls.single().axis.lengthMeters,0.0);assertTrue(b.execute(DeleteWallCommand(ModelId("w"))) is CommandResult.Committed);assertTrue(b.undo() is CommandResult.Committed);assertEquals(1,b.snapshot().project.walls.size);assertTrue(b.redo() is CommandResult.Committed);assertTrue(b.snapshot().project.walls.isEmpty())}
 @Test fun openingAndCatalogCRUD(){val b=CommandBus(project());assertTrue(b.execute(CreateOpeningMutation(opening())) is CommandResult.Committed);assertTrue(b.execute(UpdateOpeningMutation(opening(2.0))) is CommandResult.Committed);assertEquals(2.0,b.snapshot().project.openings.single().offsetAlongWall,0.0);assertTrue(b.execute(CreateCatalogInstanceMutation(item())) is CommandResult.Committed);assertTrue(b.execute(UpdateCatalogInstanceMutation(item().copy(targetWidth=1.0))) is CommandResult.Committed);assertEquals(1.0,b.snapshot().project.catalogInstances.single().targetWidth,0.0);assertTrue(b.execute(DeleteOpeningMutation(ModelId("o"))) is CommandResult.Committed);assertTrue(b.execute(DeleteCatalogInstanceMutation(ModelId("c"))) is CommandResult.Committed)}
 @Test fun invalidBatchRollsBack(){val b=CommandBus(project());assertTrue(b.execute(BatchCommand("bad",listOf(CreateOpeningMutation(opening(4.5)),UpdateWallMutation(wall(5.0))))) is CommandResult.Rejected);assertEquals(0L,b.snapshot().number);assertEquals(4.0,b.snapshot().project.walls.single().axis.lengthMeters,0.0);assertTrue(b.snapshot().project.openings.isEmpty())}
 @Test fun cascadeAndUndoRestoreEntitiesAndGraph(){val cut=OpeningCut(ModelId("o"));val g=(DependencyGraph.empty().admitEdge(DependencyEdge(WallGeometry(ModelId("w")),cut,DependencyKind.HOSTED_GEOMETRY)) as EdgeAdmission.Accepted).graph;val p=project().copy(elements=project().elements+OpeningElement(opening())+CatalogInstanceElement(item()));val b=CommandBus(p,initialDependencyGraph=g);assertTrue(b.execute(DeleteWallCommand(ModelId("w"))) is CommandResult.Committed);assertTrue(b.snapshot().project.elements.isEmpty());assertFalse(b.snapshot().dependencyGraph.containsNode(cut));assertTrue(b.undo() is CommandResult.Committed);assertEquals(1,b.snapshot().project.openings.size);assertEquals(1,b.snapshot().project.catalogInstances.size);assertTrue(b.redo() is CommandResult.Committed)}
 @Test fun gestureCoalescesAndTypedViewsStayDerived(){val b=CommandBus(project());repeat(8){i->assertTrue(b.execute(UpdateWallMutation(wall(4.0+i)),gestureId="g") is CommandResult.Committed)};assertEquals(1,b.undoDepth());assertTrue(b.undo() is CommandResult.Committed);assertEquals(4.0,b.snapshot().project.walls.single().axis.lengthMeters,0.0);val p=project().copy(elements=project().elements+OpeningElement(opening()));assertEquals(1,p.openings.size);assertEquals(0,p.copy(elements=p.elements.filterNot{it is OpeningElement}).openings.size)}
 @Test fun hostAndDimensionValidation(){val b=CommandBus(project());assertTrue(b.execute(CreateOpeningMutation(opening().copy(hostWallId=ModelId("no")))) is CommandResult.Rejected);assertTrue(b.execute(CreateOpeningMutation(opening(4.0))) is CommandResult.Rejected);assertEquals(0,b.snapshot().project.openings.size)}
 @Test fun dependencyCycleBatchRejectedAtomically(){val b=CommandBus(project());val a=EntityProperty(ModelId("a"),PropertyAspect.PARAMETERS);val c=EntityProperty(ModelId("b"),PropertyAspect.PARAMETERS);val cmds=listOf(object:ModelMutation{override val label="e1";override fun apply(p:Project)=p;override fun stage(p:Project,x:TransactionContext):Project{x.admitDependency(DependencyEdge(a,c));return p}},object:ModelMutation{override val label="e2";override fun apply(p:Project)=p;override fun stage(p:Project,x:TransactionContext):Project{x.admitDependency(DependencyEdge(c,a));return p}});assertTrue(b.execute(BatchCommand("cycle",cmds)) is CommandResult.Rejected);assertEquals(0,b.snapshot().dependencyGraph.edgeCount);assertEquals(0L,b.snapshot().number)}
 @Test fun resizeWallDetachesMovedEndWithoutChangingNeighborAndUndoRedo(){
  val neighbor=WallElement(ModelId("w2"),levelId=lvl,axis=WallAxis(Point2(4.0,0.0),Point2(4.0,3.0)),heightMeters=2.7,thicknessMeters=.2)
  val join=WallJoin(ModelId("j"),ModelId("w"),true,ModelId("w2"),false,Point2(4.0,0.0))
  val initial=project().copy(elements=project().elements+neighbor,joins=listOf(join));val bus=CommandBus(initial)
  assertTrue(bus.execute(ResizeWallMutation(ModelId("w"),5.0)) is CommandResult.Committed)
  val resized=bus.snapshot().project
  assertEquals(5.0,resized.walls.first{it.id==ModelId("w")}.axis.lengthMeters,1e-9)
  assertEquals(Point2(4.0,0.0),resized.walls.first{it.id==ModelId("w2")}.axis.start);assertTrue(resized.joins.isEmpty())
  assertTrue(bus.undo() is CommandResult.Committed);assertEquals(initial,bus.snapshot().project)
  assertTrue(bus.redo() is CommandResult.Committed);assertEquals(resized,bus.snapshot().project)
 }

}
