package com.uiui.calculator.data

import androidx.compose.runtime.Immutable

@Immutable
data class HistoryEntry(
    val id: String,
    val expression: String,
    val result: String,
    val timestampMillis: Long
)
