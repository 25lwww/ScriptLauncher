package com.folkpatch.shlauncher.exec

import com.folkpatch.shlauncher.data.Entry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

data class RunResult(
    val exitCode: Int,
    val output: String,
    val durationMs: Long,
)

class ScriptRunner {

    suspend fun run(
        entry: Entry,
        timeoutSec: Int,
        onLine: (String) -> Unit,
        onProcess: (Process) -> Unit = {},
    ): RunResult = withContext(Dispatchers.IO) {
        val started = System.currentTimeMillis()
        val output = StringBuilder()
        val process: Process
        try {
            process = buildProcess(entry)
        } catch (e: Exception) {
            return@withContext RunResult(-1, "启动失败：${e.message ?: e.javaClass.simpleName}", 0)
        }
        onProcess(process)

        coroutineScope {
            val reader = launch {
                runCatching {
                    process.inputStream.bufferedReader().useLines { lines ->
                        lines.forEach { line ->
                            synchronized(output) { output.append(line).append('\n') }
                            onLine(line)
                        }
                    }
                }
            }

            val limit = if (timeoutSec > 0) timeoutSec * 1000L else Long.MAX_VALUE
            val code: Int = withTimeoutOrNull(limit) {
                process.waitFor()
            } ?: run {
                process.destroyForcibly()
                onLine("[超时 ${timeoutSec}s，已强制结束]")
                -999
            }
            reader.join()
            RunResult(code, output.toString(), System.currentTimeMillis() - started)
        }
    }

    private fun buildProcess(entry: Entry): Process {
        val workDir = entry.cwd.ifBlank { entry.dir }.ifBlank { "/" }
        val envMap = parseEnv(entry.env)

        if (entry.useRoot) {
            val cmd = buildString {
                append("cd ").append(shQuote(workDir)).append(" && ")
                envMap.forEach { (k, v) ->
                    append("export ").append(k).append("=").append(shQuote(v)).append(" && ")
                }
                append(shQuote(entry.fullPath))
                if (entry.args.isNotBlank()) append(" ").append(entry.args.trim())
            }
            return ProcessBuilder("su", "-c", cmd)
                .redirectErrorStream(true)
                .start()
        }

        val file = File(entry.fullPath)
        if (!file.exists()) throw IllegalStateException("文件不存在：${entry.fullPath}")
        if (!file.canExecute()) throw IllegalStateException("文件没有可执行权限，普通模式无法运行")
        val pb = ProcessBuilder(listOf(file.absolutePath) + splitArgs(entry.args))
        pb.directory(File(workDir))
        envMap.forEach { (k, v) -> pb.environment()[k] = v }
        pb.redirectErrorStream(true)
        return pb.start()
    }

    private fun parseEnv(raw: String): Map<String, String> =
        raw.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && it.contains('=') && !it.startsWith("#") }
            .associate { line ->
                val i = line.indexOf('=')
                line.substring(0, i).trim() to line.substring(i + 1).trim()
            }

    private fun splitArgs(raw: String): List<String> =
        raw.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }

    private fun shQuote(s: String): String = "'" + s.replace("'", "'\\''") + "'"
}
