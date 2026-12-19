package com.folkpatch.shlauncher.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import com.folkpatch.shlauncher.MainViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupSheet(vm: MainViewModel, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
    var restoreFile by remember { mutableStateOf<File?>(null) }
    val backups = remember { vm.autoBackups() }
    val timeFormat = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) vm.export(uri) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) pendingImportUri = uri }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
        ) {
            Text("备份 / 恢复", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(4.dp))
            Text(
                "数据保存在应用内部，换机或重装前导出一份 JSON。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = { exportLauncher.launch("shlauncher-backup.json") }) {
                    Text("导出备份")
                }
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                ) { Text("从文件导入") }
            }

            Spacer(Modifier.height(20.dp))
            Text("自动备份", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "每次保存都会自动留一份，最多保留 10 份。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))

            if (backups.isEmpty()) {
                Text(
                    "还没有自动备份",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                backups.forEach { file ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { restoreFile = file }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            timeFormat.format(Date(millisOf(file.name))),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "恢复",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    HorizontalDivider()
                }
            }
        }
    }

    pendingImportUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingImportUri = null },
            title = { Text("怎么导入？") },
            text = {
                Text("合并：保留现有条目，同 ID 的用导入数据替换。\n覆盖：清空现有条目，只保留导入的。")
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingImportUri = null
                    vm.import(uri, merge = true)
                }) { Text("合并") }
            },
            dismissButton = {
                TextButton(onClick = {
                    pendingImportUri = null
                    vm.import(uri, merge = false)
                }) { Text("覆盖") }
            },
        )
    }

    restoreFile?.let { file ->
        AlertDialog(
            onDismissRequest = { restoreFile = null },
            title = { Text("恢复这份自动备份？") },
            text = { Text("会用备份内容覆盖当前全部条目。") },
            confirmButton = {
                TextButton(onClick = {
                    restoreFile = null
                    vm.restoreAutoBackup(file)
                }) { Text("恢复") }
            },
            dismissButton = {
                TextButton(onClick = { restoreFile = null }) { Text("取消") }
            },
        )
    }
}

private fun millisOf(name: String): Long {
    val raw = name.removePrefix("auto-").removeSuffix(".json")
    return raw.toLongOrNull() ?: 0L
}
