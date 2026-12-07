package com.bimob.app.ui.workspace

import com.bimob.app.editor.NativeTopologyNode
import com.bimob.app.editor.TypedGeometry
import com.bimob.app.editor.Vec2
import com.bimob.app.editor.WallItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkspaceViewportMathTest {
 private fun geometry()=TypedGeometry(
  revision=1,
  walls=listOf(WallItem("w1",listOf(Vec2(0.0,0.0),Vec2(4.0,0.0),Vec2(4.0,.2),Vec2(0.0,.2)),0.0,2.7,Vec2(0.0,0.1),Vec2(4.0,0.1))),
  joins=emptyList(),openings=emptyList(),catalog=emptyList()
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
 @Test fun invalidCameraDoesNotSnap(){
  val raw=Vec2(.01,.0)
  assertEquals(raw,snapWorkspaceEndpoint(raw,geometry(),0f,12f))
 }
 @Test fun orthogonalPreviewAndCommitUseTheSameEndpoint(){
  val start=Vec2(1.0,2.0);val candidate=Vec2(5.0,7.0)
  assertEquals(Vec2(5.0,2.0),resolveWallEndpoint(start,candidate,true))
  assertEquals(Vec2(5.0,7.0),resolveWallEndpoint(start,candidate,false))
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

 @Test fun nodeHitAreaIsIndependentFromGeometricSnapTolerance(){
  val node=NativeTopologyNode("node-a",1.0,2.0,1,listOf("wall-a"))
  assertEquals(node,nearestTopologyNodeHit(Vec2(1.15,2.0),listOf(node),100f,16f))
  assertEquals(null,nearestTopologyNodeHit(Vec2(1.17,2.0),listOf(node),100f,16f))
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

}
