package com.bimob.app.ui.workspace

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import com.bimob.app.editor.CatalogItem
import com.bimob.app.editor.EditorElementKind
import com.bimob.app.editor.EditorSelection
import com.bimob.app.editor.hitTestTypedGeometry
import com.bimob.app.editor.NativeTopologyNode
import com.bimob.app.editor.OpeningItem
import com.bimob.app.editor.resolveMoveWallHit
import com.bimob.app.editor.TypedGeometry
import com.bimob.app.editor.Vec2
import com.bimob.app.editor.WallItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkspaceViewportMathTest {
  @Test fun moveSnapsTranslatedWallEndpointAndReturnsOnlyIncrementalTranslation() {
   val moving=WallItem("moving",emptyList(),0.0,2.7,Vec2(0.0,0.0),Vec2(2.0,0.0),levelId="L")
   val target=WallItem("target",emptyList(),0.0,2.7,Vec2(5.0,0.0),Vec2(5.0,3.0),levelId="L")
   val geometry=TypedGeometry(1,listOf(moving,target),emptyList(),emptyList(),emptyList())
   val context=WorkspaceWallMoveSnapContext("moving",Vec2(1.0,0.0),moving.axisStart,moving.axisEnd)
   val state=WorkspaceDragSnapState(Vec2(1.0,0.0),WorkspaceSnapResult(Vec2(1.0,0.0),WorkspaceSnapKind.NONE),"moving",context)
   val first=updateWorkspaceDragSnap(state,Vec2(3.8,0.0),geometry,100f,24f,24f,6f,true,"L")
   assertEquals(WorkspaceSnapKind.ENDPOINT,first.resolved.kind)
   assertEquals(Vec2(5.0,0.0),first.resolved.point)
   assertEquals(3.0,first.delta.x,1e-9);assertEquals(0.0,first.delta.y,1e-9)
   val second=updateWorkspaceDragSnap(first.state,Vec2(3.9,0.0),geometry,100f,24f,24f,6f,true,"L")
   assertEquals(0.0,second.delta.x,1e-9);assertEquals(3.0,second.state.lastAppliedMoveDelta.x,1e-9)
  }
  @Test fun moveEndpointSnapRespectsActiveLevel() {
   val moving=WallItem("moving",emptyList(),0.0,2.7,Vec2(0.0,0.0),Vec2(2.0,0.0),levelId="L")
   val otherLevel=WallItem("upper",emptyList(),0.0,2.7,Vec2(5.0,0.0),Vec2(5.0,3.0),levelId="UP")
   val geometry=TypedGeometry(1,listOf(moving,otherLevel),emptyList(),emptyList(),emptyList())
   val context=WorkspaceWallMoveSnapContext("moving",Vec2(1.0,0.0),moving.axisStart,moving.axisEnd)
   val state=WorkspaceDragSnapState(Vec2(1.0,0.0),WorkspaceSnapResult(Vec2(1.0,0.0),WorkspaceSnapKind.NONE),"moving",context)
   val update=updateWorkspaceDragSnap(state,Vec2(3.8,0.0),geometry,100f,24f,24f,6f,true,"L")
   assertEquals(WorkspaceSnapKind.NONE,update.resolved.kind)
   assertEquals(2.8,update.delta.x,1e-9)
  }
  @Test fun nonMoveCanvasDragPreservesPendingWallConstruction() {
   assertFalse(shouldClearEndpointPreviewAfterWorldDrag(moveGestureActive=false))
   assertTrue(shouldClearEndpointPreviewAfterWorldDrag(moveGestureActive=true))
  }
 private fun geometry()=TypedGeometry(
  revision=1,
  walls=listOf(WallItem("w1",listOf(Vec2(0.0,0.0),Vec2(4.0,0.0),Vec2(4.0,.2),Vec2(0.0,.2)),0.0,2.7,Vec2(0.0,0.1),Vec2(4.0,0.1))),
  joins=emptyList(),openings=emptyList(),catalog=emptyList()
 )
 private fun longCornerGeometry()=TypedGeometry(
  revision=1,
  walls=listOf(
   WallItem("horizontal",listOf(Vec2(0.0,-.1),Vec2(1000.0,-.1),Vec2(1000.0,.1),Vec2(0.0,.1)),0.0,2.7,Vec2(0.0,0.0),Vec2(1000.0,0.0),levelId="L"),
   WallItem("vertical",listOf(Vec2(-.1,0.0),Vec2(.1,0.0),Vec2(.1,1000.0),Vec2(-.1,1000.0)),0.0,2.7,Vec2(0.0,0.0),Vec2(0.0,1000.0),levelId="L")
  ),joins=emptyList(),openings=emptyList(),catalog=emptyList()
 )
 @Test fun cursorSnapsToEndpointWithinPixelTolerance(){
  val result=snapWorkspaceEndpoint(Vec2(.08,.02),geometry(),100f,12f)
  assertEquals(Vec2(0.0,0.1),result)
 }
 @Test fun cursorRemainsFreeOutsideTolerance(){
  val raw=Vec2(.3,.3)
  assertEquals(raw,snapWorkspaceEndpoint(raw,geometry(),100f,12f))
 }
 @Test fun snapToleranceScalesWithZoom(){
  val raw=Vec2(.05,.05)
  assertEquals(Vec2(0.0,0.1),snapWorkspaceEndpoint(raw,geometry(),100f,12f))
  assertEquals(raw,snapWorkspaceEndpoint(raw,geometry(),300f,12f))
 }
 @Test fun fifteenDpTouchOnWallChoosesCloserEdgeAtAllCameraZooms(){
  for(density in listOf(1.0f,2.75f)){
   val touchPx=15.0*density
   val radiusPx=24.0*density
   for(zoom in listOf(0.1f,1.0f,5.0f)){
    val cornerScreen=Vec2(200.0,200.0)
    val raw=workspaceScreenToWorld(cornerScreen.x+touchPx,cornerScreen.y,400.0,400.0,zoom.toDouble(),0.0,0.0)
    val radiusWorld=snapRadiusWorldMeters(radiusPx.toFloat(),zoom)!!
    assertEquals(touchPx/zoom.toDouble(),raw.x,1e-12)
    assertEquals(0.0,raw.y,1e-12)
    assertEquals(radiusPx/zoom.toDouble(),radiusWorld,0.0)
    val previewSnap=snapWorkspaceCandidate(raw,longCornerGeometry(),zoom,radiusPx.toFloat(),radiusPx.toFloat(),currentLevelId="L")
    assertEquals(WorkspaceSnapKind.EDGE,previewSnap.kind)
    assertEquals(raw.x,previewSnap.point.x,1e-9)
    assertEquals(0.0,previewSnap.point.y,1e-9)
    val operation=beginWallEndpointOperation(Vec2(-1.0,0.0),previewSnap,false)
    val releaseRaw=workspaceScreenToWorld(cornerScreen.x+touchPx,cornerScreen.y,400.0,400.0,zoom.toDouble(),0.0,0.0)
    val releaseSnap=snapWorkspaceCandidate(releaseRaw,longCornerGeometry(),zoom,radiusPx.toFloat(),radiusPx.toFloat(),currentLevelId="L")
    val previewAtRelease=updateWallEndpointOperation(operation,releaseSnap,false).resolvedEndpoint
    val committed=commitWallEndpointOperation(updateWallEndpointOperation(operation,releaseSnap,false))
    assertEquals(previewSnap.point,previewAtRelease)
    assertEquals(previewAtRelease,committed)
   }
  }
 }
 @Test fun invalidCameraDoesNotSnap(){
  val raw=Vec2(.01,.0)
  assertEquals(raw,snapWorkspaceEndpoint(raw,geometry(),0f,12f))
 }
 @Test fun acquiredSnapTargetIsNotMovedByOrthoAndCommitUsesPreviewEndpoint(){
  val start=Vec2(2.03,0.0);val rawRelease=Vec2(2.04,.13)
  val snap=snapWorkspaceCandidate(rawRelease,geometry(),100f,12f)
  assertEquals(WorkspaceSnapKind.EDGE,snap.kind)
  assertEquals(2.04,snap.point.x,1e-9);assertEquals(.1,snap.point.y,1e-9)
  val operation=beginWallEndpointOperation(start,snap,true)
  val previewResolved=operation.resolvedEndpoint
  val updated=updateWallEndpointOperation(operation,snap,true)
  val committedEndpoint=commitWallEndpointOperation(updated)
  assertEquals(snap.point,updated.snapTarget)
  assertEquals(snap.kind,updated.snapKind)
  assertEquals(snap.point,previewResolved)
  assertEquals(previewResolved,committedEndpoint)
  val unsnapped=WorkspaceSnapResult(rawRelease,WorkspaceSnapKind.NONE)
  assertNotEquals(resolveWallEndpoint(start,unsnapped,true),committedEndpoint)
 }
 @Test fun pinchZoomKeepsTheWorldPointUnderCentroid(){
  val before=ViewportTransform(100f,20f,-10f)
  val x=350f;val y=240f;val width=800f;val height=600f
  val worldX=(x-width/2-before.panX)/before.zoom
  val worldY=(height/2-y+before.panY)/before.zoom
  val after=transformViewport(before.zoom,before.panX,before.panY,x,y,0f,0f,2f,width,height)
  assertEquals(x,width/2+after.panX+worldX*after.zoom,.001f)
  assertEquals(y,height/2+after.panY-worldY*after.zoom,.001f)
 }
 @Test fun pinchPanAndZoomApplyTranslationWithoutBreakingBounds(){
  val result=transformViewport(100f,0f,0f,400f,300f,15f,-8f,1.5f,800f,600f)
  assertEquals(150f,result.zoom,.001f)
  assertTrue(result.panX.isFinite()&&result.panY.isFinite())
 }

 @Test fun fartherEndpointLosesWhenEdgeProjectionIsMoreThanFourPixelsCloser(){
  val raw=Vec2(.08,.09)
  val result=snapWorkspaceCandidate(raw,geometry(),100f,24f,24f)
  assertEquals(WorkspaceSnapKind.EDGE,result.kind)
  assertEquals(Vec2(.08,.1),result.point)
 }
 @Test fun endpointTieBoundaryIsStrictAtFourPixels(){
  // Distances are exactly 5px to endpoint and 1px to edge: equality at +4px loses.
  val base=geometry()
  val axisAtZero=base.walls.single().copy(axisStart=Vec2(0.0,0.0),axisEnd=Vec2(4.0,0.0))
  val exactGeometry=base.copy(walls=listOf(axisAtZero))
  val raw=Vec2(kotlin.math.sqrt(24.0)/100.0,.01)
  val result=snapWorkspaceCandidate(raw,exactGeometry,100f,24f,24f)
  assertEquals(WorkspaceSnapKind.EDGE,result.kind)
  assertEquals(Vec2(raw.x,0.0),result.point)
 }
 @Test fun endpointTieBoundaryDistinguishesAdjacentRepresentableDistances(){
  val justBelow=java.lang.Math.nextAfter(5.0,Double.NEGATIVE_INFINITY)
  val justAbove=java.lang.Math.nextAfter(5.0,Double.POSITIVE_INFINITY)
  assertTrue(endpointHasSnapPriority(justBelow,1.0,24.0))
  assertFalse(endpointHasSnapPriority(5.0,1.0,24.0))
  assertFalse(endpointHasSnapPriority(justAbove,1.0,24.0))
 }
 @Test fun endpointWinsWhenWithinFourPixelTie(){
  // Endpoint distance is 2px, nearest edge projection is 1px: 1px difference wins.
  val raw=Vec2(kotlin.math.sqrt(3.0)/100.0,.09)
  val result=snapWorkspaceCandidate(raw,geometry(),100f,24f,24f)
  assertEquals(WorkspaceSnapKind.ENDPOINT,result.kind)
  assertEquals(Vec2(0.0,.1),result.point)
 }
 @Test fun endpointOutsidePriorityRadiusCannotWinEvenWithinTie(){
  val raw=Vec2(kotlin.math.sqrt(3.0)/100.0,.09)
  val result=snapWorkspaceCandidate(raw,geometry(),100f,24f,1f)
  assertEquals(WorkspaceSnapKind.EDGE,result.kind)
  assertEquals(Vec2(raw.x,.1),result.point)
 }
 @Test fun screenWorldTransformsAreExactInversesAfterPanAndZoom(){
  val points=listOf(Vec2(0.0,0.0),Vec2(-3.125,7.75),Vec2(12.0,-4.5))
  for(point in points){
   val screen=workspaceWorldToScreen(point,812.0,604.0,173.0,41.25,-27.5)
   val world=workspaceScreenToWorld(screen.x,screen.y,812.0,604.0,173.0,41.25,-27.5)
   assertEquals(point.x,world.x,1e-12);assertEquals(point.y,world.y,1e-12)
  }
 }
 @Test fun pinchPanAndZoomKeepsPreviousWorldCentroidUnderCurrentCentroid(){
  val before=ViewportTransform(100f,20f,-10f)
  val currentX=360f;val currentY=250f;val deltaX=15f;val deltaY=-8f
  val previousX=currentX-deltaX;val previousY=currentY-deltaY
  val worldX=(previousX-400f-before.panX)/before.zoom
  val worldY=(300f+before.panY-previousY)/before.zoom
  val after=transformViewport(before.zoom,before.panX,before.panY,currentX,currentY,deltaX,deltaY,1.5f,800f,600f)
  assertEquals(currentX,400f+after.panX+worldX*after.zoom,.001f)
  assertEquals(currentY,300f+after.panY-worldY*after.zoom,.001f)
 }
 @Test fun snapHysteresisKeepsActiveWallUntilReleaseRadius(){
  val previous=WorkspaceSnapResult(Vec2(2.0,.1),WorkspaceSnapKind.EDGE,"w1")
  val held=snapWorkspaceCandidate(Vec2(2.0,.35),geometry(),100f,22f,12f,previous,6f)
  assertEquals(WorkspaceSnapKind.EDGE,held.kind);assertEquals("w1",held.wallId)
  assertEquals(.1,held.point.y,1e-9)
  val released=snapWorkspaceCandidate(Vec2(2.0,.39),geometry(),100f,22f,12f,held,6f)
  assertEquals(WorkspaceSnapKind.NONE,released.kind)
 }
 @Test fun endpointPriorityRadiusStillPrefersNearbyEndpoint(){
  val raw=Vec2(.08,.02)
  val endpointPriority=snapWorkspaceCandidate(raw,geometry(),100f,22f,12f)
  val distancePriority=snapWorkspaceCandidate(raw,geometry(),100f,22f,4f)
  assertEquals(WorkspaceSnapKind.ENDPOINT,endpointPriority.kind)
  assertEquals(WorkspaceSnapKind.EDGE,distancePriority.kind)
  assertEquals(Vec2(0.0,.1),endpointPriority.point)
  assertEquals(Vec2(.08,.1),distancePriority.point)
 }
 @Test fun endpointPriorityRadiusControlsCornerAcquisition(){
  val raw=Vec2(.02,.099)
  val widePriorityZone=snapWorkspaceCandidate(raw,geometry(),100f,22f,12f)
  val narrowPriorityZone=snapWorkspaceCandidate(raw,geometry(),100f,22f,1f)
  assertEquals(WorkspaceSnapKind.ENDPOINT,widePriorityZone.kind)
  assertEquals(WorkspaceSnapKind.EDGE,narrowPriorityZone.kind)
  assertEquals(Vec2(0.0,.1),widePriorityZone.point)
  assertEquals(Vec2(.02,.1),narrowPriorityZone.point)
 }
 @Test fun endpointPriorityStillRequiresFourPixelTie(){
  val raw=Vec2(.02,.09)
  val result=snapWorkspaceCandidate(raw,geometry(),100f,22f,16f)
  assertEquals(WorkspaceSnapKind.ENDPOINT,result.kind)
  assertEquals(Vec2(0.0,.1),result.point)
 }
 @Test fun snapCandidateTieBreakIsStableByWallId(){
  val base=geometry();val duplicate=base.walls.single().copy(id="w0")
  val first=snapWorkspaceCandidate(Vec2(0.0,.1),base.copy(walls=base.walls+duplicate),100f,22f)
  val second=snapWorkspaceCandidate(Vec2(0.0,.1),base.copy(walls=listOf(duplicate)+base.walls),100f,22f)
  assertEquals(WorkspaceSnapKind.ENDPOINT,first.kind)
  assertEquals("w0",first.wallId);assertEquals(first,second)
 }
 @Test fun activeWorkspaceHitTestUsesScreenRadiusAfterCameraTransform(){
  val g=geometry();val size=IntSize(800,600);val zoom=100f;val pan=Offset(20f,-15f)
  val screen=workspaceWorldToScreen(Vec2(2.0,.1),800.0,600.0,zoom.toDouble(),pan.x.toDouble(),pan.y.toDouble())
  val hit=hitTestTypedGeometry(Offset(screen.x.toFloat(),screen.y.toFloat()),g,size,zoom,pan,24f)
  assertEquals(EditorSelection(EditorElementKind.WALL,"w1"),hit)
  assertNull(hitTestTypedGeometry(Offset(screen.x.toFloat(),screen.y.toFloat()+40f),g,size,zoom,pan,24f))
 }
 @Test fun repeatedPinchPanZoomDoesNotAccumulateCentroidDrift(){
  var camera=ViewportTransform(90f,12f,-18f)
  repeat(6){index->
   val currentX=310f+index*17f;val currentY=225f-index*9f
   val deltaX=7f-index*2f;val deltaY=-5f+index
   val previousX=currentX-deltaX;val previousY=currentY-deltaY
   val worldX=(previousX-400f-camera.panX)/camera.zoom
   val worldY=(300f+camera.panY-previousY)/camera.zoom
   val next=transformViewport(camera.zoom,camera.panX,camera.panY,currentX,currentY,deltaX,deltaY,1.12f,800f,600f)
   assertEquals(currentX,400f+next.panX+worldX*next.zoom,.002f)
   assertEquals(currentY,300f+next.panY-worldY*next.zoom,.002f)
   camera=next
  }
 }
 @Test fun endpointAAndBHitTestingSelectsNearestNodeWithoutCrossSelection(){
  val a=NativeTopologyNode("endpoint-A",0.0,0.0,1,listOf("wall-a"));val b=NativeTopologyNode("endpoint-B",4.0,0.0,1,listOf("wall-a"))
  assertEquals(a,nearestTopologyNodeHit(Vec2(.2,0.0),listOf(a,b),100f,32f))
  assertEquals(b,nearestTopologyNodeHit(Vec2(3.8,0.0),listOf(a,b),100f,32f))
  assertEquals(null,nearestTopologyNodeHit(Vec2(2.0,0.0),listOf(a,b),100f,32f))
 }
 @Test fun enlargedNodeHitAreaRemainsIndependentFromGeometricSnapTolerance(){
  val node=NativeTopologyNode("node-a",1.0,2.0,1,listOf("wall-a"))
  assertEquals(node,nearestTopologyNodeHit(Vec2(1.30,2.0),listOf(node),100f,32f))
  assertEquals(null,nearestTopologyNodeHit(Vec2(1.33,2.0),listOf(node),100f,32f))
  assertEquals(node,nearestTopologyNodeHit(Vec2(1.30,2.0),listOf(node),50f,32f))
  assertEquals(null,nearestTopologyNodeHit(Vec2(1.30,2.0),listOf(node),200f,32f))
  val raw=Vec2(1.30,2.0);assertEquals(raw,snapWorkspaceEndpoint(raw,geometry(),100f,12f))
 }
 @Test fun invalidNodeHitInputsDoNotSelect(){
  val node=NativeTopologyNode("node-a",1.0,2.0,1,listOf("wall-a"))
  assertEquals(null,nearestTopologyNodeHit(Vec2(1.0,2.0),listOf(node),0f,16f))
 }

 @Test fun cursorSnapsToInteriorWallAxisForTJunction(){
  val result=snapWorkspaceEndpoint(Vec2(2.03,.12),geometry(),100f,12f)
  assertEquals(Vec2(2.03,.1),result)
 }
 @Test fun interiorWallSnapRespectsPixelTolerance(){
  val raw=Vec2(2.0,.3)
  assertEquals(raw,snapWorkspaceEndpoint(raw,geometry(),100f,12f))
 }

 @Test fun snapExcludesWallBeingMovedAndInvalidatesItsPreviousTarget(){
  val g=geometry();val raw=Vec2(.03,.02)
  val self=snapWorkspaceCandidate(raw,g,100f,22f)
  assertEquals(WorkspaceSnapKind.ENDPOINT,self.kind);assertEquals("w1",self.wallId)
  val excluded=snapWorkspaceCandidate(raw,g,100f,22f,previousSnap=self,excludeWallId="w1")
  assertEquals(WorkspaceSnapKind.NONE,excluded.kind);assertEquals(raw,excluded.point);assertNull(excluded.wallId)
 }
 @Test fun movingWallDeltaUsesResolvedSnapPointsRatherThanRawDragDelta(){
  val previous=Vec2(1.0,.1);val next=Vec2(2.0,.1)
  assertEquals(Vec2(1.0,0.0),resolvedWorldDragDelta(previous,next))
  val release=Vec2(2.02,.16);val snapped=Vec2(2.0,.1)
  assertNotEquals(resolvedWorldDragDelta(previous,release),resolvedWorldDragDelta(previous,snapped))
 }
 @Test fun zeroAndSubEpsilonResolvedDeltasDoNotStartWallMove(){
  assertFalse(shouldApplyWorldDragDelta(Vec2(0.0,0.0)))
  assertFalse(shouldApplyWorldDragDelta(Vec2(1e-10,0.0)))
  assertTrue(shouldApplyWorldDragDelta(Vec2(1e-8,0.0)))
 }

 @Test fun clearedWorkspaceSnapDropsStaleTarget(){
  val cleared=clearedWorkspaceSnap()
  assertEquals(WorkspaceSnapKind.NONE,cleared.kind)
  assertNull(cleared.wallId)
  assertEquals(Vec2(0.0,0.0),cleared.point)
 }
 @Test fun pointerUpSnapIsAuthoritativeOverStaleLastMovePreview(){
  val start=Vec2(0.0,0.0);val oldPreview=WorkspaceSnapResult(Vec2(2.0,.1),WorkspaceSnapKind.EDGE,"host-a")
  val operation=beginWallEndpointOperation(start,oldPreview,false);val tapTarget=WorkspaceSnapResult(Vec2(3.0,.1),WorkspaceSnapKind.EDGE,"host-b")
  assertEquals(tapTarget.point,commitWallEndpointOperation(operation,tapTarget,true))
 }
 @Test fun hitTestingUsesSameWorldPointAfterRepeatedPanZoom(){
  var camera=ViewportTransform(90f,12f,-18f)
  repeat(4){i->camera=transformViewport(camera.zoom,camera.panX,camera.panY,350f+i*8,245f-i*5,6f,-4f,1.1f,800f,600f)}
  val world=Vec2(2.0,0.0);val screen=workspaceWorldToScreen(world,800.0,600.0,camera.zoom.toDouble(),camera.panX.toDouble(),camera.panY.toDouble())
  val inverse=workspaceScreenToWorld(screen.x.toDouble(),screen.y.toDouble(),800.0,600.0,camera.zoom.toDouble(),camera.panX.toDouble(),camera.panY.toDouble())
  assertEquals(world.x,inverse.x,1e-10);assertEquals(world.y,inverse.y,1e-10)
  val screenOffset=Offset(screen.x.toFloat(),screen.y.toFloat())
  assertEquals(EditorSelection(EditorElementKind.WALL,"w1"),hitTestTypedGeometry(screenOffset,geometry(),IntSize(800,600),camera.zoom,Offset(camera.panX,camera.panY),24f))
 }

 @Test fun finalPointerUpPositionIsResolvedAndItsSnapDeltaIsApplied(){
  val previousSnap=WorkspaceSnapResult(Vec2(1.0,.1),WorkspaceSnapKind.EDGE,"w1")
  val state=WorkspaceDragSnapState(Vec2(1.0,.1),previousSnap)
  val finalRaw=Vec2(2.02,.16)
  val update=updateWorkspaceDragSnap(state,finalRaw,geometry(),100f,12f,12f,6f,true)
  assertEquals(WorkspaceSnapKind.EDGE,update.resolved.kind)
  assertEquals("w1",update.resolved.wallId)
  assertEquals(2.02,update.resolved.point.x,1e-9)
  assertEquals(.1,update.resolved.point.y,1e-9)
  assertEquals(Vec2(1.02,0.0),update.delta)
  assertEquals(update.resolved.point,update.state.lastResolvedPoint)
 }

 @Test fun snapCandidatesAndPreviousSnapAreRestrictedToActiveLevel(){
  val base=geometry().walls.single()
  val otherLevel=base.copy(id="a-other-level",levelId="level-2")
  val activeLevel=base.copy(id="z-active-level",levelId="level-1")
  val multiLevel=geometry().copy(walls=listOf(otherLevel,activeLevel))
  val staleOtherLevel=WorkspaceSnapResult(Vec2(0.0,.1),WorkspaceSnapKind.ENDPOINT,"a-other-level")
  val result=snapWorkspaceCandidate(
   Vec2(0.0,.1),multiLevel,100f,22f,12f,
   previousSnap=staleOtherLevel,currentLevelId="level-1"
  )
  assertEquals(WorkspaceSnapKind.ENDPOINT,result.kind)
  assertEquals("z-active-level",result.wallId)
 }

 @Test fun moveHitSelectionAndSnapExclusionUseTheSameDensityScaledTarget(){
  val size=IntSize(800,600)
  val pan=Offset.Zero
  val zoom=1f
  val screen=Offset(450f,110f) // 10px from wall-1 and 30px from wall-2.
  val walls=TypedGeometry(
   revision=1,
   walls=listOf(
    WallItem("wall-1",listOf(Vec2(0.0,199.9),Vec2(100.0,199.9),Vec2(100.0,200.1),Vec2(0.0,200.1)),0.0,2.7,Vec2(0.0,200.0),Vec2(100.0,200.0)),
    WallItem("wall-2",listOf(Vec2(0.0,159.9),Vec2(100.0,159.9),Vec2(100.0,160.1),Vec2(0.0,160.1)),0.0,2.7,Vec2(0.0,160.0),Vec2(100.0,160.0))
   ),
   joins=emptyList(),openings=emptyList(),catalog=emptyList()
  )
  for(density in listOf(1f,2f,3f)){
   val radiusPx=24f*density
   val resolved=resolveMoveWallHit(screen,walls,size,zoom,pan,radiusPx,true)
   val expectedWallId=if(density==1f)"wall-1" else "wall-2"
   assertEquals(EditorSelection(EditorElementKind.WALL,expectedWallId),resolved.selection)
   assertEquals(expectedWallId,resolved.excludeWallId)
   val movedWall=walls.walls.single{it.id==expectedWallId}
   val targetPoints=listOf(movedWall.axisStart,Vec2(50.0,movedWall.axisStart.y))
   for(target in targetPoints){
    val initial=WorkspaceSnapResult(target,WorkspaceSnapKind.NONE)
    val dragState=WorkspaceDragSnapState(target,initial,resolved.excludeWallId)
    val update=updateWorkspaceDragSnap(dragState,target,walls,zoom,radiusPx,radiusPx,6f*density,true)
    assertTrue("density="+density+", moved="+expectedWallId+", chosen="+update.resolved.wallId,update.resolved.wallId!=expectedWallId)
   }
  }
 }

 @Test fun moveHitMissLeavesSelectionAndExclusionEmpty(){
  val empty=TypedGeometry(1,emptyList(),emptyList(),emptyList(),emptyList())
  val result=resolveMoveWallHit(Offset(100f,100f),empty,IntSize(800,600),72f,Offset.Zero,72f,true)
  assertNull(result.selection)
  assertNull(result.excludeWallId)
  val disabled=resolveMoveWallHit(Offset(400f,300f),geometry(),IntSize(800,600),100f,Offset.Zero,72f,false)
  assertNull(disabled.selection)
  assertNull(disabled.excludeWallId)
 }

 @Test fun moveHitOnOpeningOrCatalogDoesNotExcludeUnderlyingWall(){
  val host=WallItem("host",listOf(Vec2(0.0,-.1),Vec2(4.0,-.1),Vec2(4.0,.1),Vec2(0.0,.1)),0.0,2.7,Vec2(0.0,0.0),Vec2(4.0,0.0))
  val opening=OpeningItem("door",Vec2(2.0,0.0),2.0,1.0,2.1,0.0,0.0,4.0,"host","DOOR")
  val openingGeometry=TypedGeometry(1,listOf(host),emptyList(),listOf(opening),emptyList())
  val openingHit=resolveMoveWallHit(Offset(400f,200f),openingGeometry,IntSize(400,400),100f,Offset.Zero,24f,true)
  assertEquals(EditorSelection(EditorElementKind.OPENING,"door"),openingHit.selection)
  assertNull(openingHit.excludeWallId)

  val catalog=CatalogItem("desk",Vec2(2.0,0.0),0.0,.4,.4,.8,0.0,false,"")
  val catalogGeometry=TypedGeometry(1,listOf(host),emptyList(),emptyList(),listOf(catalog))
  val catalogHit=resolveMoveWallHit(Offset(400f,200f),catalogGeometry,IntSize(400,400),100f,Offset.Zero,24f,true)
  assertEquals(EditorSelection(EditorElementKind.CATALOG,"desk"),catalogHit.selection)
  assertNull(catalogHit.excludeWallId)
 }
}

