package com.folkpatch.shlauncher.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.folkpatch.shlauncher.data.Entry
import com.folkpatch.shlauncher.data.Paths
import com.folkpatch.shlauncher.shortcut.ShortcutHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditSheet(
    original: Entry?,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (Entry, ByteArray?) -> Unit,
    onDelete: (String) -> Unit,
    onAddShortcut: (Entry) -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var remark by remember { mutableStateOf(original?.remark ?: "") }
    var fileName by remember { mutableStateOf(original?.fileName ?: "") }
    var dir by remember { mutableStateOf(original?.dir ?: "") }
    var useRoot by remember { mutableStateOf(original?.useRoot ?: true) }
    var debug by remember { mutableStateOf(original?.debug ?: false) }
    var args by remember { mutableStateOf(original?.args ?: "") }
    var cwd by remember { mutableStateOf(original?.cwd ?: "") }
    var env by remember { mutableStateOf(original?.env ?: "") }
    var timeout by remember { mutableStateOf((original?.timeoutSec ?: 0).toString()) }
    var iconBytes by remember { mutableStateOf<ByteArray?>(null) }
    var removeIcon by remember { mutableStateOf(false) }
    var advancedOpen by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val previewBitmap: Bitmap? = remember(iconBytes, original?.id, removeIcon) {
        iconBytes?.let { bytes -> runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull() }
            ?: if (!removeIcon && original?.iconPath != null) ShortcutHelper.loadIcon(original) else null
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val bytes = runCatching {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }.getOrNull()
            if (bytes != null) {
                iconBytes = bytes
                removeIcon = false
            }
        }
    }

    fun onDirChange(raw: String) {
        if (Paths.isFullPath(raw)) {
            val split = Paths.splitFullPath(raw)
            if (split != null) {
                dir = split.dir
                fileName = split.fileName
                if (remark.isBlank()) remark = Paths.suggestRemark(split.fileName)
                return
            }
        }
        dir = raw
    }

    fun onFileNameChange(raw: String) {
        if (raw.contains('/')) {
            val split = Paths.splitFullPath(raw)
            if (split != null) {
                dir = split.dir
                fileName = split.fileName
                if (remark.isBlank()) remark = Paths.suggestRemark(split.fileName)
                return
            }
        }
        fileName = raw
    }

    fun currentEntry(): Entry? {
        val name = Paths.normalizeFileName(fileName)
        val normalizedDir = Paths.normalizeDir(dir)
        if (name.isBlank() || normalizedDir.isBlank()) {
            errorText = "文件名和目录都要填"
            return null
        }
        val base = original ?: Entry()
        return base.copy(
            remark = remark.trim(),
            fileName = name,
            dir = normalizedDir,
            useRoot = useRoot,
            debug = debug,
            args = args.trim(),
            cwd = cwd.trim(),
            env = env,
            timeoutSec = timeout.toIntOrNull()?.coerceAtLeast(0) ?: 0,
            iconPath = if (removeIcon) null else base.iconPath,
        )
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
        ) {
            Text(
                if (isNew) "新建快捷方式" else "编辑快捷方式",
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(Modifier.height(16.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center,
                ) {
                    if (previewBitmap != null) {
                        Image(
                            previewBitmap.asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                    } else {
                        Text(
                            remark.ifBlank { fileName }.take(1).uppercase().ifBlank { "?" },
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    TextButton(
                        onClick = {
                            picker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                    ) { Text("从相册选择") }
                    TextButton(
                        onClick = {
                            iconBytes = null
                            removeIcon = true
                        },
                    ) { Text("用默认图标") }
                }
            }

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = remark,
                onValueChange = { remark = it },
                label = { Text("备注") },
                placeholder = { Text("显示在卡片上的名字") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = fileName,
                onValueChange = { onFileNameChange(it) },
                label = { Text("文件名") },
                placeholder = { Text("6.1.sh") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = dir,
                onValueChange = { onDirChange(it) },
                label = { Text("目录") },
                placeholder = { Text("/data/local/tmp/") },
                singleLine = true,
                supportingText = { Text("粘贴完整路径会自动拆成目录 + 文件名") },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))

            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("用 root 运行", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "关闭时只适合普通 sh 文本脚本",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = useRoot, onCheckedChange = { useRoot = it })
            }

            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("调试模式", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "运行时弹出实时输出面板",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = debug, onCheckedChange = { debug = it })
            }

            Spacer(Modifier.height(8.dp))
            TextButton(onClick = { advancedOpen = !advancedOpen }) {
                Text(if (advancedOpen) "收起高级选项" else "高级选项（参数 / 工作目录 / 环境变量 / 超时）")
            }

            AnimatedVisibility(visible = advancedOpen) {
                Column {
                    OutlinedTextField(
                        value = args,
                        onValueChange = { args = it },
                        label = { Text("运行参数") },
                        placeholder = { Text("--mode fast") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = cwd,
                        onValueChange = { cwd = it },
                        label = { Text("工作目录") },
                        placeholder = { Text("默认用上面的目录") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = env,
                        onValueChange = { env = it },
                        label = { Text("环境变量（每行 KEY=VALUE）") },
                        placeholder = { Text("PATH=/system/bin\nHOME=/data/local/tmp") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = timeout,
                        onValueChange = { timeout = it.filter { c -> c.isDigit() } },
                        label = { Text("超时（秒，0 = 不限）") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (original != null && original.lastRuns.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Text("最近运行", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(4.dp))
                val fmt = remember { java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.getDefault()) }
                original.lastRuns.take(5).forEach { r ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            fmt.format(java.util.Date(r.ts)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            if (r.exitCode == 0) "成功" else "退出码 ${r.exitCode}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (r.exitCode == 0) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.error,
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "${r.durationMs}ms",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            errorText?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(Modifier.height(20.dp))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (!isNew) {
                    TextButton(onClick = { showDeleteConfirm = true }) {
                        Text("删除", color = MaterialTheme.colorScheme.error)
                    }
                }
                if (!isNew) {
                    TextButton(
                        onClick = {
                            val entry = currentEntry() ?: return@TextButton
                            onAddShortcut(entry)
                        },
                    ) { Text("添加到桌面") }
                }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = {
                        val entry = currentEntry() ?: return@Button
                        errorText = null
                        onSave(entry, iconBytes)
                    },
                ) { Text("保存") }
            }
        }
    }

    if (showDeleteConfirm && original != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("删除这个快捷方式？") },
            text = { Text("删除后无法恢复，只会保留自动备份。") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete(original.id)
                }) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("取消") }
            },
        )
    }
}
