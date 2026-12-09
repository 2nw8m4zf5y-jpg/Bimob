package com.bimob.app.editor
import androidx.lifecycle.ViewModel
import com.bimob.app.core.nativebridge.NativeEngineBridge
import com.bimob.app.core.nativebridge.RenderGeometryBuffer
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.hypot
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
internal interface NativeEditorEngine {
 fun createSession():Long
 fun createSession(projectId:String,projectName:String):Long=createSession()
 fun destroySession(handle:Long);fun dispatch(handle:Long,json:String):String
 fun export(handle:Long):RenderGeometryBuffer;fun importSnapshot(handle:Long,json:String):String
 fun snapshot(handle:Long):String;fun topology(handle:Long):String
 fun beginGesture(handle:Long,id:String):Boolean;fun commitGesture(handle:Long,id:String):Boolean;fun cancelGesture(handle:Long,id:String):Boolean
}
private object JniNativeEditorEngine:NativeEditorEngine {
 override fun createSession()=NativeEngineBridge.createSession()
 override fun createSession(projectId:String,projectName:String)=NativeEngineBridge.createSessionWithIdentity(projectId,projectName)
 override fun destroySession(handle:Long)=NativeEngineBridge.destroySession(handle)
 override fun dispatch(handle:Long,json:String)=NativeEngineBridge.dispatchCommandJson(handle,json)
 override fun export(handle:Long)=NativeEngineBridge.exportRenderGeometry(handle)
 override fun snapshot(handle:Long)=NativeEngineBridge.exportCanonicalSnapshot(handle)
 override fun topology(handle:Long)=NativeEngineBridge.exportWallTopologyJson(handle)
 override fun importSnapshot(handle:Long,json:String)=NativeEngineBridge.importCanonicalSnapshot(handle,json)
 override fun beginGesture(handle:Long,id:String)=NativeEngineBridge.beginGesture(handle,id)
 override fun commitGesture(handle:Long,id:String)=NativeEngineBridge.commitGesture(handle,id)
 override fun cancelGesture(handle:Long,id:String)=NativeEngineBridge.cancelGesture(handle,id)
}
enum class EditorElementKind { WALL,OPENING,CATALOG }
data class EditorSelection(val kind:EditorElementKind,val id:String)
data class OpeningRenderInfo(val kind:String,val hostWallId:String)
data class CatalogPreset(val assetId:String,val label:String,val category:String,val width:Double,val depth:Double,val height:Double) {
 companion object {
  val TABLE=CatalogPreset("furniture.table.basic","Стол","furniture",1.2,0.7,0.75)
  val BED=CatalogPreset("furniture.bed.single","Кровать","furniture",2.0,0.9,0.55)
  val DOUBLE_BED=CatalogPreset("furniture.bed.double","Двуспальная кровать","furniture",2.0,1.6,0.55)
  val SOFA=CatalogPreset("furniture.sofa.3seat","Диван","furniture",2.1,0.9,0.85)
  val WARDROBE=CatalogPreset("furniture.wardrobe.standard","Шкаф","furniture",1.2,0.6,2.1)
  val TOILET=CatalogPreset("plumbing.toilet.floor","Унитаз","plumbing",0.7,0.4,0.75)
  val SINK=CatalogPreset("plumbing.sink.basic","Раковина","plumbing",0.6,0.5,0.85)
  val BATH=CatalogPreset("plumbing.bath.standard","Ванна","plumbing",1.7,0.75,0.6)
  val SHOWER=CatalogPreset("plumbing.shower.standard","Душ","plumbing",0.9,0.9,2.1)
  val DOOR=CatalogPreset("opening.door.single","Дверь","openings",0.9,0.0,2.1)
  val DOUBLE_DOOR=CatalogPreset("opening.door.double","Двустворчатая дверь","openings",1.6,0.0,2.1)
  val WINDOW=CatalogPreset("opening.window.standard","Окно","openings",1.2,0.9,1.2)
  val WIDE_WINDOW=CatalogPreset("opening.window.wide","Широкое окно","openings",2.0,0.9,1.4)
  val all=listOf(DOOR,DOUBLE_DOOR,WINDOW,WIDE_WINDOW,BED,DOUBLE_BED,SOFA,TABLE,WARDROBE,TOILET,SINK,BATH,SHOWER)
 }
}
data class NativeTopologyNode(val id:String,val xMeters:Double,val yMeters:Double,val degree:Int,val wallIds:List<String>)
data class NativeTopologyGraph(val revision:Long,val snapToleranceMeters:Double,val nodes:List<NativeTopologyNode>){
 companion object { fun decode(raw:String):NativeTopologyGraph {
  val json=JSONObject(raw);check(json.optBoolean("ok")){json.optString("error","Native topology export failed safely.")}
  val revision=json.getLong("revision");require(revision>=0L)
  val tolerance=json.getDouble("snapToleranceMeters");require(tolerance.isFinite()&&tolerance>=0.0)
  val array=json.getJSONArray("nodes");val nodes=ArrayList<NativeTopologyNode>(array.length());val ids=HashSet<String>()
  for(i in 0 until array.length()){val item=array.getJSONObject(i);val id=item.getString("id");require(id.isNotBlank()&&ids.add(id))
   val x=item.getDouble("xMeters");val y=item.getDouble("yMeters");require(x.isFinite()&&y.isFinite())
   val degree=item.getInt("degree");require(degree>=0);val walls=item.getJSONArray("wallIds");val wallIds=List(walls.length()){walls.getString(it).also{wallId->require(wallId.isNotBlank())}}
   nodes+=NativeTopologyNode(id,x,y,degree,wallIds)
  }
  return NativeTopologyGraph(revision,tolerance,nodes)
 }}
}
data class CanvasCamera(val zoom:Float=72f,val panX:Float=0f,val panY:Float=0f)
data class NativeEditorState(val geometry:RenderGeometryBuffer?=null,val typedGeometry:TypedGeometry?=null,val canUndo:Boolean=false,val canRedo:Boolean=false,
 val error:String?=null,val projectId:String="",val selection:EditorSelection?=null,val openingInfo:Map<String,OpeningRenderInfo> = emptyMap(),val isImporting:Boolean=false,val isExporting:Boolean=false,val topology:NativeTopologyGraph?=null,val activeLevelId:String="")
class NativeEditorViewModel internal constructor(private val engine:NativeEditorEngine):ViewModel() {
 constructor():this(JniNativeEditorEngine)
 private var handle=engine.createSession();private var levelId=""
 private val snapshotIoMutex=Mutex();private val snapshotRequestLock=Any();private val nativeSessionLock=Any();private var requestGeneration=0L;private var activeGestureId:String?=null;private var pendingSnapshotExports=0;private var pendingSnapshotImports=0
 private val mutableState=MutableStateFlow(NativeEditorState())
 val state:StateFlow<NativeEditorState> = mutableState.asStateFlow()
 private val mutableCamera=MutableStateFlow(CanvasCamera())
 val camera:StateFlow<CanvasCamera> = mutableCamera.asStateFlow()
 fun setCamera(zoom:Float,panX:Float,panY:Float){
  if(!zoom.isFinite()||!panX.isFinite()||!panY.isFinite())return
  mutableCamera.value=CanvasCamera(zoom.coerceIn(12f,240f),panX.coerceIn(-100000f,100000f),panY.coerceIn(-100000f,100000f))
 }
 init{check(handle!=0L){"Native engine could not create a session."}}
 fun resetProject(projectId:String,projectName:String){
  require(projectId.isNotBlank()&&projectName.isNotBlank()) { "Project identity and name must not be blank." }
  if(mutableState.value.projectId==projectId&&levelId.isNotEmpty())return
  synchronized(snapshotRequestLock){requestGeneration++}
  synchronized(nativeSessionLock){
   if(mutableState.value.projectId==projectId&&levelId.isNotEmpty())return@synchronized
   activeGestureId?.let{runCatching{engine.cancelGesture(handle,it)}}
   activeGestureId=null
   if(handle!=0L)engine.destroySession(handle)
   handle=engine.createSession(projectId,projectName.trim())
   check(handle!=0L){"Native engine could not create an identified session."}
   levelId="level-"+UUID.randomUUID().toString()
   val r=engine.dispatch(handle,"""{"type":"CreateLevel","id":"$levelId","name":"Level 1","elevationMeters":0,"heightMeters":3}""")
   if(!isOk(r)){levelId="";publishError(errorFrom(r));return@synchronized};refresh(projectId)
  }
 }
 fun exportProjectSnapshot():String=synchronized(nativeSessionLock){val session=handle;if(session==0L)error("Native session is closed.");engine.snapshot(session)}

 fun exportProjectSnapshotAsync(onResult:(Result<String>)->Unit){
  val generation=synchronized(snapshotRequestLock){
   pendingSnapshotExports++;mutableState.value=mutableState.value.copy(isExporting=true,error=null);requestGeneration
  }
  viewModelScope.launch{
   val result=runCatching{
    snapshotIoMutex.withLock{
     if(synchronized(snapshotRequestLock){requestGeneration!=generation})error("Project session changed before snapshot export.")
     withContext(Dispatchers.IO){synchronized(nativeSessionLock){
      if(synchronized(snapshotRequestLock){requestGeneration!=generation})error("Project session changed before snapshot export.")
      val session=handle;if(session==0L)error("Native session is closed.");engine.snapshot(session)
     }}
    }
   }
   val finalResult=synchronized(snapshotRequestLock){
    pendingSnapshotExports=(pendingSnapshotExports-1).coerceAtLeast(0)
    mutableState.value=mutableState.value.copy(isExporting=pendingSnapshotExports>0)
    if(requestGeneration==generation)result else Result.failure(IllegalStateException("Project session changed before snapshot export completed."))
   }
   onResult(finalResult)
  }
 }

 fun openProjectSnapshotAsync(json:String,onResult:(Boolean)->Unit){
  val generation=synchronized(snapshotRequestLock){
   pendingSnapshotImports++;mutableState.value=mutableState.value.copy(isImporting=true,error=null);requestGeneration
  }
  viewModelScope.launch{
   val result=runCatching{
    snapshotIoMutex.withLock{
     if(synchronized(snapshotRequestLock){requestGeneration!=generation})false
     else withContext(Dispatchers.IO){synchronized(nativeSessionLock){
      if(synchronized(snapshotRequestLock){requestGeneration!=generation})false else openProjectSnapshot(json)
     }}
    }
   }
   if(result.isFailure)publishError(result.exceptionOrNull()?.message?:"Canonical snapshot import failed safely.")
   val accepted=synchronized(snapshotRequestLock){
    pendingSnapshotImports=(pendingSnapshotImports-1).coerceAtLeast(0)
    mutableState.value=mutableState.value.copy(isImporting=pendingSnapshotImports>0)
    requestGeneration==generation&&result.getOrDefault(false)
   }
   onResult(accepted)
  }
 }
 fun openProjectSnapshot(json:String):Boolean = synchronized(nativeSessionLock) {
  val snapshot=try{JSONObject(json)}catch(e:Exception){publishError(e.message?:"Invalid canonical snapshot JSON.");return@synchronized false}
  val pid=snapshot.optString("projectId").takeIf{it.isNotBlank()}
  val levels=snapshot.optJSONArray("levels")
  val importedLevel=levels?.optJSONObject(0)?.optString("id")?.takeIf{it.isNotBlank()}
  if(pid==null||importedLevel==null){
   publishError("Canonical snapshot is missing projectId or a level.")
   return false
  }
  val r=engine.importSnapshot(handle,json)
  if(!isOk(r)){publishError(errorFrom(r));return@synchronized false}
  levelId=importedLevel
  mutableState.value=mutableState.value.copy(selection=null)
  refresh(pid)
  return mutableState.value.projectId==pid && mutableState.value.geometry!=null
 }
 fun closeAndReset(){
  synchronized(snapshotRequestLock){requestGeneration++}
  synchronized(nativeSessionLock){
   cancelActiveGesture();activeGestureId=null
   if(handle!=0L)engine.destroySession(handle)
   handle=engine.createSession();levelId=""
   synchronized(snapshotRequestLock){mutableState.value=NativeEditorState(isImporting=pendingSnapshotImports>0,isExporting=pendingSnapshotExports>0)}
  }
 }
 fun createWall(sx:Double,sy:Double,ex:Double,ey:Double,thicknessMeters:Double=0.2,anchor:String="ОСЬ"):Boolean{
  if(levelId.isBlank()){publishError("Сначала создайте проект с активным уровнем.");return false}
  if(!listOf(sx,sy,ex,ey,thicknessMeters).all{it.isFinite()}){publishError("Координаты и толщина стены должны быть конечными числами.");return false}
  val length=hypot(ex-sx,ey-sy)
  if(!length.isFinite()||length<0.05){publishError("Длина стены должна быть не менее 0,05 м.");return false}
  if(thicknessMeters<=0.01||thicknessMeters>5.0){publishError("Толщина стены должна быть > 0,01 и <= 5,0 м.");return false}
  val offset=when(anchor.uppercase()){"НАРУЖ"->thicknessMeters/2.0;"ВНУТР"->-thicknessMeters/2.0;else->0.0}
  val nx=-(ey-sy)/length;val ny=(ex-sx)/length
  val ax=sx+nx*offset;val ay=sy+ny*offset;val bx=ex+nx*offset;val by=ey+ny*offset
      val wallId="wall-${UUID.randomUUID()}"
  mutableState.value=mutableState.value.copy(error=null)
  mutate("""{"type":"CreateWall","autoJoin":true,"id":"$wallId","levelId":"$levelId","startX":$ax,"startY":$ay,"endX":$bx,"endY":$by,"heightMeters":2.7,"thicknessMeters":$thicknessMeters}""")
  return mutableState.value.error==null
 }
 fun createRoom(x:Double,y:Double,width:Double,depth:Double,thicknessMeters:Double=0.2,anchor:String="ОСЬ"):Boolean{
  if(levelId.isBlank()){publishError("Сначала создайте проект с активным уровнем.");return false}
  if(!listOf(x,y,width,depth,thicknessMeters).all{it.isFinite()}||width<0.05||depth<0.05||thicknessMeters<=0.01||thicknessMeters>5.0){publishError("Параметры комнаты недопустимы.");return false}
  val points=listOf(Vec2(x,y),Vec2(x+width,y),Vec2(x+width,y+depth),Vec2(x,y+depth),Vec2(x,y))
  val offset=when(anchor.uppercase()){"НАРУЖ"->thicknessMeters/2.0;"ВНУТР"->-thicknessMeters/2.0;else->0.0}
  val wallIds=ArrayList<String>(4);val axisStarts=ArrayList<Vec2>(4);val axisEnds=ArrayList<Vec2>(4);val commands=ArrayList<String>(8)
  for(idx in 0 until 4){
   val a=points[idx];val b=points[idx+1];val len=hypot(b.x-a.x,b.y-a.y);val nx=-(b.y-a.y)/len;val ny=(b.x-a.x)/len
   val start=Vec2(a.x+nx*offset,a.y+ny*offset);val end=Vec2(b.x+nx*offset,b.y+ny*offset);val id="wall-${UUID.randomUUID()}"
   wallIds+=id;axisStarts+=start;axisEnds+=end
   commands+="""{"type":"CreateWall","id":"$id","levelId":"$levelId","startX":${start.x},"startY":${start.y},"endX":${end.x},"endY":${end.y},"heightMeters":2.7,"thicknessMeters":$thicknessMeters}"""
  }
  // Axis-anchored room corners are durable endpoint joins in the same native Batch.
  // Non-axis offsets intentionally remain unjoined until a dedicated room-anchor contract exists.
  if(anchor.uppercase()=="ОСЬ"){
   for(idx in 0 until 4){
    val next=(idx+1)%4;val point=axisEnds[idx];val nextStart=axisStarts[next]
    if(hypot(point.x-nextStart.x,point.y-nextStart.y)<=1e-9){
     commands+="""{"type":"CreateWallJoin","id":"join-${UUID.randomUUID()}","wallA":"${wallIds[idx]}","endA":true,"wallB":"${wallIds[next]}","endB":false,"x":${point.x},"y":${point.y}}"""
    }
   }
  }
  mutableState.value=mutableState.value.copy(error=null)
  mutate("""{"type":"Batch","commands":[${commands.joinToString(",")}]}""")
  return mutableState.value.error==null
 }
 fun createOpening(kind:String,x:Double,y:Double,widthOverride:Double?=null,heightOverride:Double?=null,sillOverride:Double?=null):Boolean{
  require(kind=="DOOR"||kind=="WINDOW");val g=mutableState.value.typedGeometry?:return false
  var best=.35;var host:WallItem?=null;var along=0.0;var length=0.0
  g.walls.forEach{wall->val dx=wall.axisEnd.x-wall.axisStart.x;val dy=wall.axisEnd.y-wall.axisStart.y
   val len=hypot(dx,dy);if(len<=1e-6)return@forEach
   val t=(((x-wall.axisStart.x)*dx+(y-wall.axisStart.y)*dy)/(len*len)).coerceIn(0.0,1.0)
   val d=hypot(x-wall.axisStart.x-t*dx,y-wall.axisStart.y-t*dy)
   if(d<best){best=d;host=wall;along=t*len;length=len}
  }
  val wall=host?:return false;val width=widthOverride?:if(kind=="DOOR")0.9 else 1.2
  if(!width.isFinite()||width<=0.0||length<width+.02)return false
  val offset=(along-width/2).coerceIn(.01,length-width-.01)
  val height=heightOverride?:if(kind=="DOOR")2.1 else 1.2;val sill=sillOverride?:if(kind=="DOOR")0.0 else .9
  mutate("""{"type":"CreateOpening","id":"opening-${UUID.randomUUID()}","hostWallId":"${wall.id}","openingKind":"$kind","offsetAlongWallMeters":$offset,"widthMeters":$width,"heightMeters":$height,"sillHeightMeters":$sill}""")
  return mutableState.value.error==null
 }
 fun createCatalog(p:CatalogPreset,x:Double,y:Double,rotation:Double){
  mutate("""{"type":"CreateCatalogInstance","id":"catalog-${UUID.randomUUID()}","assetId":"${p.assetId}","category":"${p.category}","levelId":"$levelId","x":$x,"y":$y,"rotationRadians":$rotation,"widthMeters":${p.width},"depthMeters":${p.depth},"heightMeters":${p.height}}""")
 }
 fun selectAt(x:Double,y:Double){
  val g=mutableState.value.typedGeometry?:return
  for(item in g.catalog.asReversed()){
   val dx=x-item.center.x;val dy=y-item.center.y;val a=item.rotationRadians
   val lx=dx*cos(a)+dy*sin(a);val ly=-dx*sin(a)+dy*cos(a)
   if(abs(lx)<=item.width/2&&abs(ly)<=item.depth/2){select(EditorSelection(EditorElementKind.CATALOG,item.id));return}
  }
  for(item in g.openings.asReversed()){
   val wall=g.walls.firstOrNull{it.id==item.hostWallId}?:continue
   val dx=wall.axisEnd.x-wall.axisStart.x;val dy=wall.axisEnd.y-wall.axisStart.y;val len=hypot(dx,dy)
   if(len<=1e-9)continue
   val ux=dx/len;val uy=dy/len
   val ax=item.center.x-ux*item.width/2;val ay=item.center.y-uy*item.width/2
   val bx=item.center.x+ux*item.width/2;val by=item.center.y+uy*item.width/2
   val vx=bx-ax;val vy=by-ay;val l2=vx*vx+vy*vy
   val t=if(l2<=1e-12)0.0 else (((x-ax)*vx+(y-ay)*vy)/l2).coerceIn(0.0,1.0)
   if(hypot(x-ax-t*vx,y-ay-t*vy)<=maxOf(item.width/2,.35)){select(EditorSelection(EditorElementKind.OPENING,item.id));return}
  }
  var chosen:String?=null;var best=.3
  g.walls.forEach{w->val dx=w.axisEnd.x-w.axisStart.x;val dy=w.axisEnd.y-w.axisStart.y;val l2=dx*dx+dy*dy
   if(l2<=1e-12)return@forEach;val t=(((x-w.axisStart.x)*dx+(y-w.axisStart.y)*dy)/l2).coerceIn(0.0,1.0)
   val d=hypot(x-w.axisStart.x-t*dx,y-w.axisStart.y-t*dy);if(d<best){best=d;chosen=w.id}
  }
  select(chosen?.let{EditorSelection(EditorElementKind.WALL,it)})
 }
 fun deleteSelection(){val s=mutableState.value.selection?:return
  val type=when(s.kind){EditorElementKind.WALL->"DeleteWall";EditorElementKind.OPENING->"DeleteOpening";EditorElementKind.CATALOG->"DeleteCatalogInstance"}
  mutate("""{"type":"$type","id":"${s.id}"}""");if(mutableState.value.error==null)select(null)
 }
 fun selectElement(s:EditorSelection?){select(s)}
 private fun select(s:EditorSelection?){mutableState.value=mutableState.value.copy(selection=s)}
 fun moveWall(id:String,dx:Double,dy:Double):Boolean{if(!dx.isFinite()||!dy.isFinite()){publishError("Move delta must be finite.");return false};if(dx==0.0&&dy==0.0)return true;return mutateResult("""{"type":"MoveWall","id":"$id","deltaX":$dx,"deltaY":$dy}""")}
 fun detachWall(id:String):Boolean=mutateResult("""{"type":"DetachWall","id":"$id"}""")
 fun moveElement(kind:EditorElementKind,id:String,dx:Double,dy:Double){
  if(!dx.isFinite()||!dy.isFinite()||(dx==0.0&&dy==0.0))return
  val g=mutableState.value.typedGeometry?:return
  when(kind){
   EditorElementKind.WALL->mutate("""{"type":"MoveWall","id":"$id","deltaX":$dx,"deltaY":$dy}""")
   EditorElementKind.OPENING->{val item=g.openings.firstOrNull{it.id==id}?:return;val wall=g.walls.firstOrNull{it.id==item.hostWallId}?:return
    val ax=wall.axisEnd.x-wall.axisStart.x;val ay=wall.axisEnd.y-wall.axisStart.y;val len=hypot(ax,ay);if(len<=1e-9)return
    val delta=(dx*ax+dy*ay)/len;val offset=(item.offsetAlongWall+delta).coerceIn(0.0,(len-item.width).coerceAtLeast(0.0))
    mutate("""{"type":"UpdateOpening","id":"$id","offsetAlongWallMeters":$offset,"widthMeters":${item.width},"heightMeters":${item.height},"sillHeightMeters":${item.sill}}""")
   }
   EditorElementKind.CATALOG->{val item=g.catalog.firstOrNull{it.id==id}?:return
    mutate("""{"type":"UpdateCatalogInstance","id":"$id","x":${item.center.x+dx},"y":${item.center.y+dy},"widthMeters":${item.width},"depthMeters":${item.depth},"heightMeters":${item.height}}""")
   }
  }
 }
 fun rotateElement(selection:EditorSelection,deltaRadians:Double){
  if(!deltaRadians.isFinite()||deltaRadians==0.0)return
  val g=mutableState.value.typedGeometry?:return
  when(selection.kind){
   EditorElementKind.WALL->{val wall=g.walls.firstOrNull{it.id==selection.id}?:return;val cx=(wall.axisStart.x+wall.axisEnd.x)/2;val cy=(wall.axisStart.y+wall.axisEnd.y)/2
    fun rotate(p:Vec2):Vec2{val x=p.x-cx;val y=p.y-cy;return Vec2(cx+x*cos(deltaRadians)-y*sin(deltaRadians),cy+x*sin(deltaRadians)+y*cos(deltaRadians))}
    val a=rotate(wall.axisStart);val b=rotate(wall.axisEnd)
    mutate("""{"type":"RotateWall","id":"${selection.id}","startX":${a.x},"startY":${a.y},"endX":${b.x},"endY":${b.y}}""")
   }
   EditorElementKind.OPENING->publishError("Проём сохраняет ориентацию своей стены.")
   EditorElementKind.CATALOG->{val item=g.catalog.firstOrNull{it.id==selection.id}?:return
    mutate("""{"type":"UpdateCatalogInstance","id":"${item.id}","x":${item.center.x},"y":${item.center.y},"widthMeters":${item.width},"depthMeters":${item.depth},"heightMeters":${item.height},"rotationRadians":${item.rotationRadians+deltaRadians}}""")
   }
  }
 }

 internal fun resizeCatalogGrip(item:CatalogItem,preview:CatalogGripPreview){
  if(!listOf(preview.center.x,preview.center.y,preview.width,preview.depth).all{it.isFinite()}||preview.width !in 0.05..50.0||preview.depth !in 0.05..50.0)return
  if(preview.width==item.width&&preview.depth==item.depth&&preview.center==item.center)return
  mutate("""{"type":"UpdateCatalogInstance","id":"${item.id}","x":${preview.center.x},"y":${preview.center.y},"widthMeters":${preview.width},"depthMeters":${preview.depth},"heightMeters":${item.height},"rotationRadians":${item.rotationRadians}}""")
 }
 fun resizeWallEndpoint(id:String,moveStart:Boolean,x:Double,y:Double){
  if(!listOf(x,y).all{it.isFinite()})return
  val wall=mutableState.value.typedGeometry?.walls?.firstOrNull{it.id==id}?:return
  val fixed=if(moveStart)wall.axisEnd else wall.axisStart
  val start=if(moveStart)Vec2(x,y)else fixed
  val end=if(moveStart)fixed else Vec2(x,y)
  if(hypot(end.x-start.x,end.y-start.y)<0.05){publishError("Длина стены должна быть не менее 0,05 м.");return}
  mutate("""{"type":"RotateWall","id":"$id","startX":${start.x},"startY":${start.y},"endX":${end.x},"endY":${end.y}}""")
 }
 fun updateSelectedProperty(field:String,value:Double){
  if(!value.isFinite()){publishError("Размер должен быть конечным числом.");return}
  val s=mutableState.value.selection?:return
  val g=mutableState.value.typedGeometry?:return
  when(s.kind){
   EditorElementKind.WALL->{
    val wall=g.walls.firstOrNull{it.id==s.id}?:return
    when(field){
     "length"->{if(value<0.05){publishError("Длина стены должна быть не менее 0,05 м.");return};mutate("""{"type":"ResizeWall","id":"${wall.id}","lengthMeters":$value}""")}
     "height"->{if(value<=0.0){publishError("Высота стены должна быть положительной.");return};mutate("""{"type":"UpdateWallHeight","id":"${wall.id}","heightMeters":$value}""")}
     "thickness"->{if(value<=0.01||value>5.0){publishError("Ширина стены должна быть > 0,01 и <= 5,0 м.");return};mutate("""{"type":"UpdateWallThickness","id":"${wall.id}","thicknessMeters":$value}""")}
     "elevation"->{if(levelId.isBlank()){publishError("У стены не найден уровень.");return};mutate("""{"type":"MoveLevel","id":"$levelId","elevationMeters":$value}""")}
    }
   }
   EditorElementKind.OPENING->{
    val item=g.openings.firstOrNull{it.id==s.id}?:return
    val width=if(field=="width")value else item.width
    val height=if(field=="height")value else item.height
    val sill=if(field=="sill")value else item.sill
    val offset=if(field=="offset")value else item.offsetAlongWall
    if(width<=0||height<=0||sill<0||offset<0||offset+width>item.hostAxisLength){publishError("Размер проёма выходит за допустимые границы стены.");return}
    mutate("""{"type":"UpdateOpening","id":"${item.id}","offsetAlongWallMeters":$offset,"widthMeters":$width,"heightMeters":$height,"sillHeightMeters":$sill}""")
   }
   EditorElementKind.CATALOG->{
    val item=g.catalog.firstOrNull{it.id==s.id}?:return
    val width=if(field=="width")value else item.width
    val depth=if(field=="depth")value else item.depth
    val height=if(field=="height")value else item.height
    val rotation=if(field=="rotation")Math.toRadians(value) else item.rotationRadians
    if(width<=0||depth<=0||height<=0){publishError("Габариты объекта должны быть положительными.");return}
    mutate("""{"type":"UpdateCatalogInstance","id":"${item.id}","x":${item.center.x},"y":${item.center.y},"widthMeters":$width,"depthMeters":$depth,"heightMeters":$height,"rotationRadians":$rotation}""")
   }
  }
 }
 fun resizeElement(selection:EditorSelection,factor:Double){
  if(!factor.isFinite()||factor<=0.0||factor==1.0)return
  val g=mutableState.value.typedGeometry?:return
  when(selection.kind){
   EditorElementKind.WALL->{val wall=g.walls.firstOrNull{it.id==selection.id}?:return;val length=hypot(wall.axisEnd.x-wall.axisStart.x,wall.axisEnd.y-wall.axisStart.y);mutate("""{"type":"ResizeWall","id":"${wall.id}","lengthMeters":${length*factor}}""")}
   EditorElementKind.OPENING->{val item=g.openings.firstOrNull{it.id==selection.id}?:return;val width=item.width*factor;val height=item.height*factor;val offset=(item.offsetAlongWall+item.width/2-width/2).coerceIn(0.0,(item.hostAxisLength-width).coerceAtLeast(0.0));mutate("""{"type":"UpdateOpening","id":"${item.id}","offsetAlongWallMeters":$offset,"widthMeters":$width,"heightMeters":$height,"sillHeightMeters":${item.sill}}""")}
   EditorElementKind.CATALOG->{val item=g.catalog.firstOrNull{it.id==selection.id}?:return;mutate("""{"type":"UpdateCatalogInstance","id":"${item.id}","x":${item.center.x},"y":${item.center.y},"widthMeters":${item.width*factor},"depthMeters":${item.depth*factor},"heightMeters":${item.height*factor}}""")}
  }
 }
 fun beginGesture():String?=synchronized(nativeSessionLock){if(activeGestureId!=null)return@synchronized null;val id="gesture-"+UUID.randomUUID().toString();if(handle!=0L&&engine.beginGesture(handle,id)){activeGestureId=id;id}else null}
 fun commitGesture(id:String):Boolean=synchronized(nativeSessionLock){
  if(activeGestureId!=id)return@synchronized false
  try{val committed=engine.commitGesture(handle,id);if(committed){activeGestureId=null;refresh(mutableState.value.projectId);true}else{publishError("Native gesture commit failed.");false}}
  catch(e:Exception){publishError(e.message?:"Native gesture commit failed safely.");false}
  catch(e:LinkageError){publishError(e.message?:"Native gesture commit linkage failed safely.");false}
 }
 fun cancelGesture(id:String):Boolean=synchronized(nativeSessionLock){
  if(activeGestureId!=id)return@synchronized false
  try{val cancelled=engine.cancelGesture(handle,id);if(cancelled){activeGestureId=null;refresh(mutableState.value.projectId);true}else{publishError("Native gesture cancellation failed.");false}}
  catch(e:Exception){publishError(e.message?:"Native gesture cancellation failed safely.");false}
  catch(e:LinkageError){publishError(e.message?:"Native gesture cancellation linkage failed safely.");false}
 }
 fun cancelActiveGesture():Boolean=activeGestureId?.let(::cancelGesture)?:true
 fun undo():Boolean=history("Undo");fun redo():Boolean=history("Redo")
 private fun history(t:String):Boolean=synchronized(nativeSessionLock){if(handle==0L)return@synchronized false;mutableState.value=mutableState.value.copy(error=null);val r=engine.dispatch(handle,"""{"type":"$t"}""");if(isOk(r)){refresh(mutableState.value.projectId);mutableState.value.error==null}else{publishError(errorFrom(r));false}}
 private fun mutate(c:String){mutateResult(c)}
 private fun mutateResult(c:String):Boolean=synchronized(nativeSessionLock){try{if(handle==0L){publishError("Native session is closed.");return@synchronized false};mutableState.value=mutableState.value.copy(error=null);val r=engine.dispatch(handle,c);if(isOk(r)){refresh(mutableState.value.projectId);mutableState.value.error==null}else{publishError(errorFrom(r));false}}catch(e:Exception){publishError(e.message?:"Native command failed safely.");false}catch(e:LinkageError){publishError(e.message?:"Native command linkage failed safely.");false}}
 private fun refresh(projectId:String){try{
  val g=engine.export(handle);val topology=NativeTopologyGraph.decode(engine.topology(handle));check(g.revision==topology.revision){"Native render/topology revision mismatch: ${g.revision} vs ${topology.revision}."};val snap=engine.snapshot(handle);val h=engine.dispatch(handle,"""{"type":"HistoryState"}""")
  val info=mutableMapOf<String,OpeningRenderInfo>()
  val catalogInfo=mutableMapOf<String,CatalogRenderInfo>()
  val wallLevelIds=mutableMapOf<String,String>()
   val preciseWallAxes=mutableMapOf<String,Pair<Vec2,Vec2>>()
  val elements=JSONObject(snap).optJSONArray("elements")?:JSONArray()
  for(i in 0 until elements.length()){
   val element=elements.optJSONObject(i)?:continue
   val id=element.optString("id")
   when(element.optString("kind")){
    "wall"->{
      val wallLevel=element.optString("levelId");if(id.isNotBlank()&&wallLevel.isNotBlank())wallLevelIds[id]=wallLevel
      val axis=element.getJSONObject("axis");val start=axis.getJSONObject("start");val end=axis.getJSONObject("end")
      val startPoint=Vec2(start.getDouble("xMeters"),start.getDouble("yMeters"));val endPoint=Vec2(end.getDouble("xMeters"),end.getDouble("yMeters"))
      require(startPoint.x.isFinite()&&startPoint.y.isFinite()&&endPoint.x.isFinite()&&endPoint.y.isFinite()) { "Canonical wall axis contains non-finite coordinates." }
      require(id.isNotBlank()&&preciseWallAxes.put(id,startPoint to endPoint)==null) { "Canonical snapshot contains a blank or duplicate wall ID." }
     }
    "opening"->{val host=element.optString("hostWallId");val kind=element.optString("openingKind");if(id.isNotBlank()&&host.isNotBlank()&&kind.isNotBlank())info[id]=OpeningRenderInfo(kind,host)}
    "catalogInstance"->{val host=element.optString("hostWallId");val asset=element.optString("assetId");val category=element.optString("category");if(id.isNotBlank())catalogInfo[id]=CatalogRenderInfo(host,asset,category)}
   }
  }
  val history=JSONObject(h)
  val sel=mutableState.value.selection?.takeIf{when(it.kind){EditorElementKind.WALL->g.wallIds.contains(it.id);EditorElementKind.OPENING->g.openingIds.contains(it.id);EditorElementKind.CATALOG->g.catalogInstanceIds.contains(it.id)}}
  synchronized(snapshotRequestLock){
   mutableState.value=NativeEditorState(g,GeometryMapper.map(g,info,catalogInfo,wallLevelIds,preciseWallAxes),history.optBoolean("canUndo"),history.optBoolean("canRedo"),projectId=projectId,selection=sel,openingInfo=info,isImporting=pendingSnapshotImports>0,isExporting=pendingSnapshotExports>0,topology=topology,activeLevelId=levelId)
  }
 }catch(e:Exception){publishError(e.message?:"BGR1 export failed.")}catch(e:LinkageError){publishError(e.message?:"Native geometry export linkage failed safely.")}}
 private fun isOk(s:String)=runCatching{JSONObject(s).optBoolean("ok")}.getOrDefault(false)
 private fun errorFrom(s:String)=runCatching{JSONObject(s).optString("error").takeIf{it.isNotBlank()}}.getOrNull()?:"Native command rejected."
 private fun publishError(s:String){mutableState.value=mutableState.value.copy(error=s)}
 fun close(){
  synchronized(snapshotRequestLock){requestGeneration++}
  synchronized(nativeSessionLock){cancelActiveGesture();activeGestureId=null;if(handle!=0L){engine.destroySession(handle);handle=0L}}
 }
 override fun onCleared(){close();super.onCleared()}
}
