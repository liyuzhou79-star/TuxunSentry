package com.tuxunsentry.android.logic

import com.tuxunsentry.android.model.RecordResult
import com.tuxunsentry.android.model.UsbEventRecord
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * 插拔记录：只写 App 私有目录下的 records.json，不读文件内容，
 * 不联网。最多留 500 条，超了删最旧的。
 */
class RecordStore(private val file: File) {

    fun load(): List<UsbEventRecord> {
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText())
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val details = JSONArray(o.optString("details", "[]"))
                UsbEventRecord(
                    id = o.optLong("id"),
                    timeMillis = o.optLong("time"),
                    deviceName = o.optString("device"),
                    modeLabel = o.optString("mode"),
                    result = runCatching { RecordResult.valueOf(o.optString("result")) }
                        .getOrDefault(RecordResult.PLUGGED),
                    suspicious = o.optBoolean("suspicious"),
                    detailLines = (0 until details.length()).mapNotNull { j ->
                        val d = details.optJSONObject(j) ?: return@mapNotNull null
                        d.optString("k") to d.optString("v")
                    },
                )
            }.sortedByDescending { it.timeMillis }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun add(record: UsbEventRecord) {
        val all = (listOf(record) + load())
            .sortedByDescending { it.timeMillis }
            .take(MAX_RECORDS)
        save(all)
    }

    fun clear() {
        save(emptyList())
    }

    private fun save(records: List<UsbEventRecord>) {
        try {
            file.parentFile?.mkdirs()
            val arr = JSONArray()
            for (r in records) {
                val details = JSONArray()
                for ((k, v) in r.detailLines) {
                    details.put(JSONObject().put("k", k).put("v", v))
                }
                arr.put(
                    JSONObject()
                        .put("id", r.id)
                        .put("time", r.timeMillis)
                        .put("device", r.deviceName)
                        .put("mode", r.modeLabel)
                        .put("result", r.result.name)
                        .put("suspicious", r.suspicious)
                        .put("details", details),
                )
            }
            file.writeText(arr.toString())
        } catch (_: Exception) {
            // 记录写不进去不能影响主流程：检测本身更重要。
        }
    }

    companion object {
        const val MAX_RECORDS = 500
    }
}
