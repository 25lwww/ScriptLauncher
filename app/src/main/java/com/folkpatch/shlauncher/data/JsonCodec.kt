package com.folkpatch.shlauncher.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

object JsonCodec {

    fun entryToJson(e: Entry): JSONObject = JSONObject().apply {
        put("id", e.id)
        put("remark", e.remark)
        put("fileName", e.fileName)
        put("dir", e.dir)
        put("useRoot", e.useRoot)
        if (e.iconPath == null) put("iconPath", JSONObject.NULL) else put("iconPath", e.iconPath)
        put("debug", e.debug)
        put("args", e.args)
        put("cwd", e.cwd)
        put("env", e.env)
        put("timeoutSec", e.timeoutSec)
        val runs = JSONArray()
        e.lastRuns.forEach { r ->
            runs.put(
                JSONObject()
                    .put("ts", r.ts)
                    .put("exitCode", r.exitCode)
                    .put("durationMs", r.durationMs)
            )
        }
        put("lastRuns", runs)
    }

    fun entryFromJson(o: JSONObject): Entry {
        val runs = o.optJSONArray("lastRuns")?.let { arr ->
            (0 until arr.length()).mapNotNull { i ->
                val r = arr.optJSONObject(i) ?: return@mapNotNull null
                RunRecord(
                    ts = r.optLong("ts"),
                    exitCode = r.optInt("exitCode"),
                    durationMs = r.optLong("durationMs"),
                )
            }
        } ?: emptyList()
        return Entry(
            id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
            remark = o.optString("remark"),
            fileName = o.optString("fileName"),
            dir = o.optString("dir"),
            useRoot = o.optBoolean("useRoot", true),
            iconPath = if (o.isNull("iconPath")) null else o.optString("iconPath").ifBlank { null },
            debug = o.optBoolean("debug", false),
            args = o.optString("args"),
            cwd = o.optString("cwd"),
            env = o.optString("env"),
            timeoutSec = o.optInt("timeoutSec", 0),
            lastRuns = runs,
        )
    }

    fun entriesToJson(entries: List<Entry>): JSONArray {
        val arr = JSONArray()
        entries.forEach { arr.put(entryToJson(it)) }
        return arr
    }

    fun entriesFromJson(text: String): List<Entry> {
        val arr = JSONArray(text)
        return (0 until arr.length()).mapNotNull { i ->
            arr.optJSONObject(i)?.let { entryFromJson(it) }
        }
    }

    fun backupToJson(entries: List<Entry>, icons: Map<String, String>): JSONObject =
        JSONObject().apply {
            put("version", 1)
            put("exportedAt", System.currentTimeMillis())
            put("entries", entriesToJson(entries))
            put("icons", JSONObject(icons as Map<*, *>))
        }
}
