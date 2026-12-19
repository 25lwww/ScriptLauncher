package com.folkpatch.shlauncher.data

import java.util.UUID

data class RunRecord(
    val ts: Long,
    val exitCode: Int,
    val durationMs: Long,
)

data class Entry(
    val id: String = UUID.randomUUID().toString(),
    var remark: String = "",
    var fileName: String = "",
    var dir: String = "",
    var useRoot: Boolean = true,
    var iconPath: String? = null,
    var debug: Boolean = false,
    var args: String = "",
    var cwd: String = "",
    var env: String = "",
    var timeoutSec: Int = 0,
    var lastRuns: List<RunRecord> = emptyList(),
) {
    val fullPath: String
        get() = when {
            dir.isBlank() -> fileName
            dir.endsWith("/") -> dir + fileName
            else -> "$dir/$fileName"
        }

    fun displayName(): String = remark.ifBlank { fileName }

    fun withRun(record: RunRecord): Entry = copy(lastRuns = (listOf(record) + lastRuns).take(20))
}
