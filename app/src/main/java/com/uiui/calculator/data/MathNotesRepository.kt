package com.uiui.calculator.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class MathNotesRepository(context: Context) {
    private val notesFile = File(context.filesDir, "uiui_math_notes.txt")

    suspend fun loadNotes(): String = withContext(Dispatchers.IO) {
        if (!notesFile.exists()) return@withContext ""
        runCatching { notesFile.readText(Charsets.UTF_8) }.getOrDefault("")
    }

    suspend fun saveNotes(text: String) = withContext(Dispatchers.IO) {
        runCatching {
            notesFile.writeText(text, Charsets.UTF_8)
        }
    }
}
