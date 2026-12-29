package com.uiui.calculator.ui

import androidx.compose.runtime.Immutable
import com.uiui.calculator.data.HistoryEntry
import com.uiui.calculator.domain.CalculatorCoreState
import com.uiui.calculator.domain.ConversionUnit
import com.uiui.calculator.domain.ExpressionFormatter
import com.uiui.calculator.domain.MathNotesEvaluationResult
import com.uiui.calculator.domain.UnitCategory
import com.uiui.calculator.domain.UnitConverter
import com.uiui.calculator.theme.AppearanceMode

private val defaultConvertPair = UnitConverter.defaultPairFor(UnitCategory.Currency)

@Immutable
data class CalculatorUiState(
    val core: CalculatorCoreState = CalculatorCoreState(),
    val mode: CalculatorMode = CalculatorMode.Basic,
    val isModeMenuVisible: Boolean = false,
    val isHistorySheetVisible: Boolean = false,
    val history: List<HistoryEntry> = emptyList(),
    val appearanceMode: AppearanceMode = AppearanceMode.Dark,
    val toastMessage: String? = null,
    val isConvertEnabled: Boolean = false,
    val convertCategory: UnitCategory = UnitCategory.Currency,
    val convertFromUnit: ConversionUnit = defaultConvertPair.first,
    val convertToUnit: ConversionUnit = defaultConvertPair.second,
    val unitPickerTarget: UnitPickerTarget? = null,
    val mathNotesText: String = "",
    val mathNotesEval: MathNotesEvaluationResult = MathNotesEvaluationResult()
) {
    val convertedDisplayText: String
        get() {
            val source = core.currentNumericValue ?: return "—"
            val converted = UnitConverter.convert(source, convertFromUnit, convertToUnit) ?: return "—"
            return ExpressionFormatter.formatResult(converted)
        }
}
