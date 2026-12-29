package com.uiui.calculator.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class MathNotesRepository(context: Context) {
    private val notesFile = File(context.filesDir, "uiui_math_notes.txt")

    suspend fun loadNotes(): String = withContext(Dispatchers.IO) {
        if (!notesFile.exists()) return@withContext DEFAULT_STARTER_NOTE
        runCatching { notesFile.readText(Charsets.UTF_8) }.getOrDefault(DEFAULT_STARTER_NOTE)
    }

    suspend fun saveNotes(text: String) = withContext(Dispatchers.IO) {
        runCatching {
            notesFile.writeText(text, Charsets.UTF_8)
        }
    }

    companion object {
        val DEFAULT_STARTER_NOTE = """
            harga = 25000
            qty = 4
            diskon = 0.1
            total = harga * qty * (1 - diskon) =

            y = sin(x) * 2
        """.trimIndent()
    }
}
