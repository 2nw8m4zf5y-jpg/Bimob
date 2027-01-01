package com.bimob.app.editor

// Legacy viewport math retained only as regression-test support while the active
// AutoCadWorkspaceScreen uses WorkspaceViewportMath. No Android UI calls this file.
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.IntSize
import kotlin.math.*

internal data class WorldPoint(val x:Double,val y:Double)
internal enum class SnapKind { ENDPOINT, EDGE, ORTHO, GRID, NONE }
internal data class SnapResult(val point:WorldPoint,val kind:SnapKind,val target:WorldPoint?=null)
internal data class EndpointPreview(val wallId:String,val moveStart:Boolean,val point:WorldPoint)
internal data class TransformPreviewState(val kind:EditorElementKind,val id:String,val dx:Double=0.0,val dy:Double=0.0,val rotationRadians:Double=0.0,val scaleFactor:Double=1.0)

internal fun transformWallPreview(wall:WallItem,tp:TransformPreviewState):List<Vec2>{
 val dx=wall.axisEnd.x-wall.axisStart.x;val dy=wall.axisEnd.y-wall.axisStart.y;val length=hypot(dx,dy);if(length<=1e-9)return wall.corners
 val ux=dx/length;val uy=dy/length;val vx=-uy;val vy=ux;val cx=(wall.axisStart.x+wall.axisEnd.x)/2;val cy=(wall.axisStart.y+wall.axisEnd.y)/2;val co=cos(tp.rotationRadians);val si=sin(tp.rotationRadians)
 return wall.corners.map{p->val along=(p.x-wall.axisStart.x)*ux+(p.y-wall.axisStart.y)*uy;val across=(p.x-wall.axisStart.x)*vx+(p.y-wall.axisStart.y)*vy;val x=wall.axisStart.x+ux*along*tp.scaleFactor+vx*across;val y=wall.axisStart.y+uy*along*tp.scaleFactor+vy*across;Vec2(cx+(x-cx)*co-(y-cy)*si+tp.dx,cy+(x-cx)*si+(y-cy)*co+tp.dy)}
}

internal fun worldToScreen(p:WorldPoint,size:Size,scale:Float,pan:Offset):Offset {
 if(!p.x.isFinite()||!p.y.isFinite()||!scale.isFinite()||scale<=0f||!pan.x.isFinite()||!pan.y.isFinite())return Offset.Zero
 val x=size.width/2.0+pan.x.toDouble()+p.x*scale.toDouble()
 val y=size.height/2.0+pan.y.toDouble()-p.y*scale.toDouble()
 if(!x.isFinite()||!y.isFinite())return Offset.Zero
 return Offset(x.coerceIn(-1.0e7,1.0e7).toFloat(),y.coerceIn(-1.0e7,1.0e7).toFloat())
}
internal fun screenToWorld(p:Offset,size:IntSize,scale:Float,pan:Offset):WorldPoint {
 if(!p.x.isFinite()||!p.y.isFinite()||!scale.isFinite()||scale<=0f||!pan.x.isFinite()||!pan.y.isFinite())return WorldPoint(Double.NaN,Double.NaN)
 val x=(p.x.toDouble()-size.width/2.0-pan.x.toDouble())/scale.toDouble()
 val y=(size.height/2.0+pan.y.toDouble()-p.y.toDouble())/scale.toDouble()
 return if(x.isFinite()&&y.isFinite())WorldPoint(x,y) else WorldPoint(Double.NaN,Double.NaN)
}
internal fun wallAxisDistance(point:WorldPoint,wall:WallItem):Double{
 val dx=wall.axisEnd.x-wall.axisStart.x;val dy=wall.axisEnd.y-wall.axisStart.y;val l2=dx*dx+dy*dy
 if(l2<=1e-12)return Double.POSITIVE_INFINITY
 val t=((point.x-wall.axisStart.x)*dx+(point.y-wall.axisStart.y)*dy)/l2
 val tc=t.coerceIn(0.0,1.0);return hypot(point.x-wall.axisStart.x-tc*dx,point.y-wall.axisStart.y-tc*dy)
}
internal fun previewJoinCorners(host:WallItem,newStart:WorldPoint,newEnd:WorldPoint,joint:WorldPoint,newThickness:Double):List<Vec2>?{
 val adx=host.axisEnd.x-host.axisStart.x;val ady=host.axisEnd.y-host.axisStart.y;val al=hypot(adx,ady)
 val bdx=newEnd.x-newStart.x;val bdy=newEnd.y-newStart.y;val bl=hypot(bdx,bdy)
 if(al<=1e-9||bl<=1e-9)return null
 val au=Vec2(adx/al,ady/al);val bu=Vec2(bdx/bl,bdy/bl);val an=Vec2(-au.y,au.x);val bn=Vec2(-bu.y,bu.x)
 val den=au.x*bu.y-au.y*bu.x;if(abs(den)<1e-10)return null
 val hostThickness=hypot(host.corners[0].x-host.corners[3].x,host.corners[0].y-host.corners[3].y)
 val points=mutableListOf<Vec2>()
 for(sa in listOf(-1.0,1.0))for(sb in listOf(-1.0,1.0)){
  val p=Vec2(joint.x+an.x*hostThickness*.5*sa,joint.y+an.y*hostThickness*.5*sa)
  val q=Vec2(joint.x+bn.x*newThickness*.5*sb,joint.y+bn.y*newThickness*.5*sb)
  val t=((q.x-p.x)*bu.y-(q.y-p.y)*bu.x)/den
  points+=Vec2(p.x+t*au.x,p.y+t*au.y)
 }
 val miterLimit=2.0*max(hostThickness,newThickness);val clamped=points.map{p->val dx=p.x-joint.x;val dy=p.y-joint.y;val d=hypot(dx,dy);if(d>miterLimit&&d>1e-12)Vec2(joint.x+dx*miterLimit/d,joint.y+dy*miterLimit/d)else p}
 val cx=clamped.map{it.x}.average();val cy=clamped.map{it.y}.average()
 return clamped.sortedBy{atan2(it.y-cy,it.x-cx)}
}
internal fun offsetCrosshairScreen(finger:Offset,offsetPx:Float)=Offset(finger.x,finger.y-offsetPx)
internal fun offsetCrosshairWorld(finger:Offset,offsetPx:Float,size:IntSize,zoom:Float,pan:Offset)=screenToWorld(offsetCrosshairScreen(finger,offsetPx),size,zoom,pan)
internal fun hitWallEndpoint(screen:Offset,wall:WallItem,size:IntSize,zoom:Float,pan:Offset,radiusPx:Float):EndpointPreview?{
 val a=worldToScreen(WorldPoint(wall.axisStart.x,wall.axisStart.y),Size(size.width.toFloat(),size.height.toFloat()),zoom,pan)
 val b=worldToScreen(WorldPoint(wall.axisEnd.x,wall.axisEnd.y),Size(size.width.toFloat(),size.height.toFloat()),zoom,pan)
 val da=(screen-a).getDistance();val db=(screen-b).getDistance()
 return when{da<=radiusPx&&da<=db->EndpointPreview(wall.id,true,WorldPoint(wall.axisStart.x,wall.axisStart.y));db<=radiusPx->EndpointPreview(wall.id,false,WorldPoint(wall.axisEnd.x,wall.axisEnd.y));else->null}
}
internal fun wallEndpointPreviewCorners(wall:WallItem,moveStart:Boolean,point:WorldPoint):List<Vec2>{
 val start=if(moveStart)point else WorldPoint(wall.axisStart.x,wall.axisStart.y)
 val end=if(moveStart)WorldPoint(wall.axisEnd.x,wall.axisEnd.y)else point
 val dx=end.x-start.x;val dy=end.y-start.y;val len=hypot(dx,dy);if(len<1e-9)return wall.corners
 val half=hypot(wall.corners[0].x-wall.corners[3].x,wall.corners[0].y-wall.corners[3].y)/2
 val nx=-dy/len*half;val ny=dx/len*half
 return listOf(Vec2(start.x+nx,start.y+ny),Vec2(end.x+nx,end.y+ny),Vec2(end.x-nx,end.y-ny),Vec2(start.x-nx,start.y-ny))
}
internal fun snapPoint(p:WorldPoint,anchor:WorldPoint?,g:TypedGeometry?,size:IntSize,zoom:Float,pan:Offset,thresholdPx:Float,ortho:Boolean,excludeWallId:String?=null,gridStep:Double=.1):SnapResult{
 if(!p.x.isFinite()||!p.y.isFinite()||!zoom.isFinite()||zoom<=0f)return SnapResult(p,SnapKind.NONE)
 val screenSize=Size(size.width.toFloat(),size.height.toFloat())
 val rawScreen=worldToScreen(p,screenSize,zoom,pan)
 val walls=g?.walls?.filter{it.id!=excludeWallId}.orEmpty()
 if(anchor!=null){
  val dx=p.x-anchor.x;val dy=p.y-anchor.y;val len=hypot(dx,dy)
  if(len>1e-9){
   val dirs=listOf(0.0,PI/2,PI,-PI/2)
   val angle=atan2(dy,dx);val nearestDir=dirs.minBy{abs(atan2(sin(angle-it),cos(angle-it)))}
   val locked=WorldPoint(anchor.x+cos(nearestDir)*len,anchor.y+sin(nearestDir)*len)
   if(ortho){
    val lockedScreen=worldToScreen(locked,screenSize,zoom,pan)
    var bestEndpoint:WorldPoint?=null;var bestEndpointDist=thresholdPx
    walls.forEach{w->listOf(w.axisStart,w.axisEnd).forEach{ep->
     val epWorld=WorldPoint(ep.x,ep.y);val epScreen=worldToScreen(epWorld,screenSize,zoom,pan)
     val along=if(nearestDir==0.0||nearestDir==PI)abs(ep.y-anchor.y) else abs(ep.x-anchor.x)
     val d=(epScreen-rawScreen).getDistance()
     if(along*zoom<=8f&&d<bestEndpointDist){bestEndpointDist=d;bestEndpoint=epWorld}
    }}
    bestEndpoint?.let{return SnapResult(it,SnapKind.ENDPOINT,it)}
    // Intersections of the locked horizontal/vertical ray with existing wall axes.
    var bestIntersection:WorldPoint?=null;var bestIntersectionDist=thresholdPx
    walls.forEach{w->
     val ax=w.axisStart.x;val ay=w.axisStart.y;val bx=w.axisEnd.x;val by=w.axisEnd.y
     val wx=bx-ax;val wy=by-ay
     val den=cos(nearestDir)*wy-sin(nearestDir)*wx
     if(abs(den)>1e-10){
      val t=((ax-anchor.x)*wy-(ay-anchor.y)*wx)/den
      val u=((ax-anchor.x)*sin(nearestDir)-(ay-anchor.y)*cos(nearestDir))/den
      if(t>=0&&u in 0.0..1.0){
       val hit=WorldPoint(anchor.x+cos(nearestDir)*t,anchor.y+sin(nearestDir)*t)
       val d=(worldToScreen(hit,screenSize,zoom,pan)-rawScreen).getDistance()
       if(d<bestIntersectionDist){bestIntersectionDist=d;bestIntersection=hit}
      }
     }
    }
    bestIntersection?.let{return SnapResult(it,SnapKind.EDGE,it)}
    // A locked ray may be collinear with an existing wall axis. In that case
    // the ray/segment determinant is zero, so project onto the segment instead
    // of silently falling through to ORTHO.
    var bestCollinear:WorldPoint?=null;var bestCollinearDist=thresholdPx
    walls.forEach{w->
     val ax=w.axisStart.x;val ay=w.axisStart.y;val bx=w.axisEnd.x;val by=w.axisEnd.y
     val wx=bx-ax;val wy=by-ay;val wallLen2=wx*wx+wy*wy
     if(wallLen2>1e-12){
      val rayX=cos(nearestDir);val rayY=sin(nearestDir)
      val cross=rayX*wy-rayY*wx
      val offsetCross=(ax-anchor.x)*rayY-(ay-anchor.y)*rayX
      if(abs(cross)<=1e-10&&abs(offsetCross)<=8.0/zoom){
       val t=((p.x-ax)*wx+(p.y-ay)*wy)/wallLen2
       val clamped=t.coerceIn(0.0,1.0)
       val projected=WorldPoint(ax+wx*clamped,ay+wy*clamped)
       val along=(projected.x-anchor.x)*rayX+(projected.y-anchor.y)*rayY
       if(along>=-1e-9){
        val d=(worldToScreen(projected,screenSize,zoom,pan)-rawScreen).getDistance()
        if(d<bestCollinearDist){bestCollinearDist=d;bestCollinear=projected}
       }
      }
     }
    }
    bestCollinear?.let{return SnapResult(it,SnapKind.EDGE,it)}
    if(gridStep>0){
     val q=if(nearestDir==0.0||nearestDir==PI)WorldPoint(round(locked.x/gridStep)*gridStep,anchor.y)else WorldPoint(anchor.x,round(locked.y/gridStep)*gridStep)
     if((worldToScreen(q,screenSize,zoom,pan)-rawScreen).getDistance()<=thresholdPx)return SnapResult(q,SnapKind.GRID,q)
    }
    return SnapResult(locked,SnapKind.ORTHO,locked)
   }
  }
 }
 var nearest:WorldPoint?=null;var best=thresholdPx
 walls.forEach{w->listOf(w.axisStart,w.axisEnd).forEach{ep->
  val s=worldToScreen(WorldPoint(ep.x,ep.y),screenSize,zoom,pan);val d=(s-rawScreen).getDistance()
  if(d<best){best=d;nearest=WorldPoint(ep.x,ep.y)}
 }}
 nearest?.let{return SnapResult(it,SnapKind.ENDPOINT,it)}
 var edge:WorldPoint?=null;best=thresholdPx
 walls.forEach{w->
  val a=worldToScreen(WorldPoint(w.axisStart.x,w.axisStart.y),screenSize,zoom,pan);val b=worldToScreen(WorldPoint(w.axisEnd.x,w.axisEnd.y),screenSize,zoom,pan)
  val dx=b.x-a.x;val dy=b.y-a.y;val l2=dx*dx+dy*dy
  if(l2>1e-9){val t=((rawScreen.x-a.x)*dx+(rawScreen.y-a.y)*dy)/l2
   if(t in 0f..1f){val projected=Offset(a.x+t*dx,a.y+t*dy);val d=(projected-rawScreen).getDistance()
    if(d<best){best=d;edge=screenToWorld(projected,size,zoom,pan)}
   }
  }
 }
 edge?.let{return SnapResult(it,SnapKind.EDGE,it)}
 if(anchor!=null){
  val dx=p.x-anchor.x;val dy=p.y-anchor.y;val len=hypot(dx,dy)
  if(len>1e-9){val angle=atan2(dy,dx);val dirs=listOf(0.0,PI/2,PI,-PI/2);val nearestDir=dirs.minBy{abs(atan2(sin(angle-it),cos(angle-it)))}
   val error=abs(atan2(sin(angle-nearestDir),cos(angle-nearestDir)))
   if(error<=Math.toRadians(5.0)){val snapped=WorldPoint(anchor.x+cos(nearestDir)*len,anchor.y+sin(nearestDir)*len);return SnapResult(snapped,SnapKind.ORTHO,snapped)}
  }
 }
 if(gridStep>0){val q=WorldPoint(round(p.x/gridStep)*gridStep,round(p.y/gridStep)*gridStep);val d=(worldToScreen(q,screenSize,zoom,pan)-rawScreen).getDistance();if(d<=thresholdPx)return SnapResult(q,SnapKind.GRID,q)}
 return SnapResult(p,SnapKind.NONE)
}

internal fun editPropertyDialogTitle(field:String):String = when(field){
 "Длина","Длина (м)"->"Изменить длину (м)"
 "Ширина","Ширина (м)"->"Изменить ширину (м)"
 "Высота","Высота (м)"->"Изменить высоту (м)"
 "Отметка"->"Изменить отметку от пола (м)"
 "Подоконник"->"Изменить высоту подоконника (м)"
 "Положение"->"Изменить положение (м)"
 "Глубина"->"Изменить глубину (м)"
 "Поворот"->"Изменить угол поворота (°)"
 else->"Изменить $field"
}

internal fun compactInspectorLabel(kind:EditorElementKind,field:String):String = when(kind){
 EditorElementKind.WALL->when(field){"Длина" ,"Длина (м)"->"Д:";"Ширина","Ширина (м)"->"Ш:";"Высота","Высота (м)"->"В:";"Отметка"->"О:";else->field}
 EditorElementKind.OPENING->when(field){"Ширина"->"Ш:";"Высота"->"В:";"Подоконник"->"П:";"Положение"->"С:";else->field}
 EditorElementKind.CATALOG->when(field){"Ширина"->"Ш:";"Глубина"->"Г:";"Высота"->"В:";"Поворот"->"∠:";else->field}
}
