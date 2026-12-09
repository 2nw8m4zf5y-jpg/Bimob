package com.bimob.app.editor

import com.bimob.app.core.nativebridge.RenderGeometryBuffer
import org.junit.Assert.*
import org.json.JSONObject
import org.junit.Test
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.IntSize
import kotlin.math.hypot

class NativeEditorViewModelTest {
 @Test fun editPropertyDialogTitlesUseCorrectRussianCasesAndUnits(){
  assertEquals("Изменить длину (м)",editPropertyDialogTitle("Длина"))
  assertEquals("Изменить длину (м)",editPropertyDialogTitle("Длина (м)"))
  assertEquals("Изменить ширину (м)",editPropertyDialogTitle("Ширина"))
  assertEquals("Изменить ширину (м)",editPropertyDialogTitle("Ширина (м)"))
  assertEquals("Изменить высоту (м)",editPropertyDialogTitle("Высота"))
  assertEquals("Изменить высоту (м)",editPropertyDialogTitle("Высота (м)"))
  assertEquals("Изменить отметку от пола (м)",editPropertyDialogTitle("Отметка"))
  assertEquals("Изменить высоту подоконника (м)",editPropertyDialogTitle("Подоконник"))
  assertEquals("Изменить положение (м)",editPropertyDialogTitle("Положение"))
  assertEquals("Изменить глубину (м)",editPropertyDialogTitle("Глубина"))
  assertEquals("Изменить угол поворота (°)",editPropertyDialogTitle("Поворот"))
 }
 @Test fun compactPropertyLabelsMatchCadNotation(){
  assertEquals("Д:",compactInspectorLabel(EditorElementKind.WALL,"Длина"))
  assertEquals("Д:",compactInspectorLabel(EditorElementKind.WALL,"Длина (м)"))
  assertEquals("Ш:",compactInspectorLabel(EditorElementKind.WALL,"Ширина"))
  assertEquals("Ш:",compactInspectorLabel(EditorElementKind.WALL,"Ширина (м)"))
  assertEquals("В:",compactInspectorLabel(EditorElementKind.WALL,"Высота"))
  assertEquals("В:",compactInspectorLabel(EditorElementKind.WALL,"Высота (м)"))
  assertEquals("О:",compactInspectorLabel(EditorElementKind.WALL,"Отметка"))
  assertEquals("Ш:",compactInspectorLabel(EditorElementKind.OPENING,"Ширина"))
  assertEquals("В:",compactInspectorLabel(EditorElementKind.OPENING,"Высота"))
  assertEquals("П:",compactInspectorLabel(EditorElementKind.OPENING,"Подоконник"))
  assertEquals("С:",compactInspectorLabel(EditorElementKind.OPENING,"Положение"))
  assertEquals("Ш:",compactInspectorLabel(EditorElementKind.CATALOG,"Ширина"))
  assertEquals("Г:",compactInspectorLabel(EditorElementKind.CATALOG,"Глубина"))
  assertEquals("В:",compactInspectorLabel(EditorElementKind.CATALOG,"Высота"))
  assertEquals("∠:",compactInspectorLabel(EditorElementKind.CATALOG,"Поворот"))
 }
 private data class Model(
  val levels:MutableList<String> = mutableListOf(),
  val walls:MutableList<String> = mutableListOf(),
  val openings:MutableMap<String,Pair<String,String>> = mutableMapOf(),
  val catalogs:MutableList<String> = mutableListOf()
 )
 private class FakeEngine:NativeEditorEngine {
  var next=1L;var destroyed=0;var revision=1L;var gesture:String?=null
  val wallAxes=mutableMapOf<String,Pair<Vec2,Vec2>>()
  var model=Model();val undo=mutableListOf<Model>();val redo=mutableListOf<Model>();val commands=mutableListOf<String>()
  var snapshotCallCount=0;var snapshotEntered:CountDownLatch?=null;var snapshotRelease:CountDownLatch?=null;var snapshotCompleted:CountDownLatch?=null;var importedSnapshot:String?=null;var failWallDispatchWithLinkageError=false;var failMoveWallDispatch=false;var failGestureCommit=false;var failGestureCancel=false;var topologyRevisionOffset=0L;val initialIdentities=mutableListOf<Pair<String,String>>()
  private fun copy(m:Model)=Model(m.levels.toMutableList(),m.walls.toMutableList(),m.openings.toMutableMap(),m.catalogs.toMutableList())
  private fun id(j:String)=JSONObject(j).optString("id")
  private fun field(j:String,k:String)=JSONObject(j).optString(k)
  override fun createSession()=next++
  override fun createSession(projectId:String,projectName:String):Long{initialIdentities+=projectId to projectName;return createSession()}
  override fun destroySession(handle:Long){destroyed++}
  override fun dispatch(handle:Long,json:String):String {
   commands+=json
   if(failWallDispatchWithLinkageError&&json.contains("CreateWall"))throw UnsatisfiedLinkError("simulated missing JNI symbol")
   if(failMoveWallDispatch&&json.contains("\"type\":\"MoveWall\""))return """{"ok":false,"error":"simulated MoveWall rejection"}"""
    when {
     json.contains("\"type\":\"Batch\"")->{undo+=copy(model);val batch=JSONObject(json).getJSONArray("commands");for(i in 0 until batch.length()){val command=batch.getJSONObject(i);when(command.optString("type")){"CreateLevel"->model.levels+=command.optString("id");"CreateWall"->model.walls+=command.optString("id");"CreateOpening"->model.openings[command.optString("id")]=command.optString("hostWallId") to command.optString("openingKind");"CreateCatalogInstance"->model.catalogs+=command.optString("id")}};redo.clear();revision++}
     json.contains("CreateLevel")-> {undo+=copy(model);model.levels+=id(json);redo.clear();revision++}
     json.contains("CreateWall")-> {undo+=copy(model);val command=JSONObject(json);val wallId=id(json);model.walls+=wallId;wallAxes[wallId]=Vec2(command.optDouble("startX"),command.optDouble("startY")) to Vec2(command.optDouble("endX"),command.optDouble("endY"));redo.clear();revision++}
     json.contains("CreateOpening")-> {undo+=copy(model);model.openings[id(json)]=field(json,"hostWallId") to field(json,"openingKind");redo.clear();revision++}
     json.contains("CreateCatalogInstance")-> {undo+=copy(model);model.catalogs+=id(json);redo.clear();revision++}
     json.contains("DeleteWall")-> {undo+=copy(model);val wall=id(json);model.walls.remove(wall);model.openings.entries.removeAll{it.value.first==wall};redo.clear();revision++}
     json.contains("DeleteOpening")-> {undo+=copy(model);model.openings.remove(id(json));redo.clear();revision++}
     json.contains("DeleteCatalogInstance")-> {undo+=copy(model);model.catalogs.remove(id(json));redo.clear();revision++}
     json.contains("\"Undo\"")&&undo.isNotEmpty()-> {redo+=copy(model);model=undo.removeAt(undo.lastIndex);revision++}
     json.contains("\"Redo\"")&&redo.isNotEmpty()-> {undo+=copy(model);model=redo.removeAt(redo.lastIndex);revision++}
    }
   return """{"ok":true,"canUndo":${undo.isNotEmpty()},"canRedo":${redo.isNotEmpty()}}"""
  }
  override fun export(handle:Long):RenderGeometryBuffer {
   val w=FloatArray(model.walls.size*10)
   model.walls.indices.forEach{i->val o=i*10;w[o]=0f;w[o+1]=.1f;w[o+2]=4f;w[o+3]=.1f;w[o+4]=4f;w[o+5]=-.1f;w[o+6]=0f;w[o+7]=-.1f;w[o+9]=2.7f}
   val op=FloatArray(model.openings.size*8)
   model.openings.keys.forEachIndexed{i,_->val o=i*8;op[o]=2f;op[o+1]=0f;op[o+2]=1.55f;op[o+3]=.9f;op[o+4]=2.1f;op[o+7]=4f}
   val cat=FloatArray(model.catalogs.size*8)
   model.catalogs.indices.forEach{i->val o=i*8;cat[o]=2f;cat[o+1]=1f;cat[o+3]=1.2f;cat[o+4]=.7f;cat[o+5]=.75f}
   return RenderGeometryBuffer(1,revision,model.walls.toList(),w,if(model.walls.size>=2)listOf("join-1")else emptyList(),FloatArray(if(model.walls.size>=2)9 else 0),
    model.openings.keys.toList(),op,model.catalogs.toList(),cat)
  }
  override fun importSnapshot(handle:Long,json:String):String {
   if(!json.trim().startsWith("{")||!json.trim().endsWith("}")||
      !json.contains("\"schemaVersion\":1")||!json.contains("\"projectId\":")||
      !json.contains("\"levels\":[")||!json.contains("\"kind\":\"wall\"")||
      !json.contains("\"kind\":\"opening\"")||!json.contains("\"kind\":\"catalogInstance\"")||
      json.contains("\"elements\":[}")) return """{"ok":false,"error":"Malformed canonical snapshot"}"""
   model=Model(
    walls=mutableListOf("wall-a","wall-b"),
    openings=mutableMapOf("opening-a" to ("wall-a" to "DOOR")),
    catalogs=mutableListOf("catalog-a")
   )
   importedSnapshot=json;undo.clear();redo.clear();revision++
   return """{"ok":true}"""
  }
  override fun topology(handle:Long):String {
   val nodes=model.walls.flatMapIndexed{index,wall->listOf(
    "{\"id\":\"node-"+index+"-start\",\"xMeters\":0.0,\"yMeters\":0.0,\"degree\":1,\"wallIds\":[\""+wall+"\"]}",
    "{\"id\":\"node-"+index+"-end\",\"xMeters\":1.0,\"yMeters\":0.0,\"degree\":1,\"wallIds\":[\""+wall+"\"]}"
   )}.joinToString(",")
   return "{\"ok\":true,\"revision\":"+(revision+topologyRevisionOffset)+",\"snapToleranceMeters\":0.001,\"nodes\":["+nodes+"]}"
  }
  override fun snapshot(handle:Long):String {
   snapshotCallCount++
   if(snapshotCallCount==1){snapshotEntered?.countDown();snapshotRelease?.await(30,TimeUnit.SECONDS)}
   snapshotCompleted?.countDown()
   val walls=model.walls.joinToString(","){wallId->
    val axis=wallAxes[wallId]?: (Vec2(0.0,0.0) to Vec2(4.0,0.0))
    val level=model.levels.firstOrNull().orEmpty()
    """{"kind":"wall","id":"$wallId","levelId":"$level","axis":{"start":{"xMeters":${axis.first.x},"yMeters":${axis.first.y}},"end":{"xMeters":${axis.second.x},"yMeters":${axis.second.y}}}}"""
   }
   val openings=model.openings.entries.joinToString(","){(id,value)->
    """{"hostWallId":"${value.first}","id":"$id","kind":"opening","openingKind":"${value.second}"}"""
   }
   val elements=listOf(walls,openings).filter{it.isNotEmpty()}.joinToString(",")
   return """{"elements":[$elements]}"""
  }
  override fun beginGesture(handle:Long,id:String):Boolean{gesture=id;return true}
  override fun commitGesture(handle:Long,id:String):Boolean{if(failGestureCommit)return false;val ok=gesture==id;if(ok)gesture=null;return ok}
  override fun cancelGesture(handle:Long,id:String):Boolean{if(failGestureCancel)return false;val ok=gesture==id;if(ok)gesture=null;return ok}
 }
 @OptIn(ExperimentalCoroutinesApi::class)
 @Test fun snapshotExportAndProjectImportRequestsAreQueuedInsteadOfDropped()=runBlocking{
  Dispatchers.setMain(Dispatchers.Unconfined)
  val release=CountDownLatch(1);val entered=CountDownLatch(1);val completed=CountDownLatch(2);val callbacks=CountDownLatch(2)
  var vm:NativeEditorViewModel?=null
  try{
   val engine=FakeEngine();vm=NativeEditorViewModel(engine);vm.resetProject("queue-project","Queue Project")
   engine.snapshotCallCount=0;engine.snapshotEntered=entered;engine.snapshotRelease=release;engine.snapshotCompleted=completed
   var exportResult:Result<String>?=null;var importResult:Boolean?=null
   vm.exportProjectSnapshotAsync{exportResult=it;callbacks.countDown()}
   assertTrue(entered.await(5,TimeUnit.SECONDS))
   val json="""{"schemaVersion":1,"projectId":"restored-project","name":"Restored","levels":[{"id":"level-a","name":"Ground","elevationMeters":0,"heightMeters":3}],"joins":[],"elements":[{"kind":"wall","id":"wall-a","levelId":"level-a","axis":{"start":{"xMeters":0,"yMeters":0},"end":{"xMeters":4,"yMeters":0}},"heightMeters":3,"thicknessMeters":0.2},{"kind":"opening","id":"opening-a","hostWallId":"wall-a","openingKind":"DOOR"},{"kind":"catalogInstance","id":"catalog-a"}]}"""
   vm.openProjectSnapshotAsync(json){importResult=it;callbacks.countDown()}
   assertTrue("export request remains active while native snapshot is blocked",vm.state.value.isExporting);assertTrue("import request is queued while export is active",vm.state.value.isImporting)
   release.countDown()
   assertTrue(completed.await(10,TimeUnit.SECONDS))
   assertTrue(callbacks.await(10,TimeUnit.SECONDS))
   assertNotNull(exportResult);assertTrue(exportResult!!.isSuccess)
   assertEquals(true,importResult);assertEquals(json,engine.importedSnapshot)
   assertFalse(vm.state.value.isExporting);assertFalse(vm.state.value.isImporting)
  }finally{release.countDown();vm?.close();Dispatchers.resetMain()}
 }
 @Test fun typedSnapGeometryUsesExactNativeSnapshotAxisInsteadOfFloatRenderCoordinates(){
  val engine=FakeEngine();val vm=NativeEditorViewModel(engine);vm.resetProject("exact-axis","Exact Axis")
  val start=Vec2(10.123456789012345,20.000000000000004);val end=Vec2(10.987654321098765,20.500000000000007)
  assertTrue(vm.createWall(start.x,start.y,end.x,end.y))
  val wall=vm.state.value.typedGeometry!!.walls.single()
  assertEquals(start,wall.axisStart);assertEquals(end,wall.axisEnd)
  vm.close()
 }
 @Test fun wallCreationDelegatesEndpointJoinResolutionToNativeCore(){
  val engine=FakeEngine();val vm=NativeEditorViewModel(engine);vm.resetProject("wall-auto-join","Auto Join")
  assertTrue(vm.createWall(0.0,0.0,4.0,0.0))
  val first=JSONObject(engine.commands.last{it.contains("\"type\":\"CreateWall\"")})
  assertTrue(first.optBoolean("autoJoin"));assertEquals("CreateWall",first.optString("type"))
  assertTrue(vm.createWall(4.0,0.0,8.0,0.0))
  val collinear=JSONObject(engine.commands.last{it.contains("\"type\":\"CreateWall\"")})
  assertTrue(collinear.optBoolean("autoJoin"));assertEquals(4.0,collinear.optDouble("startX"),1e-9)
  assertTrue(vm.createWall(8.0,0.0,8.0,2.0))
  val perpendicular=JSONObject(engine.commands.last{it.contains("\"type\":\"CreateWall\"")})
  assertTrue(perpendicular.optBoolean("autoJoin"));assertEquals(8.0,perpendicular.optDouble("startX"),1e-9)
  assertFalse(engine.commands.any{it.contains("\"type\":\"CreateWallJoin\"")})
  vm.close()
 }
 @Test fun roomCreationIsOneAtomicBatchWithFourPersistentCornerJoinCommands(){
  val engine=FakeEngine();val vm=NativeEditorViewModel(engine);vm.resetProject("room-atomic","Room")
  assertTrue(vm.createRoom(0.0,0.0,4.0,3.0,.2,"ОСЬ"))
  assertEquals(4,engine.model.walls.size)
  val batchCommand=engine.commands.last{it.contains("\"type\":\"Batch\"")};val batch=JSONObject(batchCommand).getJSONArray("commands")
  assertEquals(8,batch.length())
  assertEquals(4,(0 until batch.length()).count{batch.getJSONObject(it).optString("type")=="CreateWall"})
  assertEquals(4,(0 until batch.length()).count{batch.getJSONObject(it).optString("type")=="CreateWallJoin"})
  assertTrue(vm.undo());assertTrue(engine.model.walls.isEmpty())
  assertTrue(vm.redo());assertEquals(4,engine.model.walls.size)
 }
 @Test fun resetProjectInitializesNativeIdentityBeforeLevelAndIdentityIsNotUndoable(){
  val e=FakeEngine();val vm=NativeEditorViewModel(e);vm.resetProject("nas-project-001","HOUSE \"A\"")
  assertEquals("nas-project-001" to "HOUSE \"A\"",e.initialIdentities.last())
  assertTrue(e.commands.first().contains("CreateLevel"))
  assertEquals("nas-project-001",vm.state.value.projectId)
  assertTrue(vm.undo());assertEquals("nas-project-001",vm.state.value.projectId)
  assertTrue(vm.redo());assertEquals("nas-project-001",vm.state.value.projectId)
  vm.close()
 }
 @Test fun nativeTopologyStateRefreshesOnMutationUndoRedoAndReset(){
  val e=FakeEngine();val vm=NativeEditorViewModel(e);vm.resetProject("native-topology","Project")
  assertEquals(0,vm.state.value.topology!!.nodes.size)
  vm.createWall(0.0,0.0,3.0,0.0)
  val graph=vm.state.value.topology!!;assertEquals(2,graph.nodes.size);assertEquals(e.revision,graph.revision)
  assertTrue(graph.nodes.all{it.degree==1&&it.wallIds.size==1})
  assertTrue(vm.undo());assertEquals(0,vm.state.value.topology!!.nodes.size)
  assertTrue(vm.redo());assertEquals(2,vm.state.value.topology!!.nodes.size)
  vm.closeAndReset();assertNull(vm.state.value.topology)
  vm.close()
 }
 @Test fun refreshRejectsMismatchedRenderAndTopologyRevisions(){
  val e=FakeEngine();e.topologyRevisionOffset=1L;val vm=NativeEditorViewModel(e)
  vm.resetProject("revision-mismatch","Project")
  assertNull(vm.state.value.geometry);assertNull(vm.state.value.topology)
  assertTrue(vm.state.value.error!!.contains("revision mismatch"))
  vm.close()
 }
 @Test fun nativeTopologyDecoderRejectsFailedOrInvalidSnapshots(){
  assertThrows(IllegalStateException::class.java){NativeTopologyGraph.decode("""{"ok":false,"error":"bad handle"}""")}
  assertThrows(IllegalArgumentException::class.java){NativeTopologyGraph.decode("""{"ok":true,"revision":1,"snapToleranceMeters":0.001,"nodes":[{"id":"n","xMeters":1e999,"yMeters":0,"degree":1,"wallIds":[]}]}""")}
 }
 @Test fun endpointResizeStartAndEndAreSingleAtomicNativeCommandAndKeepOppositeEndpoint(){
  val e=FakeEngine();val vm=NativeEditorViewModel(e);vm.resetProject("endpoint-resize","Project");vm.createWall(0.0,0.0,4.0,0.0)
  val wallId=vm.state.value.geometry!!.wallIds.single()
  val beforeStart=e.commands.count{!it.contains("HistoryState")}
  vm.resizeWallEndpoint(wallId,true,-1.0,1.0)
  assertEquals(beforeStart+1,e.commands.count{!it.contains("HistoryState")})
  val startCmd=JSONObject(e.commands.last{!it.contains("HistoryState")})
  assertEquals("RotateWall",startCmd.optString("type"));assertEquals(wallId,startCmd.optString("id"))
  assertEquals(-1.0,startCmd.optDouble("startX"),0.0);assertEquals(1.0,startCmd.optDouble("startY"),0.0)
  assertEquals(4.0,startCmd.optDouble("endX"),0.0);assertEquals(0.0,startCmd.optDouble("endY"),0.0)
  val beforeEnd=e.commands.count{!it.contains("HistoryState")}
  vm.resizeWallEndpoint(wallId,false,5.0,2.0)
  assertEquals(beforeEnd+1,e.commands.count{!it.contains("HistoryState")})
  val endCmd=JSONObject(e.commands.last{!it.contains("HistoryState")})
  assertEquals(0.0,endCmd.optDouble("startX"),0.0);assertEquals(0.0,endCmd.optDouble("startY"),0.0)
  assertEquals(5.0,endCmd.optDouble("endX"),0.0);assertEquals(2.0,endCmd.optDouble("endY"),0.0)
  vm.close()
 }
 @Test fun endpointResizeStartAndEndDispatchAtomicCoordinatesWithHostedOpeningPresent(){
  val e=FakeEngine();val vm=NativeEditorViewModel(e);vm.resetProject("endpoint-resize-test","Project");vm.createWall(0.0,0.0,4.0,0.0);vm.createOpening("DOOR",2.0,0.0)
  val wallId=vm.state.value.geometry!!.wallIds.single()
  val openingId=vm.state.value.geometry!!.openingIds.single()
  assertEquals(wallId,vm.state.value.openingInfo[openingId]!!.hostWallId)
  val count1=e.commands.count{!it.contains("HistoryState")}
  vm.resizeWallEndpoint(wallId,true,-1.0,1.0)
  assertEquals(count1+1,e.commands.count{!it.contains("HistoryState")})
  val start=JSONObject(e.commands.last{!it.contains("HistoryState")})
  assertEquals("RotateWall",start.optString("type"));assertEquals(-1.0,start.optDouble("startX"),0.0);assertEquals(1.0,start.optDouble("startY"),0.0)
  assertEquals(4.0,start.optDouble("endX"),0.0);assertEquals(0.0,start.optDouble("endY"),0.0)
  val count2=e.commands.count{!it.contains("HistoryState")}
  vm.resizeWallEndpoint(wallId,false,5.0,2.0)
  assertEquals(count2+1,e.commands.count{!it.contains("HistoryState")})
  val end=JSONObject(e.commands.last{!it.contains("HistoryState")})
  assertEquals(0.0,end.optDouble("startX"),0.0);assertEquals(0.0,end.optDouble("startY"),0.0)
  assertEquals(5.0,end.optDouble("endX"),0.0);assertEquals(2.0,end.optDouble("endY"),0.0)
  assertEquals(wallId,vm.state.value.openingInfo[openingId]!!.hostWallId)
  vm.close()
 }
 @Test fun catalogPresetsIncludeFurnitureAndSanitaryAssetsWithRealisticDimensions(){
  val ids=CatalogPreset.all.map{it.assetId}
  assertTrue(ids.contains("furniture.bed.single"));assertTrue(ids.contains("furniture.bed.double"));assertTrue(ids.contains("furniture.sofa.3seat"))
  assertEquals(2.0,CatalogPreset.DOUBLE_BED.width,0.0);assertEquals(1.6,CatalogPreset.DOUBLE_BED.depth,0.0);assertEquals(0.55,CatalogPreset.DOUBLE_BED.height,0.0)
  assertTrue(ids.contains("furniture.table.basic"));assertTrue(ids.contains("plumbing.toilet.floor"))
  assertTrue(ids.contains("plumbing.sink.basic"));assertTrue(ids.contains("plumbing.bath.standard"))
  CatalogPreset.all.forEach{assertTrue(it.width>0);assertTrue(it.height>0);assertTrue(it.category.isNotBlank());if(it.category!="openings")assertTrue(it.depth>0)}
  assertEquals(setOf("openings","furniture","plumbing"),CatalogPreset.all.map{it.category}.toSet())
  assertEquals(listOf("opening.door.single","opening.door.double","opening.window.standard","opening.window.wide"),CatalogPreset.all.filter{it.category=="openings"}.map{it.assetId})
  assertEquals(4,CatalogPreset.all.count{it.category=="openings"})
  assertTrue(CatalogPreset.all.any{it.assetId=="furniture.wardrobe.standard"})
  assertTrue(CatalogPreset.all.any{it.assetId=="plumbing.shower.standard"})
 }
 @Test fun selectedPropertyEditsDispatchSingleAtomicNativeCommand(){
  val e=FakeEngine();val vm=NativeEditorViewModel(e);vm.resetProject("property-edit","Project");vm.createWall(0.0,0.0,4.0,0.0)
  val wallId=vm.state.value.geometry!!.wallIds.single();vm.selectElement(EditorSelection(EditorElementKind.WALL,wallId))
  var before=e.commands.count{!it.contains("HistoryState")};vm.updateSelectedProperty("length",5.0)
  assertEquals(before+1,e.commands.count{!it.contains("HistoryState")});assertEquals("ResizeWall",JSONObject(e.commands.last{!it.contains("HistoryState")}).optString("type"))
  before=e.commands.count{!it.contains("HistoryState")};vm.updateSelectedProperty("height",3.2)
  assertEquals(before+1,e.commands.count{!it.contains("HistoryState")});assertEquals("UpdateWallHeight",JSONObject(e.commands.last{!it.contains("HistoryState")}).optString("type"))
  before=e.commands.count{!it.contains("HistoryState")};vm.updateSelectedProperty("elevation",0.25)
  assertEquals(before+1,e.commands.count{!it.contains("HistoryState")});assertEquals("MoveLevel",JSONObject(e.commands.last{!it.contains("HistoryState")}).optString("type"))
  vm.createOpening("WINDOW",2.0,0.0);val openingId=vm.state.value.geometry!!.openingIds.single();vm.selectElement(EditorSelection(EditorElementKind.OPENING,openingId))
  before=e.commands.count{!it.contains("HistoryState")};vm.updateSelectedProperty("width",1.4)
  assertEquals(before+1,e.commands.count{!it.contains("HistoryState")});assertEquals("UpdateOpening",JSONObject(e.commands.last{!it.contains("HistoryState")}).optString("type"))
  before=e.commands.count{!it.contains("HistoryState")};vm.updateSelectedProperty("sill",0.7)
  assertEquals(before+1,e.commands.count{!it.contains("HistoryState")});assertEquals("UpdateOpening",JSONObject(e.commands.last{!it.contains("HistoryState")}).optString("type"))
  before=e.commands.count{!it.contains("HistoryState")};vm.updateSelectedProperty("offset",0.6)
  assertEquals(before+1,e.commands.count{!it.contains("HistoryState")});assertEquals("UpdateOpening",JSONObject(e.commands.last{!it.contains("HistoryState")}).optString("type"))
  vm.createCatalog(CatalogPreset.TABLE,1.0,1.0,0.0);val catalogId=vm.state.value.geometry!!.catalogInstanceIds.single();vm.selectElement(EditorSelection(EditorElementKind.CATALOG,catalogId))
  before=e.commands.count{!it.contains("HistoryState")};vm.updateSelectedProperty("rotation",90.0)
  assertEquals(before+1,e.commands.count{!it.contains("HistoryState")});assertEquals("UpdateCatalogInstance",JSONObject(e.commands.last{!it.contains("HistoryState")}).optString("type"))
  before=e.commands.count{!it.contains("HistoryState")};vm.updateSelectedProperty("depth",0.8)
  assertEquals(before+1,e.commands.count{!it.contains("HistoryState")});assertEquals("UpdateCatalogInstance",JSONObject(e.commands.last{!it.contains("HistoryState")}).optString("type"))
  before=e.commands.count{!it.contains("HistoryState")};vm.updateSelectedProperty("height",0.9)
  assertEquals(before+1,e.commands.count{!it.contains("HistoryState")});assertEquals("UpdateCatalogInstance",JSONObject(e.commands.last{!it.contains("HistoryState")}).optString("type"))
  vm.close()
 }
 @Test fun cameraZoomAndPanRemainInViewModelAndAreClamped(){
  val vm=NativeEditorViewModel(FakeEngine())
  vm.setCamera(144f,37f,-22f)
  val cameraAfterConfigurationChange=vm.camera.value
  assertEquals(144f,cameraAfterConfigurationChange.zoom,0f)
  assertEquals(37f,cameraAfterConfigurationChange.panX,0f)
  assertEquals(-22f,cameraAfterConfigurationChange.panY,0f)
  vm.setCamera(999f,Float.NaN,0f)
  assertEquals(cameraAfterConfigurationChange,vm.camera.value)
  vm.setCamera(999f,200000f,-200000f)
  assertEquals(240f,vm.camera.value.zoom,0f)
  assertEquals(100000f,vm.camera.value.panX,0f)
  assertEquals(-100000f,vm.camera.value.panY,0f)
  vm.close()
 }
 @Test fun firstWallInFreshProjectIsCommittedAndExported(){
  val e=FakeEngine();val vm=NativeEditorViewModel(e)
  vm.createWall(0.0,0.0,3.0,0.0)
  assertTrue(vm.state.value.geometry?.wallIds.isNullOrEmpty())
  assertTrue(vm.state.value.error!!.contains("активным уровнем"))
  vm.resetProject("first-wall","New project")
  vm.createWall(Double.NaN,0.0,3.0,0.0)
  assertTrue(vm.state.value.geometry!!.wallIds.isEmpty())
  assertTrue(vm.state.value.error!!.contains("конечными"))
  vm.createWall(0.0,0.0,0.01,0.0)
  assertTrue(vm.state.value.geometry!!.wallIds.isEmpty())
  vm.createWall(0.0,0.0,3.0,0.0)
  val geometry=vm.state.value.geometry!!
  assertEquals(1,geometry.wallIds.size)
  assertEquals("wall",geometry.wallIds.single().substringBefore("-"))
  assertEquals(10,geometry.walls.size)
  assertTrue(geometry.walls.all{it.isFinite()})
  val wallCommand=JSONObject(e.commands.last{it.contains("\"type\":\"CreateWall\"")})
  assertEquals("CreateWall",wallCommand.optString("type"));assertTrue(wallCommand.optBoolean("autoJoin"))
  assertTrue(wallCommand.optString("levelId").isNotBlank())
  vm.close()
 }
 @Test fun wallMoveDispatchesExactlyOneNativeCommandAtCommitBoundary(){
  val e=FakeEngine();val vm=NativeEditorViewModel(e);vm.resetProject("move-atomic","Project");vm.createWall(0.0,0.0,3.0,0.0)
  val before=e.commands.count{!it.contains("HistoryState")}
  vm.moveElement(EditorElementKind.WALL,"wall-test",1.25,-.5)
  assertEquals(before+1,e.commands.count{!it.contains("HistoryState")})
  val command=JSONObject(e.commands.last{!it.contains("HistoryState")})
  assertEquals("MoveWall",command.optString("type"));assertEquals("wall-test",command.optString("id"))
  assertEquals(1.25,command.optDouble("deltaX"),0.0);assertEquals(-.5,command.optDouble("deltaY"),0.0)
  vm.close()
 }
 @Test fun hostedOpeningAndCatalogMoveEachDispatchOneAtomicCommand(){
  val e=FakeEngine();val vm=NativeEditorViewModel(e);vm.resetProject("move-items","Project");vm.createWall(0.0,0.0,4.0,0.0);vm.createOpening("DOOR",2.0,0.0)
  val openingId=vm.state.value.geometry!!.openingIds.single();val beforeOpening=e.commands.count{!it.contains("HistoryState")}
  vm.moveElement(EditorElementKind.OPENING,openingId,.25,.4)
  assertEquals(beforeOpening+1,e.commands.count{!it.contains("HistoryState")})
  val openingCommand=JSONObject(e.commands.last{!it.contains("HistoryState")});assertEquals("UpdateOpening",openingCommand.optString("type"));assertEquals(openingId,openingCommand.optString("id"))
  assertEquals(1.8,openingCommand.optDouble("offsetAlongWallMeters"),1e-6)
  vm.createCatalog(CatalogPreset.TABLE,1.0,1.0,0.0);val catalogId=vm.state.value.geometry!!.catalogInstanceIds.single();val beforeCatalog=e.commands.count{!it.contains("HistoryState")}
  vm.moveElement(EditorElementKind.CATALOG,catalogId,.3,-.2)
  assertEquals(beforeCatalog+1,e.commands.count{!it.contains("HistoryState")})
  val catalogCommand=JSONObject(e.commands.last{!it.contains("HistoryState")});assertEquals("UpdateCatalogInstance",catalogCommand.optString("type"));assertEquals(catalogId,catalogCommand.optString("id"))
  assertEquals(2.3,catalogCommand.optDouble("x"),1e-6);assertEquals(.8,catalogCommand.optDouble("y"),1e-6)
  vm.close()
 }
 @Test fun rotateAndResizeEachIssueOneNativeCommand(){
  val e=FakeEngine();val vm=NativeEditorViewModel(e);vm.resetProject("transform-controls","Project");vm.createWall(0.0,0.0,4.0,0.0)
  val wallId=vm.state.value.geometry!!.wallIds.single();val beforeRotate=e.commands.count{!it.contains("HistoryState")}
  vm.rotateElement(EditorSelection(EditorElementKind.WALL,wallId),Math.PI/4)
  assertEquals(beforeRotate+1,e.commands.count{!it.contains("HistoryState")});assertEquals("RotateWall",JSONObject(e.commands.last{!it.contains("HistoryState")}).optString("type"))
  val beforeResize=e.commands.count{!it.contains("HistoryState")}
  vm.resizeElement(EditorSelection(EditorElementKind.WALL,wallId),1.1)
  assertEquals(beforeResize+1,e.commands.count{!it.contains("HistoryState")});assertEquals("ResizeWall",JSONObject(e.commands.last{!it.contains("HistoryState")}).optString("type"))
  vm.close()
 }
 @Test fun wallCommandJniLinkageFailureIsReportedWithoutEscapingViewModel(){
  val e=FakeEngine();val vm=NativeEditorViewModel(e);vm.resetProject("jni-failure","Project")
  e.failWallDispatchWithLinkageError=true
  vm.createWall(0.0,0.0,3.0,0.0)
  assertTrue(vm.state.value.error!!.contains("simulated missing JNI symbol"))
  assertTrue(vm.state.value.geometry!!.wallIds.isEmpty())
  vm.close()
 }
 @Test fun createsWallsAndHistoryFromBgr1(){
  val e=FakeEngine();val vm=NativeEditorViewModel(e);vm.resetProject("p1","Project")
  assertTrue(e.commands.first().contains("CreateLevel"));vm.createWall(0.0,0.0,3.0,0.0);vm.createWall(3.0,0.0,3.0,2.0)
  assertEquals(2,vm.state.value.geometry?.wallIds?.size);assertEquals(1,vm.state.value.geometry?.wallJoinIds?.size)
  vm.undo();assertEquals(1,vm.state.value.geometry?.wallIds?.size);assertTrue(vm.state.value.canRedo)
  vm.redo();assertEquals(2,vm.state.value.geometry?.wallIds?.size);vm.close();assertEquals(2,e.destroyed)
 }
 @Test fun createsSelectsAndCascadeDeletesThenUndoRestoresElements(){
  val e=FakeEngine();val vm=NativeEditorViewModel(e);vm.resetProject("p2","Project")
  vm.createWall(0.0,0.0,4.0,0.0);val wall=vm.state.value.geometry!!.wallIds.single()
  assertTrue(vm.createOpening("DOOR",2.0,0.0));vm.createCatalog(CatalogPreset.TABLE,2.0,1.0,0.0)
  assertEquals(1,vm.state.value.geometry?.openingIds?.size);assertEquals(1,vm.state.value.geometry?.catalogInstanceIds?.size)
  vm.selectAt(2.0,1.0);assertEquals(EditorElementKind.CATALOG,vm.state.value.selection?.kind);vm.deleteSelection()
  assertTrue(vm.state.value.geometry!!.catalogInstanceIds.isEmpty())
  vm.selectAt(2.0,0.0);assertEquals(EditorElementKind.OPENING,vm.state.value.selection?.kind)
  vm.selectAt(.2,0.0);assertEquals(EditorElementKind.WALL,vm.state.value.selection?.kind);vm.deleteSelection()
  assertTrue(vm.state.value.geometry!!.wallIds.isEmpty());assertTrue(vm.state.value.geometry!!.openingIds.isEmpty())
  vm.undo();assertEquals(listOf(wall),vm.state.value.geometry!!.wallIds);assertEquals(1,vm.state.value.geometry!!.openingIds.size)
 }
 @Test fun gestureLifecycleAndOpeningMetadataAreDecoded(){
  val e=FakeEngine();val vm=NativeEditorViewModel(e);vm.resetProject("p3","Project");vm.createWall(0.0,0.0,4.0,0.0)
  assertTrue(vm.createOpening("WINDOW",2.0,0.0));val id=vm.state.value.geometry!!.openingIds.single()
  assertEquals("WINDOW",vm.state.value.openingInfo[id]?.kind)
  assertEquals(vm.state.value.geometry!!.wallIds.single(),vm.state.value.openingInfo[id]?.hostWallId)
  val g=vm.beginGesture();assertNotNull(g);vm.commitGesture(g!!)
  assertEquals(1,vm.state.value.geometry!!.openingIds.size)
 }
 @Test fun canonicalSnapshotRestoresAllEntityKindsAndRejectsCorruptJsonAtomically(){
  val e=FakeEngine();val vm=NativeEditorViewModel(e)
  val snapshot="""{"buildings":[],"elements":[{"axis":{"end":{"xMeters":4,"yMeters":0},"start":{"xMeters":0,"yMeters":0}},"heightMeters":3,"id":"wall-a","kind":"wall","levelId":"level-a","thicknessMeters":0.2},{"axis":{"end":{"xMeters":4,"yMeters":3},"start":{"xMeters":4,"yMeters":0}},"heightMeters":3,"id":"wall-b","kind":"wall","levelId":"level-a","thicknessMeters":0.2},{"heightMeters":2.1,"hostWallId":"wall-a","id":"opening-a","kind":"opening","offsetAlongWallMeters":0.5,"openingKind":"DOOR","sillHeightMeters":0,"widthMeters":0.9},{"assetId":"table","category":"furniture","depthBounds":{"max":2,"min":0.1},"heightBounds":{"max":3,"min":0.1},"hostWallId":null,"id":"catalog-a","kind":"catalogInstance","levelId":"level-a","position":{"xMeters":2,"yMeters":1},"rotationRadians":0,"scalingMode":"UNIFORM","scheduleTag":"","targetDepthMeters":0.7,"targetHeightMeters":0.75,"targetWidthMeters":1.2,"widthBounds":{"max":3,"min":0.1}}],"joins":[{"endA":true,"endB":false,"id":"join-a","point":{"xMeters":4,"yMeters":0},"wallA":"wall-a","wallB":"wall-b"}],"levels":[{"elevationMeters":0,"heightMeters":3,"id":"level-a","name":"Ground"}],"materials":[],"name":"Restored","projectId":"project-restored","schemaVersion":1,"site":{"id":"site-a","name":"Site"},"types":[]}"""
  assertTrue(vm.openProjectSnapshot(snapshot))
  assertEquals("project-restored",vm.state.value.projectId)
  assertEquals(listOf("wall-a","wall-b"),vm.state.value.geometry!!.wallIds)
  assertEquals(1,vm.state.value.geometry!!.wallJoinIds.size)
  assertEquals(listOf("opening-a"),vm.state.value.geometry!!.openingIds)
  assertEquals(listOf("catalog-a"),vm.state.value.geometry!!.catalogInstanceIds)
  assertEquals("DOOR",vm.state.value.openingInfo["opening-a"]?.kind)
  val before=vm.exportProjectSnapshot()
  val corrupted="""{"schemaVersion":1,"projectId":"broken","levels":[{"id":"broken-level"}],"joins":[],"elements":[}"""
  assertFalse(vm.openProjectSnapshot(corrupted))
  assertEquals(before,vm.exportProjectSnapshot())
  assertEquals(listOf("wall-a","wall-b"),vm.state.value.geometry!!.wallIds)
  assertEquals(listOf("opening-a"),vm.state.value.geometry!!.openingIds)
  assertEquals(listOf("catalog-a"),vm.state.value.geometry!!.catalogInstanceIds)
  vm.close()
 }


 @Test fun wallDragScreenToWorldToNativeExportCycleStaysFinite(){
  val engine=FakeEngine();val vm=NativeEditorViewModel(engine)
  vm.resetProject("drag-cycle","Drag cycle")
  val pan=Offset.Zero;val canvas=IntSize(400,400);val zoom=72f
  val start=screenToWorld(Offset(100f,100f),canvas,zoom,pan)
  val end=screenToWorld(Offset(316f,100f),canvas,zoom,pan)
  assertTrue(start.x.isFinite()&&start.y.isFinite())
  assertTrue(end.x.isFinite()&&end.y.isFinite())
  vm.createWall(start.x,start.y,end.x,end.y)
  val geometry=vm.state.value.geometry!!
  assertEquals(1,geometry.wallIds.size)
  assertEquals(10,geometry.walls.size)
  assertTrue(geometry.walls.all{it.isFinite()})
   assertTrue(engine.commands.any{it.contains("\"type\":\"CreateWall\"")})
  val invalid=screenToWorld(Offset(Float.NaN,100f),canvas,zoom,pan)
  assertFalse(invalid.x.isFinite()||invalid.y.isFinite())
  val safe=worldToScreen(WorldPoint(Double.NaN,0.0),Size(400f,400f),zoom,pan)
  assertTrue(safe.x.isFinite()&&safe.y.isFinite())
  vm.close()
 }


 @Test fun failedMoveCommandCanRollbackWholeGesture(){
  val engine=FakeEngine();val vm=NativeEditorViewModel(engine);vm.resetProject("move-failure","Move failure");assertTrue(vm.createWall(0.0,0.0,3.0,0.0));val wallId=vm.state.value.geometry!!.wallIds.single();val gesture=vm.beginGesture();assertNotNull(gesture);engine.failMoveWallDispatch=true
  assertFalse(vm.moveWall(wallId,1.0,0.0));assertEquals("simulated MoveWall rejection",vm.state.value.error);assertTrue(vm.cancelGesture(gesture!!));assertNull(engine.gesture);vm.close()
 }
 @Test fun failedGestureCommitAndCancelRemainRecoverable(){
  val engine=FakeEngine();val vm=NativeEditorViewModel(engine);vm.resetProject("gesture-failure","Gesture failure");val gesture=vm.beginGesture();assertNotNull(gesture);engine.failGestureCommit=true
  assertFalse(vm.commitGesture(gesture!!));assertEquals(gesture,engine.gesture);engine.failGestureCancel=true;assertFalse(vm.cancelGesture(gesture));assertEquals(gesture,engine.gesture);engine.failGestureCancel=false;assertTrue(vm.cancelGesture(gesture));assertNull(engine.gesture);vm.close()
 }
 @Test fun completedGestureAlwaysReleasesHistoryAndNextDragCanBegin(){
  val engine=FakeEngine();val vm=NativeEditorViewModel(engine);vm.resetProject("gesture-cycle","Project");vm.createWall(0.0,0.0,3.0,0.0)
  val first=vm.beginGesture();assertNotNull(first);assertTrue(vm.commitGesture(first!!));assertNull(engine.gesture)
  vm.undo();assertTrue(vm.state.value.geometry!!.wallIds.isEmpty());assertTrue(vm.state.value.canRedo)
  vm.redo();assertEquals(1,vm.state.value.geometry!!.wallIds.size)
  val second=vm.beginGesture();assertNotNull(second);assertTrue(vm.cancelGesture(second!!));assertNull(engine.gesture)
  assertNotNull(vm.beginGesture());assertTrue(vm.cancelActiveGesture());assertNull(engine.gesture);vm.close()
 }
 @Test fun typedGeometryIterationUsesStableEntityIdsAndRejectsMismatches(){
  val oneWall=RenderGeometryBuffer(1,1L,listOf("wall-a"),floatArrayOf(0f,0f,2f,0f,2f,.2f,0f,.2f,0f,2.7f),emptyList(),FloatArray(0),emptyList(),FloatArray(0),emptyList(),FloatArray(0))
  assertEquals(listOf("wall-a"),GeometryMapper.map(oneWall,emptyMap()).walls.map{it.id})
  val mismatched=oneWall.copy(wallIds=listOf("wall-a","wall-b"))
  assertThrows(IllegalArgumentException::class.java){GeometryMapper.map(mismatched,emptyMap())}
  val empty=oneWall.copy(wallIds=emptyList(),walls=FloatArray(0))
  assertTrue(GeometryMapper.map(empty,emptyMap()).walls.isEmpty())
 }
 
 @Test fun catalogGripCommitUsesOneNativeUpdateWithDimensionsAndAnchoredCenter(){
  val engine=FakeEngine();val vm=NativeEditorViewModel(engine);vm.resetProject("catalog-grip","Project")
  val item=CatalogItem("furniture-1",Vec2(1.0,2.0),Math.PI/4,2.0,1.0,0.7,0.0,false,"")
  val preview=CatalogGripPreview(Vec2(1.2,2.2),2.4,1.3)
  val before=engine.commands.count{!it.contains("HistoryState")}
  vm.resizeCatalogGrip(item,preview)
  assertEquals(before+1,engine.commands.count{!it.contains("HistoryState")})
  val cmd=JSONObject(engine.commands.last{!it.contains("HistoryState")})
  assertEquals("UpdateCatalogInstance",cmd.optString("type"));assertEquals(item.id,cmd.optString("id"))
  assertEquals(1.2,cmd.optDouble("x"),1e-12);assertEquals(2.2,cmd.optDouble("y"),1e-12)
  assertEquals(2.4,cmd.optDouble("widthMeters"),1e-12);assertEquals(1.3,cmd.optDouble("depthMeters"),1e-12)
  assertEquals(item.height,cmd.optDouble("heightMeters"),1e-12);assertEquals(item.rotationRadians,cmd.optDouble("rotationRadians"),1e-12)
 }

 @Test fun orthoSnapConstrainsWallToNearestCardinalBeforeEdgeOrEndpointSnap(){
  val canvas=IntSize(400,400);val zoom=100f;val pan=Offset.Zero
  val anchor=WorldPoint(0.0,0.0);val raw=WorldPoint(1.0,.6)
  val result=snapPoint(raw,anchor,null,canvas,zoom,pan,22f,true,gridStep=0.0)
  assertEquals(SnapKind.ORTHO,result.kind)
  assertEquals(0.0,result.point.y,1e-9)
  assertEquals(hypot(1.0,.6),result.point.x,1e-9)
 }
 @Test fun orthoSnapAllowsEndpointOnlyWhenEndpointLiesOnConstraintAxis(){
  val canvas=IntSize(400,400);val anchor=WorldPoint(0.0,0.0)
  val wall=WallItem("w",listOf(Vec2(.9,.1),Vec2(1.1,.1),Vec2(1.1,-.1),Vec2(.9,-.1)),0.0,2.7,Vec2(1.0,0.0),Vec2(2.0,0.0))
  val geometry=TypedGeometry(1,listOf(wall),emptyList(),emptyList(),emptyList())
  val aligned=snapPoint(WorldPoint(1.02,.03),anchor,geometry,canvas,100f,Offset.Zero,22f,true,gridStep=0.0)
  assertEquals(SnapKind.ENDPOINT,aligned.kind)
  assertEquals(1.0,aligned.point.x,1e-9);assertEquals(0.0,aligned.point.y,1e-9)
  val offAxis=snapPoint(WorldPoint(1.0,.45),anchor,geometry,canvas,100f,Offset.Zero,22f,true,gridStep=0.0)
  assertEquals(SnapKind.ORTHO,offAxis.kind)
  assertEquals(0.0,offAxis.point.y,1e-9)
 }
 @Test fun orthoSnapFindsIntersectionWithExistingWallOnConstraintRay(){
  val canvas=IntSize(400,400);val anchor=WorldPoint(0.0,0.0)
  val wall=WallItem("vertical",listOf(Vec2(.4,-.1),Vec2(.6,-.1),Vec2(.6,1.1),Vec2(.4,1.1)),0.0,2.7,Vec2(.5,-1.0),Vec2(.5,1.0))
  val geometry=TypedGeometry(1,listOf(wall),emptyList(),emptyList(),emptyList())
  val result=snapPoint(WorldPoint(.52,.04),anchor,geometry,canvas,100f,Offset.Zero,22f,true,gridStep=0.0)
  assertEquals(SnapKind.EDGE,result.kind)
  assertEquals(.5,result.point.x,1e-9);assertEquals(0.0,result.point.y,1e-9)
 }

}