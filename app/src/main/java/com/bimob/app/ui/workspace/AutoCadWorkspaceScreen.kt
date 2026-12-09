package com.bimob.app.ui.workspace

import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import androidx.compose.foundation.Canvas
import androidx.compose.material3.Text
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.runtime.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import com.bimob.app.AppVersion
import com.bimob.app.editor.*
import com.bimob.app.ui.blueprint.BlueprintTheme
import com.bimob.app.ui.blueprint.BlueprintPalette
import kotlin.math.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

private data class WC(val canvas:Color,val panel:Color,val accent:Color,val grid:Color,val major:Color,val dim:Color,val select:Color,val snap:Color,val ink:Color,val muted:Color,val fill:Color)
private fun wc(p:BlueprintPalette)=when(p.id){
 "blue"->WC(Color(0xFF0F233C),Color(0xFF142D4B),Color(0xFF00B4D8),Color(0xFF1D3554),Color(0xFF2B4567),Color(0xFF69BCE0),Color(0xFFFFB300),Color(0xFF00E676),Color(0xFFE6F2FF),Color(0xFF86A4C2),Color(0x3300B4D8))
 "paper"->WC(Color(0xFFF5F7FA),Color(0xFFE8EDF3),Color(0xFF0066CC),Color(0xFFE1E7EE),Color(0xFFCCD6E2),Color(0xFF327AA5),Color(0xFFD98B00),Color(0xFF008A55),Color(0xFF172033),Color(0xFF66758A),Color(0x220066CC))
 "cream"->WC(Color(0xFFFAF9F6),Color(0xFFF0EEE8),Color(0xFF2D7FA3),Color(0xFFE7E3DC),Color(0xFFD2CCC2),Color(0xFF6D777F),Color(0xFFB7791F),Color(0xFF2F8B60),Color(0xFF25282B),Color(0xFF77736C),Color(0x222D7FA3))
 "parchment"->WC(Color(0xFFF3EFE6),Color(0xFFE8E0D2),Color(0xFF2D7196),Color(0xFFE2D8C8),Color(0xFFCEC0AA),Color(0xFF78634D),Color(0xFFB66A24),Color(0xFF2F8B60),Color(0xFF2D2924),Color(0xFF776B5C),Color(0x222D7196))
 "slate"->WC(Color(0xFF262A30),Color(0xFF30363E),Color(0xFF00B4D8),Color(0xFF353C45),Color(0xFF454E59),Color(0xFF8995A3),Color(0xFFFFB300),Color(0xFF00E676),Color(0xFFE7EDF4),Color(0xFF9BA7B5),Color(0x3300B4D8))
 else->WC(Color(0xFF1E1F22),Color(0xFF25282D),Color(0xFF00B4D8),Color(0xFF30343A),Color(0xFF3A414A),Color(0xFF69BCE0),Color(0xFFFFB300),Color(0xFF00E676),Color(0xFFE7EDF4),Color(0xFF9BA7B5),Color(0x3300B4D8))
}
private val ribbonTools = mapOf(
 "ГЛАВНАЯ" to listOf("ОТРЕЗОК" to "LINE","ПОЛИЛИНИЯ" to "PLINE","СТЕНА" to "WALL","КОНТУР" to "RECT","ПЕРЕНЕСТИ" to "MOVE","ОТДЕЛИТЬ" to "DETACH","КОПИЯ" to "COPY","ОБРЕЗАТЬ" to "TRIM","СМЕЩЕНИЕ" to "OFFSET","ДВЕРЬ" to "DOOR","ОКНО" to "WINDOW","РАЗМЕР" to "DIM","УЗЕЛ" to "NODE"),
 "ПОСТРОЕНИЕ" to listOf("ОТРЕЗОК" to "LINE","ПОЛИЛИНИЯ" to "PLINE","СТЕНА" to "WALL","КОНТУР" to "RECT","ОКРУЖНОСТЬ" to "CIRCLE","ДУГА" to "ARC","УЗЕЛ" to "NODE"),
 "РЕДАКТИРОВАНИЕ" to listOf("ВЫБОР" to "SELECT","ПЕРЕНЕСТИ" to "MOVE","КОПИЯ" to "COPY","ПОВОРОТ" to "ROTATE","ЗЕРКАЛО" to "MIRROR","ОБРЕЗАТЬ" to "TRIM","УДЛИНИТЬ" to "EXTEND","СМЕЩЕНИЕ" to "OFFSET","УДАЛИТЬ" to "DELETE"),
 "АРХИТЕКТУРА" to listOf("СТЕНА" to "WALL","ДВЕРЬ" to "DOOR","ОКНО" to "WINDOW","УЗЕЛ" to "NODE","КОНТУР" to "RECT"),
 "BIM" to listOf("СТЕНА" to "WALL","УЗЕЛ" to "NODE","ДВЕРЬ" to "DOOR","ОКНО" to "WINDOW"),
 "АННОТАЦИИ" to listOf("РАЗМЕР" to "DIM","УЗЕЛ" to "NODE"),
 "СЛОИ" to listOf("ВЫБОР" to "SELECT","СТЕНА" to "WALL","ДВЕРЬ" to "DOOR","ОКНО" to "WINDOW"),
 "ВИД" to listOf("ПАНОРАМА" to "PAN","МАСШТАБ" to "ZOOM"),
 "ИНСТРУМЕНТЫ" to listOf("ВЫБОР" to "SELECT","УЗЕЛ" to "NODE","ПЕРЕНЕСТИ" to "MOVE","КОПИЯ" to "COPY","ПОВОРОТ" to "ROTATE","ЗЕРКАЛО" to "MIRROR","УДАЛИТЬ" to "DELETE"),
 "УПРАВЛЕНИЕ" to listOf("ВЫБОР" to "SELECT","ПАНОРАМА" to "PAN","МАСШТАБ" to "ZOOM","СЛОИ" to "NODE","НАСТРОЙКИ" to "NODE")
)
private val workspaceTabs = listOf("ГЛАВНАЯ","ПОСТРОЕНИЕ","РЕДАКТИРОВАНИЕ","АРХИТЕКТУРА","BIM","АННОТАЦИИ","СЛОИ","ВИД","ИНСТРУМЕНТЫ")
private val layers=listOf("A-WALL-MAIN","A-WALL-PART","A-DOOR-WIND","A-GRID-AXIS")

private data class ToolFeedbackInfo(val label:String,val description:String)
private data class ToolFeedbackEvent(val toolId:String,val longPress:Boolean,val sequence:Int)
private val toolFeedbackCatalog=mapOf(
 "SELECT" to ToolFeedbackInfo("Выбор","Выбор и перемещение объектов"),
 "WALL" to ToolFeedbackInfo("Стена","Создание и редактирование стен"),
 "ROOM" to ToolFeedbackInfo("Комната","Создание прямоугольной комнаты"),
 "DOOR" to ToolFeedbackInfo("Дверь","Размещение двери в существующей стене"),
 "WINDOW" to ToolFeedbackInfo("Окно","Размещение окна в существующей стене"),
 "LINE" to ToolFeedbackInfo("Линия","Построение прямого отрезка"),
 "RECT" to ToolFeedbackInfo("Прямоугольник","Построение прямоугольного контура"),
 "CIRCLE" to ToolFeedbackInfo("Круг","Построение окружности по центру и радиусу"),
 "ARC" to ToolFeedbackInfo("Дуга","Построение дугового сегмента"),
 "DIM" to ToolFeedbackInfo("Размер","Создание размерной аннотации"),
 "MOVE" to ToolFeedbackInfo("Перенос","Перемещение выбранного объекта"),
 "COPY" to ToolFeedbackInfo("Копия","Создание копии выбранного объекта"),
 "ROTATE" to ToolFeedbackInfo("Поворот","Поворот выбранного объекта"),
 "MIRROR" to ToolFeedbackInfo("Зеркало","Отражение объекта относительно оси"),
 "TRIM" to ToolFeedbackInfo("Обрезать","Обрезка геометрии по границе"),
 "EXTEND" to ToolFeedbackInfo("Удлинить","Удлинение элемента до границы"),
 "OFFSET" to ToolFeedbackInfo("Смещение","Создание параллельного смещённого элемента"),
 "DELETE" to ToolFeedbackInfo("Удалить","Удаление выбранного объекта"),
 "NODE" to ToolFeedbackInfo("Узлы","Просмотр и редактирование узлов соединения"),
 "PAN" to ToolFeedbackInfo("Панорама","Перемещение вида рабочего пространства"),
 "ZOOM" to ToolFeedbackInfo("Масштаб","Изменение масштаба рабочего вида"),
 "GRID" to ToolFeedbackInfo("Сетка","Показ или скрытие инженерной сетки"),
 "ORTHO" to ToolFeedbackInfo("Орто","Ограничение построения горизонталью и вертикалью"),
 "OSNAP" to ToolFeedbackInfo("Привязки","Привязка курсора к узлам и геометрии"),
 "LAYERS" to ToolFeedbackInfo("Слои","Просмотр и управление слоями чертежа"),
 "MATERIAL" to ToolFeedbackInfo("Материал","Назначение материала элементу"),
 "TABLE" to ToolFeedbackInfo("Стол","Размещение мебельного объекта «Стол»"),
 "BED" to ToolFeedbackInfo("Кровать","Размещение мебельного объекта «Кровать»"),
 "SOFA" to ToolFeedbackInfo("Диван","Размещение мебельного объекта «Диван»"),
 "WARDROBE" to ToolFeedbackInfo("Шкаф","Размещение мебельного объекта «Шкаф»"),
 "TOILET" to ToolFeedbackInfo("Унитаз","Размещение сантехнического объекта «Унитаз»"),
 "SINK" to ToolFeedbackInfo("Раковина","Размещение сантехнического объекта «Раковина»"),
 "BATH" to ToolFeedbackInfo("Ванна","Размещение сантехнического объекта «Ванна»"),
 "SHOWER" to ToolFeedbackInfo("Душ","Размещение сантехнического объекта «Душ»"),
 "CENTER" to ToolFeedbackInfo("Центр","Центрирование вида по рабочей области"),
 "VIEW3D" to ToolFeedbackInfo("3D","Переключение на трёхмерный вид"),
 "SETTINGS" to ToolFeedbackInfo("Настройки","Настройка параметров рабочего пространства")
)
private data class WorkspaceTool(val id:String,val label:String,val glyph:String,val implemented:Boolean)
private val nagaplasTools=listOf(
 WorkspaceTool("SELECT","Выбор","SELECT",true),WorkspaceTool("WALL","Стена","WALL",true),
 WorkspaceTool("ROOM","Комната","RECT",true),WorkspaceTool("DOOR","Дверь","DOOR",true),
 WorkspaceTool("WINDOW","Окно","WINDOW",true),WorkspaceTool("LINE","Линия","LINE",false),
 WorkspaceTool("RECT","Прямоугольник","RECT",false),WorkspaceTool("CIRCLE","Круг","CIRCLE",false),
 WorkspaceTool("ARC","Дуга","ARC",false),WorkspaceTool("DIM","Размер","DIM",false),
 WorkspaceTool("MOVE","Перенос","MOVE",true),WorkspaceTool("COPY","Копия","COPY",false),
 WorkspaceTool("ROTATE","Поворот","ROTATE",false),WorkspaceTool("MIRROR","Зеркало","MIRROR",false),
 WorkspaceTool("TRIM","Обрезать","TRIM",false),WorkspaceTool("EXTEND","Удлинить","EXTEND",false),
 WorkspaceTool("OFFSET","Смещение","OFFSET",false),WorkspaceTool("DELETE","Удалить","DELETE",true),
 WorkspaceTool("NODE","Узел","NODE",false),WorkspaceTool("PAN","Панорама","PAN",false),
 WorkspaceTool("ZOOM","Масштаб","ZOOM",true),WorkspaceTool("GRID","Сетка","GRID",true),
 WorkspaceTool("ORTHO","Орто","GRID",true),WorkspaceTool("OSNAP","Привязки","NODE",true),
 WorkspaceTool("LAYERS","Слои","LAYERS",false),WorkspaceTool("MATERIAL","Материал","NODE",false),
 WorkspaceTool("TABLE","Стол","NODE",true),WorkspaceTool("BED","Кровать","NODE",true),
 WorkspaceTool("SOFA","Диван","NODE",true),WorkspaceTool("WARDROBE","Шкаф","NODE",true),
 WorkspaceTool("TOILET","Унитаз","NODE",true),WorkspaceTool("SINK","Раковина","NODE",true),
 WorkspaceTool("BATH","Ванна","NODE",true),WorkspaceTool("SHOWER","Душ","NODE",true)
)
private val nagaplasCatalog=mapOf("TABLE" to CatalogPreset.TABLE,"BED" to CatalogPreset.BED,"SOFA" to CatalogPreset.SOFA,"WARDROBE" to CatalogPreset.WARDROBE,"TOILET" to CatalogPreset.TOILET,"SINK" to CatalogPreset.SINK,"BATH" to CatalogPreset.BATH,"SHOWER" to CatalogPreset.SHOWER)

@Composable fun AutoCadWorkspaceScreen(projectName:String,editor:NativeEditorViewModel,onBack:()->Unit,onSave:()->Unit,onExport:()->Unit,onImport:()->Unit={},onSettings:()->Unit={},onProjects:()->Unit={},onNewProject:()->Unit={}){
 val palette=BlueprintTheme.active.value;val c=wc(palette);val state by editor.state.collectAsState();val camera by editor.camera.collectAsState();val g=state.typedGeometry
 var activeTool by remember{mutableStateOf("SELECT")};var cursor by remember{mutableStateOf(Vec2(0.0,0.0))}
 var menu by remember{mutableStateOf(false)};var infoMenu by remember{mutableStateOf(false)};var catalogMenu by remember{mutableStateOf(false)}
 var gridOn by remember{mutableStateOf(true)};var ortho by remember{mutableStateOf(true)};var snap by remember{mutableStateOf(true)}
 var pendingPoint by remember{mutableStateOf<Vec2?>(null)};var pendingResolvedEndpoint by remember{mutableStateOf<Vec2?>(null)};var pendingWallOperation by remember{mutableStateOf<WallEndpointOperationState?>(null)};var cursorSnap by remember{mutableStateOf(clearedWorkspaceSnap())};var catalogChoice by remember{mutableStateOf("TABLE")};var layer by remember{mutableStateOf("A-WALL-MAIN")}
 var status by remember{mutableStateOf("ГОТОВ")};var showThemes by remember{mutableStateOf(false)}
 var toolFeedback by remember{mutableStateOf<ToolFeedbackEvent?>(null)};var toolFeedbackSequence by remember{mutableIntStateOf(0)}
 fun showToolFeedback(toolId:String,longPress:Boolean):Int{toolFeedbackSequence++;toolFeedback=ToolFeedbackEvent(toolId,longPress,toolFeedbackSequence);return toolFeedbackSequence}
 LaunchedEffect(toolFeedback?.sequence){val event=toolFeedback?:return@LaunchedEffect;if(event.longPress)return@LaunchedEffect;delay(1000L);if(toolFeedback?.sequence==event.sequence)toolFeedback=null}
 val nodeHitRadiusPx=with(LocalDensity.current){32.dp.toPx()};val objectHitRadiusPx=with(LocalDensity.current){24.dp.toPx()};val snapAcquireRadiusPx=with(LocalDensity.current){24.dp.toPx()};val endpointPriorityRadiusPx=with(LocalDensity.current){24.dp.toPx()};val snapHysteresisPx=with(LocalDensity.current){6.dp.toPx()}
 var moveGesture by remember{mutableStateOf<Pair<String,String>?>(null)};var selectedNodeId by remember{mutableStateOf<String?>(null)};var cursorMarkerVisible by remember{mutableStateOf(false)}
  fun clearEndpointPreview(){pendingPoint=null;pendingResolvedEndpoint=null;pendingWallOperation=null;cursorSnap=clearedWorkspaceSnap();cursorMarkerVisible=false}
 BoxWithConstraints(Modifier.fillMaxSize().background(c.canvas)){
  val cw=maxWidth/104;val ch=maxHeight/48
  fun at(col:Int,row:Int,w:Int,h:Int)=Modifier.offset(cw*col,ch*row).size(cw*w,ch*h)
  fun toolRegion(i:Int)=NagaplasWorkspaceLayout.tools[i].rect
  // Q0001: the full registered A1:L3 region is one brand/menu hit target.
  Box(at(0,0,12,3).background(c.panel).border(.5.dp,c.grid).clickable{menu=!menu},Alignment.Center){Row(Modifier.fillMaxSize().padding(horizontal=2.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center){BrandMark(c);Text("NAGAPLAS",color=c.ink,fontSize=8.sp,fontFamily=FontFamily.Monospace,fontWeight=FontWeight.Bold,maxLines=1)}}
  // Reserved cells are intentionally left empty.
  val quick=listOf("SELECT","WALL","ROOM","DOOR","WINDOW","CATALOG","SAVE")
  val quickRects=listOf(20,27,34,41,55,62,69)
  quick.forEachIndexed{i,tool->val col=quickRects[i];val label=when(tool){"SELECT"->"ВЫБОР";"WALL"->"СТЕНА";"ROOM"->"КОМНАТА";"DOOR"->"ДВЕРЬ";"WINDOW"->"ОКНО";"CATALOG"->"КАТАЛОГ";else->"СОХРАНИТЬ"}
   Box(at(col,0,7,3).background(if(activeTool==tool)c.accent.copy(alpha=.12f)else c.panel).border(.5.dp,if(activeTool==tool)c.accent else c.grid).clickable{if(tool=="SAVE")onSave()else if(tool=="CATALOG"){catalogMenu=true;activeTool="CATALOG"}else activeTool=tool},Alignment.Center){Txt(label,c.ink,6.sp,center=true,max=1)}
  }
  Box(at(48,0,7,3).background(c.panel).border(.5.dp,c.grid),Alignment.Center){Txt((if(projectName.endsWith(".nas"))projectName else "$projectName.nas")+(if(state.canUndo)" *" else ""),c.ink,6.sp,max=1,center=true)}
  // Top command group coordinates from Q0011–Q0014.
  val commandButtons=listOf(76 to "DELETE",83 to "REDO",90 to "UNDO")
  commandButtons.forEach{(col,cmd)->Box(at(col,0,7,3).background(c.panel).border(.5.dp,c.grid).clickable{when(cmd){"DELETE"->editor.deleteSelection();"REDO"->editor.redo();"UNDO"->editor.undo()}},Alignment.Center){CadVectorIcon(cadGlyph(cmd),c.accent,iconSizeDp=14f)}}
  Box(at(97,0,7,3).background(c.panel).border(.5.dp,c.grid).clickable{showThemes=!showThemes},Alignment.Center){
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly,verticalAlignment=Alignment.CenterVertically){BlueprintTheme.palettes.forEach{theme->Canvas(Modifier.size(8.dp)){drawCircle(when(theme.id){"cream"->Color(0xFFFAF9F6);"dark"->Color(0xFF1E1F22);"blue"->Color(0xFF0F233C);"parchment"->Color(0xFFF3EFE6);else->Color(0xFF262A30)});if(BlueprintTheme.active.value.id==theme.id)drawCircle(c.accent,style=Stroke(1.3.dp.toPx()))}}}
  }
  // 34 vector tool slots, each anchored to a 3x3 cell rectangle.
  nagaplasTools.forEachIndexed{i,t->val r=toolRegion(i);val isActive=activeTool==t.id
   Box(at(r.left,r.top,r.width,r.height).background(if(isActive)c.accent.copy(alpha=.12f)else c.panel).border(if(isActive)1.dp else .4.dp,if(isActive)c.accent else c.grid)
    .semantics{contentDescription=t.label;role=androidx.compose.ui.semantics.Role.Button;selected=isActive}
    .pointerInput(t.id,t.implemented,camera.zoom){awaitEachGesture{val down=awaitFirstDown(requireUnconsumed=false);val outcome=withTimeoutOrNull(500L){while(true){val event=awaitPointerEvent();val change=event.changes.firstOrNull{it.id==down.id}?:return@withTimeoutOrNull 2;if(!change.pressed)return@withTimeoutOrNull 1;if((change.position-down.position).getDistance()>viewConfiguration.touchSlop)return@withTimeoutOrNull 2};2};if(outcome==null){val seq=showToolFeedback(t.id,true);var held=true;while(held){val event=awaitPointerEvent();val change=event.changes.firstOrNull{it.id==down.id};if(change==null||!change.pressed||(change.position-down.position).getDistance()>viewConfiguration.touchSlop)held=false else change.consume()};if(toolFeedback?.sequence==seq)toolFeedback=null}else if(outcome==1){showToolFeedback(t.id,false);if(!t.implemented){status="ИНСТРУМЕНТ «${t.label}» ЕЩЁ НЕ РЕАЛИЗОВАН"}else when(t.id){"GRID"->gridOn=!gridOn;"ORTHO"->{ortho=!ortho;pendingPoint?.let{if(pendingWallOperation!=null){pendingWallOperation=updateWallEndpointOperation(pendingWallOperation!!,cursorSnap,ortho);pendingResolvedEndpoint=pendingWallOperation?.resolvedEndpoint}else pendingResolvedEndpoint=cursor}};"OSNAP"->snap=!snap;"ZOOM"->{clearEndpointPreview();editor.setCamera(camera.zoom*1.25f,camera.panX,camera.panY);activeTool=t.id};"DELETE"->{clearEndpointPreview();editor.deleteSelection()};in nagaplasCatalog.keys->{clearEndpointPreview();catalogChoice=t.id;catalogMenu=true;activeTool="CATALOG"};else->{activeTool=t.id;clearEndpointPreview();status=t.label.uppercase()}}}else{var held=true;while(held){val event=awaitPointerEvent();val change=event.changes.firstOrNull{it.id==down.id};if(change==null||!change.pressed)held=false else change.consume()}}}},Alignment.Center){
    CadVectorIcon(cadGlyph(t.glyph),if(!t.implemented)c.muted else if(isActive)c.accent else c.ink,iconSizeDp=12f)
   }
  }
  Box(at(102,3,2,3).background(c.panel).border(.4.dp,c.grid),Alignment.Center){Txt("⋯",c.muted,6.sp,center=true)}
  // Q0050/Q0052: project navigator and layer list.
  Box(at(0,6,12,1).background(c.panel).border(.5.dp,c.grid).clickable{infoMenu=!infoMenu},Alignment.CenterStart){Txt("ПРОЕКТ  ▾",c.accent,6.sp,Modifier.padding(start=2.dp),bold=true)}
  Box(at(0,7,12,38).background(c.panel).border(.5.dp,c.grid)){
   Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(2.dp),verticalArrangement=Arrangement.spacedBy(3.dp)){
    Txt("ФАЙЛ",c.accent,6.sp,bold=true);Txt(projectName,c.ink,5.sp,max=2)
    Txt("УРОВНИ",c.accent,6.sp,bold=true);Txt("▣  Level 1 · 0.000",c.ink,5.sp)
    Txt("ЭЛЕМЕНТЫ",c.accent,6.sp,bold=true);RowProp("Стены",g?.walls?.size?.toString()?: "0",c);RowProp("Проёмы",g?.openings?.size?.toString()?: "0",c);RowProp("Объекты",g?.catalog?.size?.toString()?: "0",c)
    Txt("СЛОИ",c.accent,6.sp,bold=true)
    listOf("A-WALL-MAIN","A-WALL-PART","A-DOOR-WIND","A-GRID-AXIS").forEach{ln->Box(Modifier.fillMaxWidth().clickable{layer=ln}.background(if(layer==ln)c.accent.copy(alpha=.1f)else Color.Transparent).padding(2.dp)){Txt((if(layer==ln)"● "else"○ ")+ln,c.ink,5.sp,max=1)}}
   }
  }
  // Main viewport is M7:CN45. It is not inset by old side-panel padding.
  Box(at(12,6,80,39).background(c.canvas).border(.5.dp,c.grid)){
   VectorCanvas(Modifier.fillMaxSize(),c,g,state.activeLevelId.takeIf{it.isNotBlank()},state.topology?.nodes.orEmpty(),state.selection?.id,camera.zoom,camera.panX,camera.panY,gridOn,true,cursor,pendingPoint,pendingWallOperation?.resolvedEndpoint?:pendingResolvedEndpoint,snap,ortho,selectedNodeId?.takeIf{id->state.topology?.nodes?.any{it.id==id}==true},cursorMarkerVisible,objectHitRadiusPx,snapAcquireRadiusPx,endpointPriorityRadiusPx,snapHysteresisPx,activeTool=="MOVE",activeTool,{snapResult->val p=snapResult.point;cursorSnap=snapResult;cursor=p;cursorMarkerVisible=true;pendingPoint?.let{if(pendingWallOperation!=null){pendingWallOperation=updateWallEndpointOperation(pendingWallOperation!!,snapResult,ortho);pendingResolvedEndpoint=pendingWallOperation?.resolvedEndpoint}else pendingResolvedEndpoint=p}},{centroid,pan,zoomFactor,width,height->val v=transformViewport(camera.zoom,camera.panX,camera.panY,centroid.x,centroid.y,pan.x,pan.y,zoomFactor,width,height);editor.setCamera(v.zoom,v.panX,v.panY)},{tapSnap,screen,canvasSize->
    if(com.bimob.app.BuildConfig.DEBUG){
     val raw=workspaceScreenToWorld(screen.x.toDouble(),screen.y.toDouble(),canvasSize.width.toDouble(),canvasSize.height.toDouble(),camera.zoom.toDouble(),camera.panX.toDouble(),camera.panY.toDouble())
     val candidates=JSONArray()
     g?.walls?.forEach{wall->
      if(state.activeLevelId.isNotBlank()&&wall.levelId!=state.activeLevelId)return@forEach
      listOf(wall.axisStart,wall.axisEnd).forEach{endpoint->
       val distancePx=hypot(raw.x-endpoint.x,raw.y-endpoint.y)*camera.zoom.toDouble()
       if(distancePx.isFinite()&&distancePx<=snapAcquireRadiusPx.toDouble())candidates.put(JSONObject().put("kind","ENDPOINT").put("distancePx",distancePx).put("levelId",wall.levelId).put("wallId",wall.id).put("point",JSONObject().put("x",endpoint.x).put("y",endpoint.y)))
      }
      val a=wall.axisStart;val b=wall.axisEnd;val vx=b.x-a.x;val vy=b.y-a.y;val lengthSquared=vx*vx+vy*vy
      if(lengthSquared.isFinite()&&lengthSquared>1e-18){
       val t=((raw.x-a.x)*vx+(raw.y-a.y)*vy)/lengthSquared
       if(t.isFinite()&&t in 0.0..1.0){
        val projected=Vec2(a.x+t*vx,a.y+t*vy);val distancePx=hypot(raw.x-projected.x,raw.y-projected.y)*camera.zoom.toDouble()
        if(distancePx.isFinite()&&distancePx<=snapAcquireRadiusPx.toDouble())candidates.put(JSONObject().put("kind","EDGE").put("distancePx",distancePx).put("levelId",wall.levelId).put("wallId",wall.id).put("point",JSONObject().put("x",projected.x).put("y",projected.y)))
       }
      }
     }
     val log=JSONObject().put("phase","onWorldTap").put("pointerScreen",JSONObject().put("x",screen.x).put("y",screen.y)).put("rawWorld",JSONObject().put("x",raw.x).put("y",raw.y)).put("snapRadiusPx",snapAcquireRadiusPx).put("endpointPriorityPx",endpointPriorityRadiusPx).put("candidates",candidates).put("chosen",JSONObject().put("kind",tapSnap.kind.name).put("wallId",tapSnap.wallId).put("distancePx",hypot(raw.x-tapSnap.point.x,raw.y-tapSnap.point.y)*camera.zoom.toDouble()).put("point",JSONObject().put("x",tapSnap.point.x).put("y",tapSnap.point.y))).put("osnapEnabled",snap).put("activeTool",activeTool).put("activeLevelId",state.activeLevelId).put("pendingStart",pendingPoint?.let{JSONObject().put("x",it.x).put("y",it.y)}?:JSONObject.NULL)
     Log.d("NGPS_TAP_SNAP",log.toString())
    }
    val p=tapSnap.point;cursorSnap=tapSnap
    when(activeTool){
     "WALL","LINE"->{
      val first=pendingPoint
      if(first==null){pendingPoint=p;pendingWallOperation=beginWallEndpointOperation(p,tapSnap,ortho);pendingResolvedEndpoint=pendingWallOperation?.resolvedEndpoint;status="УКАЖИТЕ КОНЕЧНУЮ ТОЧКУ"}
      else{
       val operation=pendingWallOperation?:beginWallEndpointOperation(first,tapSnap,ortho);val q=commitWallEndpointOperation(operation,tapSnap,ortho)
       val before=editor.state.value;val created=editor.createWall(first.x,first.y,q.x,q.y,.2,"ОСЬ");val after=editor.state.value
       if(com.bimob.app.BuildConfig.DEBUG)Log.d("NGPS_TAP_SNAP",JSONObject().put("phase","wall_commit").put("start",JSONObject().put("x",first.x).put("y",first.y)).put("resolvedEnd",JSONObject().put("x",q.x).put("y",q.y)).put("snapKind",tapSnap.kind.name).put("snapWallId",tapSnap.wallId).put("created",created).put("wallCountBefore",before.typedGeometry?.walls?.size?:0).put("wallCountAfter",after.typedGeometry?.walls?.size?:0).put("renderJoinCountBefore",before.geometry?.wallJoinIds?.size?:0).put("renderJoinCountAfter",after.geometry?.wallJoinIds?.size?:0).put("error",after.error).toString())
       clearEndpointPreview();status=if(created)"СТЕНА СОЗДАНА" else editor.state.value.error?:"НЕ УДАЛОСЬ СОЗДАТЬ СТЕНУ"
      }
     }
     "ROOM","RECT"->{val first=pendingPoint;if(first==null){pendingPoint=p;pendingResolvedEndpoint=p;pendingWallOperation=null;status="УКАЖИТЕ ПРОТИВОПОЛОЖНЫЙ УГОЛ"}else{val x=min(first.x,p.x);val y=min(first.y,p.y);val created=editor.createRoom(x,y,abs(p.x-first.x),abs(p.y-first.y),.2,"ОСЬ");clearEndpointPreview();status=if(created)"КОМНАТА СОЗДАНА" else editor.state.value.error?:"НЕ УДАЛОСЬ СОЗДАТЬ КОМНАТУ"}}
     "DOOR"->{if(editor.createOpening("DOOR",p.x,p.y))status="ДВЕРЬ РАЗМЕЩЕНА" else status="НЕ НАЙДЕНА СТЕНА ДЛЯ ДВЕРИ"}
     "WINDOW"->{if(editor.createOpening("WINDOW",p.x,p.y))status="ОКНО РАЗМЕЩЕНО" else status="НЕ НАЙДЕНА СТЕНА ДЛЯ ОКНА"}
     "DETACH"->{val hit=state.typedGeometry?.let{hitTestTypedGeometry(screen,it,canvasSize,camera.zoom,Offset(camera.panX,camera.panY),objectHitRadiusPx)};if(hit?.kind==EditorElementKind.WALL){editor.selectElement(hit);status=if(editor.detachWall(hit.id))"СТЕНА ОТДЕЛЕНА: СОСЕДНИЕ ОСИ НЕ ИЗМЕНЕНЫ" else editor.state.value.error?:"НЕ УДАЛОСЬ ОТДЕЛИТЬ СТЕНУ"}else status="ВЫБЕРИТЕ СТЕНУ ДЛЯ ОТДЕЛЕНИЯ"}
     "CATALOG"->{val preset=nagaplasCatalog[catalogChoice]?:CatalogPreset.TABLE;editor.createCatalog(preset,p.x,p.y,0.0);status="ОБЪЕКТ ДОБАВЛЕН"}
     else->{val node=nearestTopologyNodeHit(p,state.topology?.nodes.orEmpty(),camera.zoom,nodeHitRadiusPx);if(node!=null){selectedNodeId=node.id;status="УЗЕЛ ${node.id} · DEG ${node.degree}"}else{selectedNodeId=null;val hit=state.typedGeometry?.let{hitTestTypedGeometry(screen,it,canvasSize,camera.zoom,Offset(camera.panX,camera.panY),objectHitRadiusPx)};editor.selectElement(hit);status=if(hit==null)"ВЫБОР" else"ОБЪЕКТ ВЫБРАН"}}
    }
   },
   onWorldDragStart = { _,_,_,hit ->
    if(activeTool=="MOVE"){
     editor.selectElement(hit)
     if(hit?.kind==EditorElementKind.WALL){
      val gestureId=editor.beginGesture()
      if(gestureId!=null){moveGesture=hit.id to gestureId;status="ПЕРЕМЕЩЕНИЕ СТЕНЫ"}
      else{moveGesture=null;status="НЕ УДАЛОСЬ НАЧАТЬ ПЕРЕМЕЩЕНИЕ"}
     }else{moveGesture=null;status="ВЫБЕРИТЕ СТЕНУ ДЛЯ ПЕРЕМЕЩЕНИЯ"}
    }
   },
   onWorldDrag = { dx,dy ->
    if(com.bimob.app.BuildConfig.DEBUG)Log.d("NGPS_DRAG",JSONObject().put("phase","onWorldDrag").put("deltaToNative",JSONObject().put("x",dx).put("y",dy)).put("activeTool",activeTool).put("activeLevelId",state.activeLevelId).put("selectedWallId",moveGesture?.first).put("osnapEnabled",snap).toString())
    val active=moveGesture
    if(active!=null&&!editor.moveWall(active.first,dx,dy)){val cancelled=editor.cancelGesture(active.second);moveGesture=null;clearEndpointPreview();status=if(cancelled)"ПЕРЕМЕЩЕНИЕ ОТМЕНЕНО: ОШИБКА CORE" else "ОШИБКА CORE: ОТМЕНА НЕ УДАЛАСЬ"}
   },
   onWorldDragEnd = {
    val active=moveGesture
    if(active!=null){val committed=editor.commitGesture(active.second);if(committed)status="СТЕНА ПЕРЕМЕЩЕНА" else{val cancelled=editor.cancelGesture(active.second);status=if(cancelled)"ПЕРЕМЕЩЕНИЕ ОТМЕНЕНО: ОШИБКА ФИКСАЦИИ" else "ОШИБКА ФИКСАЦИИ И ОТМЕНЫ"}}
    moveGesture=null
    if(shouldClearEndpointPreviewAfterWorldDrag(active!=null))clearEndpointPreview()
   },
   onWorldDragCancel = {
    val active=moveGesture
    if(active!=null){val cancelled=editor.cancelGesture(active.second);status=if(cancelled)"ПЕРЕМЕЩЕНИЕ ОТМЕНЕНО" else "ОШИБКА ОТМЕНЫ ПЕРЕМЕЩЕНИЯ"}
    moveGesture=null
    if(shouldClearEndpointPreviewAfterWorldDrag(active!=null))clearEndpointPreview()
   })
   Txt("GRID 104×48 · ${activeTool}",c.muted,5.sp,Modifier.align(Alignment.TopStart).padding(2.dp));Txt("X ${"%.3f".format(cursor.x)}  Y ${"%.3f".format(cursor.y)}",c.accent,5.sp,Modifier.align(Alignment.BottomStart).padding(2.dp))
   state.error?.let{Txt(it,c.dim,5.sp,Modifier.align(Alignment.BottomCenter).background(c.panel).padding(2.dp),max=2)}
  }
  // Q0051/Q0053: Inspector.
  Box(at(92,6,12,1).background(c.panel).border(.5.dp,c.grid),Alignment.Center){Row(Modifier.fillMaxSize(),verticalAlignment=Alignment.CenterVertically){Txt("ИНСПЕКТОР",c.accent,5.5.sp,Modifier.weight(1f),bold=true);Txt("⋮",c.accent,7.sp,Modifier.clickable{infoMenu=!infoMenu}.padding(horizontal=2.dp))}}
  Box(at(92,7,12,38).background(c.panel).border(.5.dp,c.grid)){
   Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(2.dp),verticalArrangement=Arrangement.spacedBy(2.dp)){
    Header("ВЫБРАННЫЙ ОБЪЕКТ",c)
    val sel=state.selection
    if(sel==null)RowProp("Selection","Нет",c)else{RowProp("Тип",sel.kind.name,c);RowProp("ID",sel.id.take(10),c)}
    val wall=g?.walls?.firstOrNull{it.id==sel?.id}
    if(wall!=null){RowProp("L", "${(hypot(wall.axisEnd.x-wall.axisStart.x,wall.axisEnd.y-wall.axisStart.y)*1000).roundToInt()} мм",c);RowProp("B","${(hypot(wall.corners[0].x-wall.corners[3].x,wall.corners[0].y-wall.corners[3].y)*1000).roundToInt()} мм",c);RowProp("H","${(wall.height*1000).roundToInt()} мм",c);listOf(100,120,200,300,400).forEach{v->ButtonMiniFit("${v} мм",c,{editor.updateSelectedProperty("thickness",v/1000.0)},Modifier.fillMaxWidth().height(18.dp),((hypot(wall.corners[0].x-wall.corners[3].x,wall.corners[0].y-wall.corners[3].y)*1000).roundToInt()==v))}}
    Header("СЛОЙ",c);Txt(layer,c.ink,5.sp,max=2);Header("ГЕОМЕТРИЯ CORE",c);RowProp("Узлы",state.topology?.nodes?.size?.toString()?: "—",c);RowProp("Сегменты",g?.walls?.size?.toString()?: "0",c);RowProp("Undo",if(state.canUndo)"READY"else"EMPTY",c);RowProp("Redo",if(state.canRedo)"READY"else"EMPTY",c)
   }
  }
  // Q0054 status row; each status indicator is interactive and grounded.
  Row(at(0,45,104,3).background(c.panel).border(.5.dp,c.grid),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(2.dp)){
   Txt("NAGAPLAS",c.accent,5.sp,bold=true);Txt(status,c.ink,5.sp,max=1);Spacer(Modifier.weight(1f))
   Txt("X ${"%.2f".format(cursor.x)}",c.muted,5.sp);Txt("Y ${"%.2f".format(cursor.y)}",c.muted,5.sp)
   listOf("GRID" to gridOn,"ORTHO" to ortho,"SNAP" to snap).forEach{(name,enabled)->Txt("${name} ${if(enabled)"ON"else"OFF"}",if(enabled)c.accent else c.muted,5.sp,Modifier.clickable{when(name){"GRID"->gridOn=!gridOn;"ORTHO"->{ortho=!ortho;pendingPoint?.let{if(pendingWallOperation!=null){pendingWallOperation=updateWallEndpointOperation(pendingWallOperation!!,cursorSnap,ortho);pendingResolvedEndpoint=pendingWallOperation?.resolvedEndpoint}else pendingResolvedEndpoint=cursor}};"SNAP"->snap=!snap}}.padding(horizontal=2.dp))}
   Txt("1:${"%.1f".format(camera.zoom)}",c.muted,5.sp);Txt(if(state.canUndo)"●"else"○",c.accent,5.sp)
  }
  if(menu)Box(at(0,3,12,14).background(c.panel).border(1.dp,c.accent).padding(2.dp)){
   Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(1.dp)){listOf("Новый","Проекты","Сохранить","Экспорт","Импорт","Настройка","Выход").forEach{item->Box(Modifier.weight(1f).fillMaxWidth().background(c.canvas).clickable{menu=false;when(item){"Новый"->onNewProject();"Проекты"->onProjects();"Сохранить"->onSave();"Экспорт"->onExport();"Импорт"->onImport();"Настройка"->onSettings();"Выход"->onBack()}},Alignment.CenterStart){Text(item,color=c.ink,fontSize=8.sp,maxLines=1,modifier=Modifier.padding(start=4.dp))}}}
  }
  if(showThemes)Box(at(84,3,20,12).background(c.panel).border(1.dp,c.accent).padding(2.dp)){Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(1.dp)){BlueprintTheme.palettes.forEach{theme->Box(Modifier.weight(1f).fillMaxWidth().clickable{BlueprintTheme.select(theme);showThemes=false}.background(if(BlueprintTheme.active.value==theme)c.accent.copy(alpha=.15f)else c.canvas),Alignment.CenterStart){Text(theme.label,color=if(BlueprintTheme.active.value==theme)c.accent else c.ink,fontSize=8.sp,maxLines=1,modifier=Modifier.padding(start=4.dp))}}}}
  if(catalogMenu)Box(at(35,12,22,18).background(c.panel).border(1.dp,c.accent).padding(2.dp)){Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(1.dp)){nagaplasCatalog.forEach{(key,preset)->Box(Modifier.fillMaxWidth().height(22.dp).clickable{catalogChoice=key;catalogMenu=false;activeTool="CATALOG";status="ВЫБЕРИТЕ ТОЧКУ РАЗМЕЩЕНИЯ: ${preset.label}"}.background(c.canvas),Alignment.CenterStart){Txt(preset.label,c.ink,6.sp,Modifier.padding(start=2.dp))};Box(Modifier.fillMaxWidth().height(20.dp).clickable{catalogMenu=false},Alignment.Center){Txt("ЗАКРЫТЬ",c.muted,5.sp)}}}}
  if(infoMenu)Box(at(92,6,12,10).background(c.panel).border(1.dp,c.accent).padding(2.dp)){Column{listOf("Инспектор","Настройки","Скрыть панель").forEach{Box(Modifier.fillMaxWidth().height(22.dp).clickable{infoMenu=false;when(it){"Настройки"->onSettings();"Скрыть панель"->status="СВОРАЧИВАНИЕ ПАНЕЛИ: ПОСЛЕДУЮЩИЙ ЭТАП"}},Alignment.CenterStart){Txt(it,c.ink,5.sp,Modifier.padding(2.dp))}}}}
   toolFeedback?.let{event->val tool=toolFeedbackCatalog[event.toolId];if(tool!=null)Box(at(38,42,28,3).background(c.panel).border(1.dp,c.accent),Alignment.Center){Text(if(event.longPress)tool.description else tool.label,color=c.ink,fontSize=8.sp,maxLines=2,overflow=TextOverflow.Ellipsis,textAlign=androidx.compose.ui.text.style.TextAlign.Center)}}
 }
}
@Composable private fun VectorCanvas(modifier:Modifier,c:WC,g:TypedGeometry?,currentLevelId:String?,nodes:List<NativeTopologyNode>,selected:String?,zoom:Float,px:Float,py:Float,grid:Boolean,weight:Boolean,cursor:Vec2,pendingStart:Vec2?,pendingEndpoint:Vec2?,snapEnabled:Boolean,ortho:Boolean,selectedNodeId:String?,cursorMarkerVisible:Boolean,objectHitRadiusPx:Float,snapThresholdPx:Float,endpointPriorityRadiusPx:Float,snapHysteresisPx:Float,wallMoveMode:Boolean,activeTool:String,onCursor:(WorkspaceSnapResult)->Unit,onViewportTransform:(Offset,Offset,Float,Float,Float)->Unit,onWorldTap:(WorkspaceSnapResult,Offset,IntSize)->Unit,onWorldDragStart:(Vec2,Offset,IntSize,EditorSelection?)->Unit,onWorldDrag:(Double,Double)->Unit,onWorldDragEnd:()->Unit,onWorldDragCancel:()->Unit){
 val latestWorldTap by rememberUpdatedState(onWorldTap)
 val latestViewportTransform by rememberUpdatedState(onViewportTransform)
 val latestGeometry by rememberUpdatedState(g)
 val latestCurrentLevelId by rememberUpdatedState(currentLevelId)
 val latestZoom by rememberUpdatedState(zoom)
 val latestPanX by rememberUpdatedState(px)
 val latestPanY by rememberUpdatedState(py)
 val latestWorldDragStart by rememberUpdatedState(onWorldDragStart)
 val latestWorldDrag by rememberUpdatedState(onWorldDrag)
 val latestWorldDragEnd by rememberUpdatedState(onWorldDragEnd)
 val latestWorldDragCancel by rememberUpdatedState(onWorldDragCancel)
 val latestOnCursor by rememberUpdatedState(onCursor)
 val latestSnapEnabled by rememberUpdatedState(snapEnabled)
 val latestSnapThresholdPx by rememberUpdatedState(snapThresholdPx)
 val latestEndpointPriorityRadiusPx by rememberUpdatedState(endpointPriorityRadiusPx)
 val latestSnapHysteresisPx by rememberUpdatedState(snapHysteresisPx)
 val latestObjectHitRadiusPx by rememberUpdatedState(objectHitRadiusPx)
 val latestWallMoveMode by rememberUpdatedState(wallMoveMode)
 Canvas(modifier.clipToBounds()
  .pointerInput(Unit){awaitEachGesture{awaitFirstDown(requireUnconsumed=false);var event=awaitPointerEvent();while(event.changes.count{it.pressed}<2){if(event.changes.none{it.pressed})return@awaitEachGesture;event=awaitPointerEvent()};do{if(event.changes.count{it.pressed}>=2){val active=event.changes.filter{it.pressed};val cx=active.map{it.position.x}.average().toFloat();val cy=active.map{it.position.y}.average().toFloat();val px0=active.map{it.previousPosition.x}.average().toFloat();val py0=active.map{it.previousPosition.y}.average().toFloat();val currentSpan=active.map{hypot(it.position.x-cx,it.position.y-cy)}.average().toFloat();val previousSpan=active.map{hypot(it.previousPosition.x-px0,it.previousPosition.y-py0)}.average().toFloat();val factor=if(previousSpan>0f)currentSpan/previousSpan else 1f;latestViewportTransform(Offset(cx,cy),Offset(cx-px0,cy-py0),factor,size.width.toFloat(),size.height.toFloat());active.forEach{it.consume()}};event=awaitPointerEvent()}while(event.changes.any{it.pressed})}}
    // Keep the drag detector stable while MOVE changes selection and geometry; mutable pointerInput keys cancel the gesture before commit.
  .pointerInput(Unit) {
   awaitEachGesture {
    val down = awaitFirstDown(requireUnconsumed = false)
    val slopChange = awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
    if (slopChange == null) {
     // A tap never began a drag; do not cancel the active wall-drawing preview.
    } else {
     val startPosition = down.position
     val startRaw = workspaceScreenToWorld(
      startPosition.x.toDouble(), startPosition.y.toDouble(),
      size.width.toDouble(), size.height.toDouble(),
      latestZoom.toDouble(), latestPanX.toDouble(), latestPanY.toDouble()
     )
     val moveHit = resolveMoveWallHit(
      screen = startPosition,
      geometry = latestGeometry,
      canvas = IntSize(size.width, size.height),
      zoom = latestZoom,
      pan = Offset(latestPanX, latestPanY),
      radiusPx = latestObjectHitRadiusPx,
      wallMoveMode = latestWallMoveMode
     )
     val excludeWallId = moveHit.excludeWallId
     val startSnap = if (latestSnapEnabled) {
      snapWorkspaceCandidate(
       startRaw, latestGeometry, latestZoom, latestSnapThresholdPx,
       latestEndpointPriorityRadiusPx, excludeWallId = excludeWallId,
       currentLevelId = latestCurrentLevelId
      )
     } else WorkspaceSnapResult(startRaw, WorkspaceSnapKind.NONE)
     val wallMoveContext = if (latestWallMoveMode) {
      moveHit.selection?.takeIf { it.kind == EditorElementKind.WALL }?.let { selection ->
       latestGeometry?.walls?.firstOrNull { it.id == selection.id }?.let { wall ->
        WorkspaceWallMoveSnapContext(wall.id, startRaw, wall.axisStart, wall.axisEnd)
       }
      }
     } else null
     var dragState: WorkspaceDragSnapState? =
      WorkspaceDragSnapState(startSnap.point, startSnap, excludeWallId, wallMoveContext)
     latestOnCursor(startSnap)
     latestWorldDragStart(startSnap.point, startPosition, IntSize(size.width, size.height), moveHit.selection)

     fun applyResolvedPosition(position: Offset) {
      val raw = workspaceScreenToWorld(
       position.x.toDouble(), position.y.toDouble(),
       size.width.toDouble(), size.height.toDouble(),
       latestZoom.toDouble(), latestPanX.toDouble(), latestPanY.toDouble()
      )
      val current = dragState ?: return
      val update = updateWorkspaceDragSnap(
       current, raw, latestGeometry, latestZoom, latestSnapThresholdPx,
       latestEndpointPriorityRadiusPx, latestSnapHysteresisPx, latestSnapEnabled,
       latestCurrentLevelId
      )
      dragState = update.state
      if (com.bimob.app.BuildConfig.DEBUG) {
       val candidates = JSONArray()
       latestGeometry?.walls?.forEach { wall ->
        if (wall.id == current.excludeWallId || (latestCurrentLevelId != null && wall.levelId != latestCurrentLevelId)) return@forEach
        listOf(wall.axisStart, wall.axisEnd).forEach { endpoint ->
         val distancePx = hypot(raw.x - endpoint.x, raw.y - endpoint.y) * latestZoom.toDouble()
         if (distancePx.isFinite() && distancePx <= latestSnapThresholdPx.toDouble()) {
          candidates.put(JSONObject().put("kind","ENDPOINT").put("distancePx",distancePx).put("levelId",wall.levelId).put("wallId",wall.id))
         }
        }
        val a = wall.axisStart; val b = wall.axisEnd
        val vx = b.x - a.x; val vy = b.y - a.y
        val lengthSquared = vx * vx + vy * vy
        if (lengthSquared.isFinite() && lengthSquared > 1e-18) {
         val t = ((raw.x-a.x)*vx+(raw.y-a.y)*vy)/lengthSquared
         if (t.isFinite() && t in 0.0..1.0) {
          val projected = Vec2(a.x+t*vx,a.y+t*vy)
          val distancePx = hypot(raw.x-projected.x,raw.y-projected.y)*latestZoom.toDouble()
          if (distancePx.isFinite() && distancePx <= latestSnapThresholdPx.toDouble()) {
           candidates.put(JSONObject().put("kind","EDGE").put("distancePx",distancePx).put("levelId",wall.levelId).put("wallId",wall.id))
          }
         }
        }
       }
       val chosenDistancePx = hypot(raw.x-update.resolved.point.x,raw.y-update.resolved.point.y)*latestZoom.toDouble()
       val log = JSONObject()
        .put("phase","updateWorkspaceDragSnap/resolvedWorldDragDelta")
        .put("pointerScreen",JSONObject().put("x",position.x).put("y",position.y))
        .put("snapRadiusPx",latestSnapThresholdPx)
        .put("endpointPriorityPx",latestEndpointPriorityRadiusPx)
        .put("candidates",candidates)
        .put("chosen",JSONObject().put("kind",update.resolved.kind.name).put("distancePx",chosenDistancePx).put("levelId",latestGeometry?.walls?.firstOrNull{it.id==update.resolved.wallId}?.levelId).put("wallId",update.resolved.wallId))
        .put("resolvedWorld",JSONObject().put("x",update.resolved.point.x).put("y",update.resolved.point.y))
        .put("deltaToNative",JSONObject().put("x",update.delta.x).put("y",update.delta.y))
        .put("osnapEnabled",latestSnapEnabled)
        .put("activeTool",activeTool)
        .put("activeLevelId",latestCurrentLevelId)
        .put("selectedWallId",moveHit.selection?.takeIf{it.kind==EditorElementKind.WALL}?.id)
        .put("excludeWallId",current.excludeWallId)
       Log.d("NGPS_DRAG",log.toString())
      }
      latestOnCursor(update.resolved)
      if (shouldApplyWorldDragDelta(update.delta)) {
       latestWorldDrag(update.delta.x, update.delta.y)
      }
     }

     // Include touch-slop movement, then resolve every event including the final pointer-up.
     applyResolvedPosition(slopChange.position)
     slopChange.consume()
     var finished = false
     while (!finished) {
      val event = awaitPointerEvent()
      val pressed = event.changes.count { it.pressed }
      val change = event.changes.firstOrNull { it.id == down.id }
      if (pressed > 1 || change == null) {
       latestWorldDragCancel()
       finished = true
      } else {
       applyResolvedPosition(change.position)
       change.consume()
       if (!change.pressed) {
        latestWorldDragEnd()
        finished = true
       }
      }
     }
     dragState = null
    }
   }
  }
    .pointerInput(g,selected,zoom,px,py,snapEnabled,snapThresholdPx,endpointPriorityRadiusPx,snapHysteresisPx,currentLevelId){detectTapGestures{t->val raw=workspaceScreenToWorld(t.x.toDouble(),t.y.toDouble(),size.width.toDouble(),size.height.toDouble(),zoom.toDouble(),px.toDouble(),py.toDouble());val snapResult=if(snapEnabled)snapWorkspaceCandidate(raw,g,zoom,snapThresholdPx,endpointPriorityRadiusPx,currentLevelId=currentLevelId)else WorkspaceSnapResult(raw,WorkspaceSnapKind.NONE);onCursor(snapResult);latestWorldTap(snapResult,t,IntSize(size.width,size.height))}}){
  val center=Offset(size.width/2+px,size.height/2+py);fun s(v:Vec2):Offset{val screen=workspaceWorldToScreen(v,size.width.toDouble(),size.height.toDouble(),zoom.toDouble(),px.toDouble(),py.toDouble());return Offset(screen.x.toFloat(),screen.y.toFloat())}
  if(grid){val step=zoom*.1f;val major=zoom; if(step>3){var x=((center.x%step)+step)%step;while(x<size.width){drawLine(c.grid,Offset(x,0f),Offset(x,size.height),.45f);x+=step};var y=((center.y%step)+step)%step;while(y<size.height){drawLine(c.grid,Offset(0f,y),Offset(size.width,y),.45f);y+=step}};if(major>8){var x=((center.x%major)+major)%major;while(x<size.width){drawLine(c.major,Offset(x,0f),Offset(x,size.height),.65f);x+=major};var y=((center.y%major)+major)%major;while(y<size.height){drawLine(c.major,Offset(0f,y),Offset(size.width,y),.65f);y+=major}}}
  g?.joins?.forEach{j->val path=Path().apply{j.corners.forEachIndexed{i,v->val q=s(v);if(i==0)moveTo(q.x,q.y)else lineTo(q.x,q.y)};close()};drawPath(path,c.fill);drawPath(path,c.dim,style=Stroke(.7f))}
  g?.walls?.forEach{w->val path=Path().apply{w.corners.forEachIndexed{i,v->val q=s(v);if(i==0)moveTo(q.x,q.y)else lineTo(q.x,q.y)};close()};drawPath(path,if(w.id==selected)c.select.copy(alpha=.18f)else c.fill);clipPath(path){val xs=w.corners.map{ s(it).x };val ys=w.corners.map{ s(it).y };val left=xs.minOrNull()?:0f;val right=xs.maxOrNull()?:0f;val top=ys.minOrNull()?:0f;val bottom=ys.maxOrNull()?:0f;var hx=left-(bottom-top);while(hx<right){drawLine(if(w.id==selected)c.select.copy(alpha=.5f)else c.ink.copy(alpha=.42f),Offset(hx,top),Offset(hx+(bottom-top),bottom),.55f);hx+=5f}};drawPath(path,if(w.id==selected)c.select else c.ink,style=Stroke(if(weight)1.8f else .9f));val a=s(w.axisStart);val b=s(w.axisEnd);drawLine(if(w.id==selected)c.select else c.dim,a,b,.65f,pathEffect=PathEffect.dashPathEffect(floatArrayOf(7f,4f,2f,4f)));if(w.id==selected)listOf(a,b).forEach{drawRect(c.select,Offset(it.x-3,it.y-3),Size(6f,6f))}}
  g?.openings?.forEach{o->val wall=g.walls.firstOrNull{it.id==o.hostWallId}?:return@forEach;val dx=wall.axisEnd.x-wall.axisStart.x;val dy=wall.axisEnd.y-wall.axisStart.y;val len=hypot(dx,dy);if(len>1e-6){val ux=dx/len;val uy=dy/len;val a=s(Vec2(o.center.x-ux*o.width/2,o.center.y-uy*o.width/2));val b=s(Vec2(o.center.x+ux*o.width/2,o.center.y+uy*o.width/2));drawLine(c.canvas,a,b,5f);drawLine(c.dim,a,b,.8f);if(o.kind=="WINDOW"){val n=Offset(-(b.y-a.y)*.07f,(b.x-a.x)*.07f);drawLine(c.dim,a+n,b+n,.8f);drawLine(c.dim,a-n,b-n,.8f)}else drawArc(c.dim,0f,90f,false,Offset(a.x-(o.width*zoom).toFloat(),a.y-(o.width*zoom).toFloat()),Size((o.width*zoom*2).toFloat(),(o.width*zoom*2).toFloat()),style=Stroke(.7f))}}
  g?.catalog?.forEach{o->val q=s(o.center);drawRect(c.dim,Offset(q.x-(o.width*zoom/2).toFloat(),q.y-(o.depth*zoom/2).toFloat()),Size((o.width*zoom).toFloat(),(o.depth*zoom).toFloat()),style=Stroke(1f))}
  nodes.forEach{node->val point=s(Vec2(node.xMeters,node.yMeters));val chosen=node.id==selectedNodeId;drawCircle(if(chosen)c.accent else c.snap,if(node.degree>=3)9.dp.toPx() else 7.dp.toPx(),point,style=Stroke(if(chosen)2.dp.toPx() else 1.6.dp.toPx()));drawCircle(if(chosen)c.accent else c.snap,if(node.degree>=3)4.dp.toPx() else 3.dp.toPx(),point);if(chosen)drawCircle(c.accent,16.dp.toPx(),point,style=Stroke(1.3.dp.toPx()))}
  val q=s(cursor);val previewEnd=pendingStart?.let{pendingEndpoint?:cursor}?:cursor;val previewScreen=s(previewEnd);pendingStart?.let{start->val p=s(start);drawLine(c.snap,p,previewScreen,1f,pathEffect=PathEffect.dashPathEffect(floatArrayOf(5f,4f)));drawCircle(c.snap,5f,p,style=Stroke(1.4f))};if(cursorMarkerVisible||pendingStart!=null)drawCircle(c.snap,if(pendingStart!=null)5f else 4f,previewScreen,style=Stroke(1.4f));val u=Offset(22f,size.height-22f);drawLine(c.accent,u,u+Offset(22f,0f),1.4f);drawLine(c.snap,u,u+Offset(0f,-22f),1.4f)
 }
}
@Composable private fun Properties(modifier:Modifier,c:WC,g:TypedGeometry?,sel:EditorSelection?,degree:Map<String,Int>,vm:NativeEditorViewModel,layer:String,layers:List<String>,choose:(String)->Unit,debug:()->Unit,onThickness:(Double)->Unit){
 val wall=g?.walls?.firstOrNull{it.id==sel?.id&&sel.kind==EditorElementKind.WALL}
 Column(modifier.background(c.panel).border(1.dp,c.grid).padding(3.dp),verticalArrangement=Arrangement.spacedBy(3.dp)){
  Header("СВОЙСТВА (WALL)",c)
  if(wall!=null){RowProp("ID / Слой",wall.id.take(7)+" · "+layer,c);RowProp("Длина L", "${(hypot(wall.axisEnd.x-wall.axisStart.x,wall.axisEnd.y-wall.axisStart.y)*1000).roundToInt()} мм",c);RowProp("Толщ. B","${(hypot(wall.corners[0].x-wall.corners[3].x,wall.corners[0].y-wall.corners[3].y)*1000).roundToInt()} мм",c);Row(Modifier.fillMaxWidth().height(22.dp),horizontalArrangement=Arrangement.spacedBy(1.dp)){ listOf(100,120,200,300,400).forEach { v -> ButtonMiniFit("$v",c,{vm.updateSelectedProperty("thickness",v/1000.0);onThickness(v/1000.0)},Modifier.weight(1f).fillMaxHeight(),((hypot(wall.corners[0].x-wall.corners[3].x,wall.corners[0].y-wall.corners[3].y)*1000).roundToInt()==v)) } }
  RowProp("Высота H","${(wall.height*1000).roundToInt()} мм",c);RowProp("Привязка","ОСЬ",c);RowProp("Угол ∠","${(Math.toDegrees(atan2(wall.axisEnd.y-wall.axisStart.y,wall.axisEnd.x-wall.axisStart.x))*10).roundToInt()/10.0}°",c);RowProp("N1","(${(wall.axisStart.x*1000).roundToInt()}, ${(wall.axisStart.y*1000).roundToInt()})",c);RowProp("N2","(${(wall.axisEnd.x*1000).roundToInt()}, ${(wall.axisEnd.y*1000).roundToInt()})",c);RowProp("Degree","d=${degree[key(wall.axisStart)]?:1}/${degree[key(wall.axisEnd)]?:1}",c);RowProp("Объём","— м³",c);RowProp("Материал","—",c);EditProp("L · м",hypot(wall.axisEnd.x-wall.axisStart.x,wall.axisEnd.y-wall.axisStart.y).toString(),c){it.toDoubleOrNull()?.let{v->vm.updateSelectedProperty("length",v)}};EditProp("H · м",wall.height.toString(),c){it.toDoubleOrNull()?.let{v->vm.updateSelectedProperty("height",v)}}
  }else RowProp("Выбор","Нет объекта",c)
  Header("СЛОИ (LAYERS)",c);layers.forEachIndexed{i,name->Row(Modifier.fillMaxWidth().clickable{choose(name)},verticalAlignment=Alignment.CenterVertically){Box(Modifier.size(6.dp).background(listOf(c.dim,c.select,c.snap,c.grid)[i]));Txt((if(name==layer)"● "else"○ ")+name,if(name==layer)c.accent else c.muted,6.sp,max=1)}}
  Header("ГРАФ ЯДРА C++20",c);RowProp("Узлы",vm.state.value.topology?.nodes?.size?.toString()?: "—",c);RowProp("Сегменты",g?.walls?.size?.toString()?: "—",c);RowProp("Комнаты","—",c);RowProp("Валид.",if(g!=null)"OK" else "—",c);ButtonMini("DEBUG GRAPH",c,debug,108.dp)
 }
}
@Composable private fun Header(t:String,c:WC){Txt(t,c.accent,7.sp,Modifier.fillMaxWidth().background(c.canvas).padding(vertical=2.dp),bold=true)}
@Composable private fun RowProp(a:String,b:String,c:WC){Column{Txt(a,c.muted,6.sp);Txt(b,c.ink,7.sp,max=1)}}
@Composable private fun EditProp(label:String,value:String,c:WC,commit:(String)->Unit){var v by remember(value){mutableStateOf(value)};Row(verticalAlignment=Alignment.CenterVertically){Txt(label,c.muted,6.sp,Modifier.width(27.dp));BasicTextField(v,{v=it},Modifier.weight(1f).border(.5.dp,c.grid).padding(2.dp),textStyle=TextStyle(color=c.ink,fontSize=7.sp,fontFamily=FontFamily.Monospace),singleLine=true);ButtonMini("↵",c,{commit(v)},16.dp)}}
@Composable private fun BrandMark(c:WC){
 Row(Modifier.width(28.dp).fillMaxHeight().padding(horizontal=3.dp),verticalAlignment=Alignment.CenterVertically){
  Canvas(Modifier.size(24.dp)){val a=Offset(size.width*.5f,size.height*.08f);val b=Offset(size.width*.08f,size.height*.92f);val d=Offset(size.width*.92f,size.height*.92f);val st=Stroke(2.2.dp.toPx(),cap=androidx.compose.ui.graphics.StrokeCap.Butt,join=androidx.compose.ui.graphics.StrokeJoin.Bevel);drawLine(c.accent,a,b,st.width);drawLine(c.accent,a,d,st.width);drawLine(c.accent,b,d,st.width);drawLine(c.accent,Offset(size.width*.31f,size.height*.65f),Offset(size.width*.69f,size.height*.65f),st.width)}
 }
}

@Composable private fun ToolDock(modifier:Modifier,c:WC,active:String,choose:(String)->Unit){
 Column(modifier.background(c.panel).border(1.dp,c.grid).verticalScroll(rememberScrollState()).padding(vertical=2.dp,horizontal=1.dp),verticalArrangement=Arrangement.spacedBy(2.dp),horizontalAlignment=Alignment.CenterHorizontally){
  val items=listOf("SELECT","RECT","CENTER","ZOOM","VIEW3D","LAYERS","SETTINGS","GRID")
  items.forEach { id ->
   val isActive=active==id
   val label=when(id){"SELECT"->"Курсор";"RECT"->"Рамка";"CENTER"->"Центр";"ZOOM"->"Масштаб";"VIEW3D"->"3D";"LAYERS"->"Слои";"SETTINGS"->"Настройки";else->"Сетка"}
   Box(Modifier.fillMaxWidth().height(42.dp).clickable{choose(id)}
     .semantics{contentDescription=label;role=androidx.compose.ui.semantics.Role.Button;selected=isActive}
     .background(if(isActive)c.accent.copy(alpha=.12f)else Color.Transparent)
     .border(if(isActive)1.dp else .5.dp,if(isActive)c.accent else c.grid),contentAlignment=Alignment.Center){
    CadVectorIcon(cadGlyph(id),if(isActive)c.accent else c.ink,iconSizeDp=22f)
   }
  }
 }
}
private fun cadGlyph(id:String)=when(id){
 "SELECT"->CadGlyph.SELECT
 "LINE"->CadGlyph.LINE
 "PLINE"->CadGlyph.POLYLINE
 "WALL"->CadGlyph.WALL
 "RECT"->CadGlyph.RECT
 "CIRCLE"->CadGlyph.CIRCLE
 "ARC"->CadGlyph.ARC
 "MOVE"->CadGlyph.MOVE
 "COPY"->CadGlyph.COPY
 "TRIM"->CadGlyph.TRIM
 "OFFSET"->CadGlyph.OFFSET
 "DOOR"->CadGlyph.DOOR
 "WINDOW"->CadGlyph.WINDOW
 "DIM"->CadGlyph.DIMENSION
 "NODE"->CadGlyph.NODE
 "ROTATE"->CadGlyph.ROTATE
 "MIRROR"->CadGlyph.MIRROR
 "EXTEND"->CadGlyph.EXTEND
 "DELETE"->CadGlyph.DELETE
 "PAN"->CadGlyph.PAN
 "ZOOM"->CadGlyph.ZOOM
 "VIEW3D"->CadGlyph.VIEW3D
 "LAYERS"->CadGlyph.LAYERS
 "SETTINGS"->CadGlyph.SETTINGS
 "GRID"->CadGlyph.GRID
 else->CadGlyph.NODE
}

@Composable private fun Tool(id:String,label:String,active:Boolean,c:WC,modifier:Modifier=Modifier,click:()->Unit){
 BoxWithConstraints(modifier.clickable{click()}.border(if(active)1.dp else 0.dp,c.accent).background(if(active)c.accent.copy(alpha=.12f)else Color.Transparent),contentAlignment=Alignment.Center){
  val iconDp=minOf(maxWidth.value*0.62f,maxHeight.value*0.43f,22f).coerceAtLeast(8f)
  Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){CadVectorIcon(cadGlyph(id),c.accent,iconSizeDp=iconDp);Txt(label,c.ink,6.sp,max=1,center=true)}
 }
}
@Composable private fun ButtonMini(text:String,c:WC,click:()->Unit,w:androidx.compose.ui.unit.Dp,active:Boolean=false){Box(Modifier.width(w).fillMaxHeight().clickable{click()}.background(if(active)c.accent.copy(alpha=.12f)else Color.Transparent).border(.5.dp,c.grid).padding(horizontal=2.dp),contentAlignment=Alignment.Center){Txt(text,if(active)c.accent else c.ink,6.sp,max=1)}}
@Composable private fun ButtonMiniFit(text:String,c:WC,click:()->Unit,modifier:Modifier,active:Boolean=false){Box(modifier.clickable{click()}.background(if(active)c.accent.copy(alpha=.12f)else Color.Transparent).border(.5.dp,c.grid).padding(horizontal=1.dp),contentAlignment=Alignment.Center){Txt(text,if(active)c.accent else c.ink,5.sp,max=1,center=true)}}
@Composable private fun Toggle(t:String,on:Boolean,c:WC,click:()->Unit={}){Box(Modifier.clickable{click()}.background(if(on)c.accent.copy(alpha=.12f)else Color.Transparent).padding(horizontal=3.dp)){Txt(t,if(on)c.accent else c.muted,6.sp,max=1)}}
@Composable private fun Txt(t:String,color:Color,size:androidx.compose.ui.unit.TextUnit,m:Modifier=Modifier,bold:Boolean=false,max:Int=Int.MAX_VALUE,center:Boolean=false){BoxWithConstraints(m){val scale=(maxHeight.value/24f).coerceIn(0.62f,1f);androidx.compose.material3.Text(t,color=color,fontFamily=FontFamily.Monospace,fontSize=size*scale,fontWeight=if(bold)FontWeight.Bold else FontWeight.Normal,maxLines=max,overflow=TextOverflow.Ellipsis,textAlign=if(center)androidx.compose.ui.text.style.TextAlign.Center else androidx.compose.ui.text.style.TextAlign.Start)}}
private fun key(p:Vec2)="${(p.x*1000).roundToInt()}:${(p.y*1000).roundToInt()}"
private fun endpointDegree(g:TypedGeometry?):Map<String,Int>{val d=mutableMapOf<String,Int>();g?.walls?.forEach{w->listOf(w.axisStart,w.axisEnd).forEach{d[key(it)]=(d[key(it)]?:0)+1}};return d}
private fun dist(p:Vec2,a:Vec2,b:Vec2):Double{val x=b.x-a.x;val y=b.y-a.y;val l=x*x+y*y;if(l<1e-12)return hypot(p.x-a.x,p.y-a.y);val t=(((p.x-a.x)*x+(p.y-a.y)*y)/l).coerceIn(0.0,1.0);return hypot(p.x-a.x-t*x,p.y-a.y-t*y)}
