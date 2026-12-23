package com.bimob.app.ui.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bimob.app.ui.blueprint.BlueprintTheme

data class SavedProjectEntry(val projectId: String, val name: String)

@Composable
fun SavedProjectsScreen(
    projects: List<SavedProjectEntry>,
    unreadableCount: Int = 0,
    onOpen: (String) -> Unit,
    onBack: () -> Unit,
    onDelete: (String) -> Unit
) {
    val p = BlueprintTheme.active.value
    var deleteTarget by remember { mutableStateOf<SavedProjectEntry?>(null) }

    Box(Modifier.fillMaxSize().background(p.bgPrimary).padding(10.dp)) {
        Column(
            Modifier.fillMaxSize().border(1.dp, p.linePrimary).background(p.bgSurface).padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().height(42.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("МОИ ПРОЕКТЫ", color = p.textPrimary, fontSize = 14.sp)
                Box(
                    Modifier.border(1.dp, p.linePrimary).clickable(onClick = onBack)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("← НАЗАД", color = p.accentCyan, fontSize = 9.sp)
                }
            }
            if (unreadableCount > 0) {
                Text(
                    "Не удалось прочитать $unreadableCount проектов. Повреждённые или недоступные файлы скрыты.",
                    color = Color(0xFFFFB300), fontSize = 9.sp
                )
            }
            if (projects.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                    Text("Сохранённых проектов пока нет", color = p.textMuted, fontSize = 12.sp)
                }
            } else {
                Column(
                    Modifier.weight(1f).fillMaxWidth().background(p.bgPrimary).padding(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    projects.sortedWith(compareBy<SavedProjectEntry> { it.name.lowercase() }.thenBy { it.projectId })
                        .forEach { project ->
                            Row(
                                Modifier.fillMaxWidth().height(46.dp).border(1.dp, p.linePrimary)
                                    .background(p.bgSurface).padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(
                                    Modifier.weight(1f).fillMaxHeight().clickable { onOpen(project.projectId) },
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(project.name, color = p.textPrimary, fontSize = 11.sp, maxLines = 1)
                                    Text("NAS · ID ${project.projectId.take(8)}", color = p.textMuted, fontSize = 8.sp)
                                }
                                Text(
                                    "ОТКРЫТЬ →", color = p.accentCyan, fontSize = 9.sp,
                                    modifier = Modifier.clickable { onOpen(project.projectId) }
                                )
                                Text(
                                    "УДАЛИТЬ", color = Color(0xFFE53935), fontSize = 8.sp,
                                    modifier = Modifier.clickable { deleteTarget = project }
                                )
                            }
                        }
                }
            }
            Text("Проекты хранятся локально на устройстве.", color = p.textMuted, fontSize = 8.sp, modifier = Modifier.align(Alignment.End))
        }
    }

    deleteTarget?.let { project ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Удалить проект?") },
            text = { Text("Проект «${project.name}» и его локальный NAS-файл будут удалены. Это действие нельзя отменить.") },
            confirmButton = {
                TextButton(onClick = {
                    deleteTarget = null
                    onDelete(project.projectId)
                }) { Text("УДАЛИТЬ", color = Color(0xFFE53935)) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("ОТМЕНА") }
            }
        )
    }
}
