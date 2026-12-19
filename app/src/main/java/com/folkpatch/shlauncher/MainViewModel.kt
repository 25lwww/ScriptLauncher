package com.folkpatch.shlauncher

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.folkpatch.shlauncher.data.Entry
import com.folkpatch.shlauncher.data.EntryRepository
import com.folkpatch.shlauncher.data.RunRecord
import com.folkpatch.shlauncher.exec.ScriptRunner
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class DebugState(
    val entryId: String,
    val title: String,
    val lines: List<String> = emptyList(),
    val running: Boolean = false,
)

sealed interface UiEvent {
    data class Toast(val message: String, val ok: Boolean) : UiEvent
}

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = EntryRepository(app)
    private val runner = ScriptRunner()

    private val _entries = MutableStateFlow(repo.load())
    val entries: StateFlow<List<Entry>> = _entries.asStateFlow()

    private val _running = MutableStateFlow<Set<String>>(emptySet())
    val running: StateFlow<Set<String>> = _running.asStateFlow()

    private val _debug = MutableStateFlow<DebugState?>(null)
    val debug: StateFlow<DebugState?> = _debug.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private val processes = mutableMapOf<String, Process>()

    fun saveEntry(entry: Entry) {
        val list = _entries.value.toMutableList()
        val idx = list.indexOfFirst { it.id == entry.id }
        if (idx >= 0) list[idx] = entry else list.add(entry)
        _entries.value = list
        repo.save(list)
    }

    fun deleteEntry(id: String) {
        _entries.value.firstOrNull { it.id == id }?.let { repo.deleteIcon(it) }
        val list = _entries.value.filterNot { it.id == id }
        _entries.value = list
        repo.save(list)
    }

    fun move(from: Int, to: Int) {
        val list = _entries.value.toMutableList()
        if (from !in list.indices || to !in list.indices || from == to) return
        val item = list.removeAt(from)
        list.add(to, item)
        _entries.value = list
        repo.save(list)
    }

    fun saveIcon(entryId: String, bytes: ByteArray): String = repo.saveIcon(entryId, bytes)

    fun autoBackups(): List<File> = repo.listAutoBackups()

    fun runById(id: String) {
        _entries.value.firstOrNull { it.id == id }?.let { run(it) }
    }

    fun run(entry: Entry) {
        if (_running.value.contains(entry.id)) return
        _running.update { it + entry.id }
        val debug = entry.debug
        if (debug) {
            _debug.value = DebugState(
                entryId = entry.id,
                title = entry.displayName(),
                lines = emptyList(),
                running = true,
            )
        }
        viewModelScope.launch {
            val result = runner.run(
                entry = entry,
                timeoutSec = entry.timeoutSec,
                onLine = { line -> if (debug) appendDebug(entry.id, line) },
                onProcess = { p -> processes[entry.id] = p },
            )
            processes.remove(entry.id)
            val updated = entry.withRun(
                RunRecord(System.currentTimeMillis(), result.exitCode, result.durationMs)
            )
            val list = _entries.value.map { if (it.id == entry.id) updated else it }
            _entries.value = list
            repo.save(list)
            _running.update { it - entry.id }
            if (debug) {
                _debug.update { it?.copy(running = false) }
            } else {
                val ok = result.exitCode == 0
                _events.tryEmit(
                    UiEvent.Toast(
                        if (ok) "${entry.displayName()} 运行成功"
                        else "${entry.displayName()} 失败：${result.firstLineOrExit(result.exitCode)}",
                        ok,
                    )
                )
            }
        }
    }

    private fun com.folkpatch.shlauncher.exec.RunResult.firstLineOrExit(code: Int): String {
        val line = output.trim().lineSequence().firstOrNull { it.isNotBlank() }
        return line?.take(80) ?: "退出码 $code"
    }

    fun stopRun(entryId: String) {
        processes.remove(entryId)?.destroyForcibly()
        _running.update { it - entryId }
        _debug.update { it?.copy(running = false) }
    }

    fun clearDebug() {
        _debug.value = null
    }

    /** 调试面板把一行文本写进运行中进程的 stdin */
    fun sendInput(text: String) {
        val state = _debug.value ?: return
        val process = processes[state.entryId] ?: return
        runCatching {
            process.outputStream.write((text + "\n").toByteArray(Charsets.UTF_8))
            process.outputStream.flush()
        }.onFailure {
            _events.tryEmit(UiEvent.Toast("发送失败：${it.message}", false))
            return
        }
        _debug.update { st ->
            st?.copy(lines = (st.lines + "\u203a $text").takeLast(3000))
        }
    }

    private fun appendDebug(entryId: String, line: String) {
        _debug.update { st ->
            if (st == null || st.entryId != entryId) st
            else st.copy(lines = (st.lines + line).takeLast(3000))
        }
    }

    fun export(uri: Uri) {
        viewModelScope.launch {
            runCatching { repo.export(uri, _entries.value) }
                .onSuccess { _events.emit(UiEvent.Toast("备份已导出", true)) }
                .onFailure { _events.emit(UiEvent.Toast("导出失败：${it.message}", false)) }
        }
    }

    fun import(uri: Uri, merge: Boolean) {
        viewModelScope.launch {
            runCatching {
                val list = repo.import(uri, _entries.value, merge)
                _entries.value = list
                repo.save(list)
                list.size
            }.onSuccess { n -> _events.emit(UiEvent.Toast("导入完成：$n 条", true)) }
                .onFailure { e -> _events.emit(UiEvent.Toast("导入失败：${e.message}", false)) }
        }
    }

    fun restoreAutoBackup(file: File) {
        viewModelScope.launch {
            runCatching {
                val list = repo.readAutoBackup(file)
                if (list.isEmpty()) error("备份内容为空")
                _entries.value = list
                repo.save(list)
            }.onSuccess { _events.emit(UiEvent.Toast("已从自动备份恢复", true)) }
                .onFailure { e -> _events.emit(UiEvent.Toast("恢复失败：${e.message}", false)) }
        }
    }
}
