package com.folkpatch.shlauncher.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.Base64

class EntryRepository(private val context: Context) {

    private val entriesFile: File get() = File(context.filesDir, "entries.json")
    private val iconsDir: File get() = File(context.filesDir, "icons").apply { mkdirs() }
    private val backupDir: File get() = File(context.filesDir, "backup").apply { mkdirs() }

    fun load(): List<Entry> = runCatching {
        if (!entriesFile.exists()) emptyList()
        else JsonCodec.entriesFromJson(entriesFile.readText())
    }.getOrDefault(emptyList())

    fun save(entries: List<Entry>) {
        runCatching {
            entriesFile.writeText(JsonCodec.entriesToJson(entries).toString(2))
            autoBackup(entries)
        }
    }

    private fun autoBackup(entries: List<Entry>) {
        runCatching {
            File(backupDir, "auto-${System.currentTimeMillis()}.json")
                .writeText(JsonCodec.entriesToJson(entries).toString(2))
            backupDir.listFiles()
                ?.sortedByDescending { it.name }
                ?.drop(10)
                ?.forEach { it.delete() }
        }
    }

    fun listAutoBackups(): List<File> =
        backupDir.listFiles()?.sortedByDescending { it.name } ?: emptyList()

    fun readAutoBackup(file: File): List<Entry> =
        runCatching { JsonCodec.entriesFromJson(file.readText()) }.getOrDefault(emptyList())

    fun saveIcon(entryId: String, bytes: ByteArray): String {
        val f = File(iconsDir, "$entryId.png")
        f.writeBytes(bytes)
        return f.absolutePath
    }

    fun deleteIcon(entry: Entry) {
        val path = entry.iconPath ?: return
        runCatching { File(path).takeIf { it.exists() }?.delete() }
    }

    suspend fun export(uri: Uri, entries: List<Entry>) = withContext(Dispatchers.IO) {
        val icons = mutableMapOf<String, String>()
        entries.forEach { e ->
            val p = e.iconPath
            if (p != null) {
                runCatching {
                    val bytes = File(p).readBytes()
                    icons[e.id] = Base64.getEncoder().encodeToString(bytes)
                }
            }
        }
        val data = JsonCodec.backupToJson(entries, icons)
        context.contentResolver.openOutputStream(uri)?.use { os ->
            os.write(data.toString(2).toByteArray())
        } ?: error("无法写入文件")
    }

    suspend fun import(uri: Uri, current: List<Entry>, merge: Boolean): List<Entry> =
        withContext(Dispatchers.IO) {
            val text = context.contentResolver.openInputStream(uri)?.use {
                it.readBytes().toString(Charsets.UTF_8)
            } ?: error("无法读取文件")

            val root = JSONObject(text)
            val entriesArray = root.optJSONArray("entries")
                ?: error("文件里没有 entries 字段")
            val iconsObject = root.optJSONObject("icons")

            iconsObject?.let { icons ->
                icons.keys().forEach { id ->
                    val b64 = icons.optString(id)
                    if (b64.isNotBlank()) {
                        runCatching { saveIcon(id, Base64.getDecoder().decode(b64)) }
                    }
                }
            }

            val imported = (0 until entriesArray.length()).mapNotNull { i ->
                entriesArray.optJSONObject(i)?.let { JsonCodec.entryFromJson(it) }
            }.map { e ->
                if (e.iconPath == null && iconsObject?.has(e.id) == true) {
                    e.copy(iconPath = File(iconsDir, "${e.id}.png").absolutePath)
                } else e
            }

            if (merge) {
                val byId = LinkedHashMap<String, Entry>()
                current.forEach { byId[it.id] = it }
                imported.forEach { byId[it.id] = it }
                byId.values.toList()
            } else {
                imported
            }
        }
}
