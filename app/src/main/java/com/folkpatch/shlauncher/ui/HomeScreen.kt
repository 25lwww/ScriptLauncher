package com.folkpatch.shlauncher.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.folkpatch.shlauncher.data.Entry
import com.folkpatch.shlauncher.ui.components.ScriptCard
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    entries: List<Entry>,
    running: Set<String>,
    sortMode: Boolean,
    onRun: (Entry) -> Unit,
    onEdit: (Entry) -> Unit,
    onAdd: () -> Unit,
    onBackup: () -> Unit,
    onToggleSort: () -> Unit,
    onMove: (Int, Int) -> Unit,
    onAbout: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }

    val filtered = remember(entries, query) {
        val q = query.trim()
        if (q.isEmpty()) entries
        else entries.filter {
            it.remark.contains(q, true) ||
                it.fileName.contains(q, true) ||
                it.fullPath.contains(q, true)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (sortMode) "调整顺序" else "SH Launcher") },
                actions = {
                    if (sortMode) {
                        TextButton(onClick = onToggleSort) { Text("完成") }
                    } else {
                        IconButton(onClick = {
                            searchOpen = !searchOpen
                            if (!searchOpen) query = ""
                        }) {
                            Icon(
                                if (searchOpen) Icons.Default.Close else Icons.Default.Search,
                                contentDescription = "搜索",
                            )
                        }
                        IconButton(onClick = onAdd) {
                            Icon(Icons.Default.Add, contentDescription = "新建")
                        }
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "更多")
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("备份 / 恢复") },
                                onClick = { menuOpen = false; onBackup() },
                            )
                            DropdownMenuItem(
                                text = { Text("调整顺序") },
                                onClick = { menuOpen = false; onToggleSort() },
                            )
                            DropdownMenuItem(
                                text = { Text("关于") },
                                onClick = { menuOpen = false; onAbout() },
                            )
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            AnimatedVisibility(visible = searchOpen) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("搜索备注 / 文件名 / 路径") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
            when {
                entries.isEmpty() -> EmptyState(onAdd)
                sortMode -> SortList(filtered, onMove)
                else -> EntryGrid(filtered, running, onRun, onEdit)
            }
        }
    }
}

@Composable
private fun EntryGrid(
    entries: List<Entry>,
    running: Set<String>,
    onRun: (Entry) -> Unit,
    onEdit: (Entry) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        gridItems(entries, key = { it.id }) { entry ->
            ScriptCard(
                entry = entry,
                running = entry.id in running,
                onClick = { onRun(entry) },
                onLongClick = { onEdit(entry) },
                modifier = Modifier.animateItem(),
            )
        }
    }
}

@Composable
private fun EmptyState(onAdd: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("⌘", style = MaterialTheme.typography.displayMedium)
            Spacer(Modifier.height(16.dp))
            Text("还没有快捷方式", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            Text(
                "点右上角 + 添加一个脚本，之后一键启动",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
            androidx.compose.material3.Button(onClick = onAdd) { Text("新建第一个") }
        }
    }
}

@Composable
private fun SortList(entries: List<Entry>, onMove: (Int, Int) -> Unit) {
    val current by rememberUpdatedState(entries)
    var draggingId by remember { mutableStateOf<String?>(null) }
    var offset by remember { mutableFloatStateOf(0f) }
    val rowHeight = 76.dp
    val rowHeightPx = with(LocalDensity.current) { rowHeight.toPx() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        itemsIndexed(entries, key = { _, e -> e.id }) { _, entry ->
            val isDragging = entry.id == draggingId
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(rowHeight)
                    .graphicsLayer { translationY = if (isDragging) offset else 0f }
                    .zIndex(if (isDragging) 1f else 0f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(horizontal = 16.dp)
                    .pointerInput(entry.id) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                draggingId = entry.id
                                offset = 0f
                            },
                            onDrag = { change, amount ->
                                change.consume()
                                offset += amount.y
                                val list = current
                                val from = list.indexOfFirst { it.id == entry.id }
                                if (from >= 0) {
                                    val shift = (offset / rowHeightPx).roundToInt()
                                    val to = (from + shift).coerceIn(0, list.lastIndex)
                                    if (to != from) {
                                        onMove(from, to)
                                        offset -= (to - from) * rowHeightPx
                                    }
                                }
                            },
                            onDragEnd = { draggingId = null; offset = 0f },
                            onDragCancel = { draggingId = null; offset = 0f },
                        )
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    entry.displayName(),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text("≡", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
