package com.uiui.calculator.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class HistoryRepository(context: Context) {
    private val historyFile = File(context.filesDir, "uiui_calc_history.json")
    private val maxEntries = 200

    suspend fun loadHistory(): List<HistoryEntry> = withContext(Dispatchers.IO) {
        if (!historyFile.exists()) return@withContext emptyList()
        runCatching {
            val content = historyFile.readText(Charsets.UTF_8)
            val array = JSONArray(content)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        HistoryEntry(
                            id = obj.optString("id"),
                            expression = obj.optString("expression"),
                            result = obj.optString("result"),
                            timestampMillis = obj.optLong("timestampMillis")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun saveHistory(entries: List<HistoryEntry>) = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = entries.take(maxEntries)
            val array = JSONArray()
            for (entry in trimmed) {
                array.put(
                    JSONObject().apply {
                        put("id", entry.id)
                        put("expression", entry.expression)
                        put("result", entry.result)
                        put("timestampMillis", entry.timestampMillis)
                    }
                )
            }
            historyFile.writeText(array.toString(), Charsets.UTF_8)
        }
    }
}
