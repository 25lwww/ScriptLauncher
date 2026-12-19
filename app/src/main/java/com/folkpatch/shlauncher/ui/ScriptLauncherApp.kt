package com.folkpatch.shlauncher.ui

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.folkpatch.shlauncher.MainViewModel
import com.folkpatch.shlauncher.UiEvent
import com.folkpatch.shlauncher.data.Entry
import com.folkpatch.shlauncher.shortcut.ShortcutHelper

@Composable
fun ScriptLauncherApp(vm: MainViewModel) {
    val context = LocalContext.current
    val entries by vm.entries.collectAsState()
    val running by vm.running.collectAsState()
    val debug by vm.debug.collectAsState()

    var editing by remember { mutableStateOf<Entry?>(null) }
    var creating by remember { mutableStateOf(false) }
    var showBackup by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var sortMode by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            when (event) {
                is UiEvent.Toast -> Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    HomeScreen(
        entries = entries,
        running = running,
        sortMode = sortMode,
        onRun = { vm.run(it) },
        onEdit = { editing = it },
        onAdd = { creating = true },
        onBackup = { showBackup = true },
        onToggleSort = { sortMode = !sortMode },
        onMove = { from, to -> vm.move(from, to) },
        onAbout = { showAbout = true },
    )

    if (creating || editing != null) {
        EditSheet(
            original = editing,
            isNew = creating,
            onDismiss = { creating = false; editing = null },
            onSave = { entry, iconBytes ->
                var saved = entry
                if (iconBytes != null) {
                    saved = entry.copy(iconPath = vm.saveIcon(entry.id, iconBytes))
                }
                vm.saveEntry(saved)
                creating = false
                editing = null
            },
            onDelete = { id ->
                vm.deleteEntry(id)
                creating = false
                editing = null
            },
            onAddShortcut = { entry -> ShortcutHelper.addToHome(context, entry) },
        )
    }

    if (showBackup) {
        BackupSheet(
            vm = vm,
            onDismiss = { showBackup = false },
        )
    }

    if (showAbout) {
        AboutDialog(onDismiss = { showAbout = false })
    }

    debug?.let { state ->
        DebugSheet(
            state = state,
            onStop = { vm.stopRun(state.entryId) },
            onSend = { vm.sendInput(it) },
            onDismiss = { vm.clearDebug() },
        )
    }
}
