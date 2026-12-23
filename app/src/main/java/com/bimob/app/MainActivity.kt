package com.bimob.app

import android.util.Log
import android.net.Uri
import android.os.Bundle
import android.content.pm.ActivityInfo
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.lifecycle.ViewModelProvider
import com.bimob.app.editor.NativeEditorViewModel
import com.bimob.app.core.persistence.CanonicalProjectJson
import com.bimob.app.core.persistence.ProjectRepository
import com.bimob.app.core.persistence.CrashRecoveryJournal
import com.bimob.app.core.persistence.BimobArchiveWriter
import com.bimob.app.core.persistence.BimobArchiveReader
import com.bimob.app.core.model.ModelId
import com.bimob.app.persistence.PrivateFileAtomicStorage
import com.bimob.app.persistence.ProjectPersistenceCoordinator
import com.bimob.app.persistence.NasProjectFileIdentity
import com.bimob.app.ui.launcher.SavedProjectEntry
import com.bimob.app.ui.workspace.AutoCadWorkspaceScreen
import com.bimob.app.ui.workspace.GridSettingsScreen
import com.bimob.app.ui.launcher.ProgramLauncherScreen
import com.bimob.app.ui.launcher.SavedProjectsScreen
import com.bimob.app.ui.blueprint.BlueprintTheme
import com.bimob.app.ui.blueprint.BlueprintThemeProvider
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

class MainActivity:ComponentActivity(){
 private val prefs by lazy{getSharedPreferences("bimob_native_projects",MODE_PRIVATE)}
 private val dir by lazy{File(filesDir,"native_projects").apply{mkdirs()}}
 private val projectStorage by lazy{PrivateFileAtomicStorage(dir)}
 private val projectRepository by lazy{ProjectRepository(projectStorage,journalFactory={archivePath->CrashRecoveryJournal(projectStorage,"$archivePath.journal")})}
 private val projectPersistenceCoordinator by lazy{ProjectPersistenceCoordinator()}
 private var pendingNasBytes=ByteArray(0)
 private var pendingName="Импортированный проект"
 private var routeState="launcher"
 private var selectedProject=""
 private var newProjectName="Мой проект"
 override fun onCreate(savedInstanceState:Bundle?){
  CrashReporter.install(applicationContext)
  super.onCreate(savedInstanceState)
  requestedOrientation=ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
  applyImmersiveFullscreen()
  window.decorView.postDelayed({applyImmersiveFullscreen()},120L)
  setContent{
   var route by rememberSaveable{mutableStateOf(routeState)}
   var projectId by rememberSaveable{mutableStateOf(selectedProject)}
   var dialog by remember{mutableStateOf(false)}
   var projectName by rememberSaveable{mutableStateOf(newProjectName)}
   var importJson by remember{mutableStateOf<String?>(null)}
   var savedProjectsRevision by remember{mutableIntStateOf(0)}
   var pendingVector by remember{mutableStateOf("")}
   val opener=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->uri?.let{readImport(it){json,name->importJson=json;projectName=name;projectId="import-"+UUID.randomUUID().toString();route="workspace"}}}
   val exporter=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")){uri->uri?.let{writeBytes(it,pendingNasBytes)}}
   val svgExporter=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/svg+xml")){uri->uri?.let{writeJson(it,pendingVector)}}
   val dxfExporter=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/dxf")){uri->uri?.let{writeJson(it,pendingVector)}}

   BlueprintThemeProvider {
    MaterialTheme(colorScheme=if(BlueprintTheme.active.value.id in listOf("paper","cream","parchment"))lightColorScheme(primary=BlueprintTheme.AccentCyan,secondary=BlueprintTheme.LinePrimary,tertiary=BlueprintTheme.AccentAmber,background=BlueprintTheme.BgPrimary,surface=BlueprintTheme.BgSurface,onSurface=BlueprintTheme.TextPrimary,onSurfaceVariant=BlueprintTheme.TextMuted)else darkColorScheme(primary=BlueprintTheme.AccentCyan,secondary=BlueprintTheme.LinePrimary,tertiary=BlueprintTheme.AccentAmber,background=BlueprintTheme.BgPrimary,surface=BlueprintTheme.BgSurface,onSurface=BlueprintTheme.TextPrimary,onSurfaceVariant=BlueprintTheme.TextMuted),shapes=Shapes(small=RoundedCornerShape(0.dp),medium=RoundedCornerShape(0.dp),large=RoundedCornerShape(0.dp))){
    when(route){
     "launcher"->ProgramLauncherScreen(onCad={dialog=true},onSettings={route="settings"},onProjects={route="projects"})
     "settings"->GridSettingsScreen(onBack={route="launcher"})
     "projects"->key(savedProjectsRevision){val saved=readSavedProjects();SavedProjectsScreen(
       projects=saved.projects,
       unreadableCount=saved.unreadableCount,
       onBack={route="launcher"},
       onOpen={id->loadSavedProject(id){json,loadedId,loadedName->projectName=loadedName;importJson=json;projectId=loadedId;route="workspace"}},
       onDelete={id->deleteSavedProject(id){savedProjectsRevision++}}
      )}
     "workspace"->WorkspaceRoute(projectId,projectName,importJson,onBack={route="launcher"},onSaved={name,json->saveSnapshot(name,json){savedProjectsRevision++}},onExport={json->lifecycleScope.launch{val result=runCatching{withContext(Dispatchers.IO){BimobArchiveWriter().write(CanonicalProjectJson.decode(json.toByteArray(Charsets.UTF_8)))}};result.onSuccess{pendingNasBytes=it;exporter.launch("${projectName}.nas")}.onFailure{toast(it.message?: "Не удалось экспортировать NAS")}}},onImport={opener.launch(arrayOf("application/json","text/plain","application/octet-stream","application/zip","application/vnd.nagaplas.project"))},onSettings={route="settings"},onProjects={route="projects"},onNewProject={dialog=true},onProjectLoadFailed={route="projects"},onExportVector={format,text->pendingVector=text;if(format=="SVG")svgExporter.launch("drawing.svg")else dxfExporter.launch("drawing.dxf")})
    }
     if(dialog){
      val keyboard=LocalSoftwareKeyboardController.current
      AlertDialog(
       onDismissRequest={keyboard?.hide();dialog=false},
       shape=RoundedCornerShape(8.dp),
       containerColor=BlueprintTheme.BgSurface,
       title={Text("НОВЫЙ ПРОЕКТ",fontSize=16.sp,color=BlueprintTheme.TextPrimary)},
       text={
        OutlinedTextField(
         value=projectName,
         onValueChange={projectName=it},
         singleLine=true,
         label={Text("Название проекта")},
         trailingIcon={IconButton(onClick={keyboard?.hide()}){Text("⌄",fontSize=22.sp,color=BlueprintTheme.AccentCyan)}},
         colors=OutlinedTextFieldDefaults.colors(focusedBorderColor=BlueprintTheme.AccentCyan,unfocusedBorderColor=BlueprintTheme.LinePrimary,focusedLabelColor=BlueprintTheme.AccentCyan,cursorColor=BlueprintTheme.AccentCyan)
        )
       },
       confirmButton={TextButton(enabled=projectName.isNotBlank(),onClick={keyboard?.hide();dialog=false;projectName=projectName.trim();importJson=null;projectId="project-"+UUID.randomUUID().toString();route="workspace"}){Text("СОЗДАТЬ",color=BlueprintTheme.AccentCyan)}},
       dismissButton={TextButton(onClick={keyboard?.hide();dialog=false}){Text("ОТМЕНА",color=BlueprintTheme.TextMuted)}}
      )
     }
   }
  }
 }
 }
 private fun projectFileName(projectId:String)=NasProjectFileIdentity.fileName(projectId)
 private fun legacyProjectFileName(name:String)=java.security.MessageDigest.getInstance("SHA-256").digest(name.toByteArray(Charsets.UTF_8)).joinToString(""){"%02x".format(it)}.take(24)
 private fun projectIndexKey(projectId:String)=NasProjectFileIdentity.indexKey(projectId)
 private data class SavedProjectsReadResult(val projects:List<SavedProjectEntry>,val unreadableCount:Int)
 private fun readSavedProjects():SavedProjectsReadResult{
  val projects=linkedMapOf<String,SavedProjectEntry>();var unreadable=0
  dir.listFiles()?.filter{it.isFile&&it.name.endsWith(".nas")}?.forEach{file->
   runCatching{val project=projectRepository.load(file.name);require(project.id.value.isNotBlank()&&project.name.isNotBlank()&&project.levels.isNotEmpty()){ "Invalid NAS archive project." };require(file.name==projectFileName(project.id.value)){ "NAS filename does not match projectId." };project}
    .onSuccess{project->projects[project.id.value]=SavedProjectEntry(project.id.value,project.name);if(prefs.getString(projectIndexKey(project.id.value),null)!=project.name)prefs.edit().putString(projectIndexKey(project.id.value),project.name).commit()}
    .onFailure{unreadable++}
  }
  // Migrate legacy name-keyed .nagaplas JSON without deleting or renaming the original file.
  prefs.all.entries.toList().filter{it.value=="saved"&&!it.key.startsWith("project::")}.forEach{entry->
   runCatching{
    val legacy=File(dir,legacyProjectFileName(entry.key)+".nagaplas");require(legacy.isFile){ "Legacy project file is missing." }
    val bytes=legacy.readBytes();val legacyProject=CanonicalProjectJson.decode(bytes);require(legacyProject.id.value.isNotBlank()&&legacyProject.name.isNotBlank()&&legacyProject.levels.isNotEmpty()){ "Invalid legacy project snapshot." }
    val legacyNamedProject=legacyProject.copy(name=entry.key)
    val duplicateCanonical=projects[legacyProject.id.value]
    if(duplicateCanonical!=null&&duplicateCanonical.name==entry.key&&projectStorage.exists(projectFileName(legacyProject.id.value))&&runCatching{projectRepository.load(projectFileName(legacyProject.id.value))==legacyNamedProject}.getOrDefault(false)){
     check(prefs.edit().remove(entry.key).commit()){ "Unable to clear migrated legacy index." }
    }else{
     val collision=projects.containsKey(legacyProject.id.value)||projectStorage.exists(projectFileName(legacyProject.id.value))
     val migratedId=if(collision)NasProjectFileIdentity.deterministicLegacyMigrationId(entry.key,bytes)else legacyProject.id.value
     val migratedProject=legacyProject.copy(id=ModelId(migratedId),name=entry.key)
     val targetName=projectFileName(migratedId)
     if(projectStorage.exists(targetName)){
      val existing=projectRepository.load(targetName)
      require(existing==migratedProject){ "NAS migration target conflicts with an existing project." }
     }else projectRepository.save(targetName,migratedProject)
     val verified=projectRepository.load(targetName);require(verified.id.value==migratedId&&verified.name==entry.key&&verified==migratedProject){ "NAS migration identity read-back mismatch." }
     check(prefs.edit().putString(projectIndexKey(migratedId),verified.name).remove(entry.key).commit()){ "Unable to commit migrated project index." }
     projects[migratedId]=SavedProjectEntry(migratedId,verified.name)
    }
   }.onFailure{unreadable++}
  }
  // Recover valid NAS files whose helper index was interrupted after the atomic file write.
  val knownIds=projects.keys
  prefs.all.keys.filter{it.startsWith("project::")}.map{it.removePrefix("project::")}.filter{it !in knownIds}.forEach{id->
   if(!File(dir,projectFileName(id)).isFile){
    val editor=prefs.edit().remove(projectIndexKey(id))
    if(prefs.getString("active_project_id",null)==id)editor.remove("active_project_id")
    if(!editor.commit())unreadable++
   }
  }
  // Remove only atomic-write temporary files after a process crash; preserve all project files.
  dir.listFiles()?.filter{it.isFile&&it.name.matches(Regex("[a-f0-9]{64}\\.nas\\.tmp-\\d+"))}?.forEach{it.delete()}
  return SavedProjectsReadResult(projects.values.sortedWith(compareBy<SavedProjectEntry>{it.name.lowercase()}.thenBy{it.projectId}),unreadable)
 }
 private fun saveSnapshot(name:String,json:String,onPersisted:()->Unit={}){
  lifecycleScope.launch{
   val saved=projectPersistenceCoordinator.withExclusiveOperation{runCatching{withContext(Dispatchers.IO){
    val bytes=json.toByteArray(Charsets.UTF_8);val project=CanonicalProjectJson.decode(bytes)
    require(project.id.value.isNotBlank()&&project.name.isNotBlank()&&project.levels.isNotEmpty()){ "Invalid canonical project snapshot." }
    require(name.trim()==project.name){ "Project name and canonical snapshot name differ." }
    val path=projectFileName(project.id.value);val saveResult=projectRepository.save(path,project)
    val verified=projectRepository.load(path);require(verified.id.value==project.id.value&&verified.name==project.name&&verified==project){ "Saved NAS archive read-back mismatch." }
    Log.d("NGPS_SAVE",JSONObject().put("phase","save_verified").put("projectId",project.id.value).put("archive",path).put("sha256",saveResult.digest).put("levels",project.levels.size).put("elements",project.elements.size).put("joins",project.joins.size).put("readBackEqual",verified==project).toString())
    check(prefs.edit().putString(projectIndexKey(project.id.value),project.name).putString("active_project_id",project.id.value).remove("active_name").commit()){ "Unable to persist project index." }
   }}}
   saved.onSuccess{toast("Сохранено");onPersisted()}.onFailure{toast(it.message?: "Ошибка сохранения")}
  }
 }
 private fun loadSavedProject(projectId:String,done:(String,String,String)->Unit){lifecycleScope.launch{
  val result=projectPersistenceCoordinator.withExclusiveOperation{runCatching{withContext(Dispatchers.IO){val file=File(dir,projectFileName(projectId));require(file.isFile){ "Файл NAS-проекта не найден." };val loadResult=projectRepository.loadDetailed(file.name);val project=loadResult.project;require(project.id.value==projectId&&project.name.isNotBlank()&&project.levels.isNotEmpty()){ "NAS project identity or structure is invalid." };Log.d("NGPS_LOAD",JSONObject().put("phase","archive_verified").put("projectId",project.id.value).put("archive",file.name).put("levels",project.levels.size).put("elements",project.elements.size).put("joins",project.joins.size).put("recoveredFromJournal",loadResult.recoveredFromJournal).put("appliedJournalRecords",loadResult.appliedJournalRecords).put("journalTailCorrupt",loadResult.journalTailCorrupt).put("journalRotationWarning",loadResult.journalRotationWarning).toString());Triple(CanonicalProjectJson.encode(project).toString(Charsets.UTF_8),project.id.value,project.name)}}}
  result.onSuccess{done(it.first,it.second,it.third)}.onFailure{toast(it.message?: "Не удалось открыть проект")}
 }}
 private fun deleteSavedProject(projectId:String,onRefresh:()->Unit){
  lifecycleScope.launch{
   val result=projectPersistenceCoordinator.withExclusiveOperation{runCatching{withContext(Dispatchers.IO){
    require(projectId.isNotBlank()){ "Project ID must not be blank." }
    val path=projectFileName(projectId)
    val file=File(dir,path)
    require(file.isFile){ "NAS project file does not exist." }
    val stored=projectRepository.loadDetailed(path).project
    require(stored.id.value==projectId){ "Project ID does not match the archive identity." }
    val journalPath="$path.journal"
    if(projectStorage.exists(journalPath))projectStorage.delete(journalPath)
    check(!projectStorage.exists(journalPath)){ "Project recovery journal was not deleted." }
    check(NasProjectFileIdentity.deleteProjectFile(dir,projectId)){ "Project archive was not deleted." }
    check(!file.exists()){ "Project archive still exists after deletion." }
    val editor=prefs.edit().remove(projectIndexKey(projectId))
    if(prefs.getString("active_project_id",null)==projectId)editor.remove("active_project_id")
    check(editor.commit()){ "Project index deletion could not be persisted." }
   }}}
   result.onSuccess{toast("Проект удалён")}.onFailure{toast(it.message?: "Не удалось удалить проект")}
   onRefresh()
  }
 }
 private fun readImport(uri:Uri,done:(String,String)->Unit){lifecycleScope.launch{val result=runCatching{withContext(Dispatchers.IO){val bytes=contentResolver.openInputStream(uri)?.use{it.readBytes()}?:error("Файл пуст");val isZip=bytes.size>=2&&bytes[0]==0x50.toByte()&&bytes[1]==0x4b.toByte();val json=if(isZip)CanonicalProjectJson.encode(BimobArchiveReader().read(bytes)).toString(Charsets.UTF_8)else bytes.toString(Charsets.UTF_8);val project=CanonicalProjectJson.decode(json.toByteArray(Charsets.UTF_8));require(project.id.value.isNotBlank()&&project.name.isNotBlank()&&project.levels.isNotEmpty()){ "Импортируемый проект повреждён или не содержит уровня." };json to project.name}};result.onSuccess{done(it.first,it.second)}.onFailure{toast(it.message?: "Не удалось прочитать файл")}}}
 private fun writeBytes(uri:Uri,bytes:ByteArray){runCatching{contentResolver.openOutputStream(uri,"wt")?.use{it.write(bytes)}?:error("Не удалось записать файл")}.onSuccess{toast("Экспорт готов")}.onFailure{toast(it.message?: "Ошибка экспорта")}}
 private fun writeJson(uri:Uri,json:String){runCatching{contentResolver.openOutputStream(uri,"wt")?.bufferedWriter()?.use{it.write(json)}?:error("Не удалось записать файл")}.onSuccess{toast("Экспорт готов")}.onFailure{toast(it.message?: "Ошибка экспорта")}}
 private fun toast(s:String)=android.widget.Toast.makeText(this,s,android.widget.Toast.LENGTH_SHORT).show()
 private fun applyImmersiveFullscreen(){WindowCompat.setDecorFitsSystemWindows(window,false);if(android.os.Build.VERSION.SDK_INT>=28)window.attributes=window.attributes.apply{layoutInDisplayCutoutMode=WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES};hideSystemBars()}
 private fun hideSystemBars(){WindowInsetsControllerCompat(window,window.decorView).apply{hide(WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.navigationBars());systemBarsBehavior=WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE}}
 override fun onResume(){super.onResume();applyImmersiveFullscreen();window.decorView.postDelayed({applyImmersiveFullscreen()},120L)}
 override fun onWindowFocusChanged(hasFocus:Boolean){super.onWindowFocusChanged(hasFocus);if(hasFocus){applyImmersiveFullscreen();window.decorView.postDelayed({applyImmersiveFullscreen()},120L)}}
}

@Composable
private fun WorkspaceRoute(projectId:String,projectName:String,importJson:String?,onBack:()->Unit,onSaved:(String,String)->Unit,onExport:(String)->Unit,onImport:()->Unit,onSettings:()->Unit,onProjects:()->Unit,onNewProject:()->Unit,onProjectLoadFailed:()->Unit,onExportVector:(String,String)->Unit){
 val owner=LocalContext.current as ComponentActivity
 val editor:NativeEditorViewModel=remember(owner){ViewModelProvider(owner)[NativeEditorViewModel::class.java]}
 BackHandler{editor.closeAndReset();onBack()}
 val context=LocalContext.current
 var importHandled by rememberSaveable(projectId){mutableStateOf(false)}
 var projectInitialized by rememberSaveable(projectId){mutableStateOf(false)}
 LaunchedEffect(projectId,importJson){
  if(importJson!=null&&!importHandled){importHandled=true;projectInitialized=true;editor.openProjectSnapshotAsync(importJson){ok->if(!ok){android.widget.Toast.makeText(context,"Проект не прошёл проверку и не был открыт",android.widget.Toast.LENGTH_SHORT).show();editor.closeAndReset();onProjectLoadFailed()}}}
  else if(importJson==null&&projectId.isNotBlank()&&!projectInitialized){projectInitialized=true;val initialized=runCatching{editor.resetProject(projectId,projectName)}.isSuccess&&editor.state.value.projectId==projectId&&editor.state.value.error==null;if(!initialized){android.widget.Toast.makeText(context,editor.state.value.error?:"Не удалось инициализировать проект",android.widget.Toast.LENGTH_SHORT).show();editor.closeAndReset();onProjectLoadFailed()}else editor.exportProjectSnapshotAsync{r->r.onSuccess{json->onSaved(projectName,json)}.onFailure{android.widget.Toast.makeText(context,it.message?: "Не удалось создать файл проекта",android.widget.Toast.LENGTH_SHORT).show();editor.closeAndReset();onProjectLoadFailed()}}}
 }
 AutoCadWorkspaceScreen(projectName=projectName,editor=editor,onBack={editor.closeAndReset();onBack()},
  onSave={editor.exportProjectSnapshotAsync{r->r.onSuccess{json->onSaved(projectName,json)}.onFailure{android.widget.Toast.makeText(context,it.message?: "Ошибка сохранения",android.widget.Toast.LENGTH_SHORT).show()}}},
  onExport={editor.exportProjectSnapshotAsync{r->r.onSuccess(onExport).onFailure{}}},onImport=onImport,onSettings=onSettings,onProjects=onProjects,onNewProject=onNewProject)
}
