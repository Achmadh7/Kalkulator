package com.uiui.calculator.ui

import com.uiui.calculator.data.HistoryEntry
import com.uiui.calculator.domain.BinaryOperator
import com.uiui.calculator.domain.ConversionUnit
import com.uiui.calculator.domain.MathConstant
import com.uiui.calculator.domain.PostfixOperator
import com.uiui.calculator.domain.PrefixFunction
import com.uiui.calculator.domain.UnitCategory
import com.uiui.calculator.theme.AppearanceMode

enum class CalculatorMode {
    Basic,
    Scientific,
    MathNotes
}

enum class UnitPickerTarget {
    From,
    To
}

sealed interface CalculatorAction {
    data class Digit(val char: Char) : CalculatorAction
    data object Decimal : CalculatorAction
    data class BinaryOp(val op: BinaryOperator) : CalculatorAction
    data class PrefixFn(val fn: PrefixFunction) : CalculatorAction
    data class PostfixOp(val op: PostfixOperator) : CalculatorAction
    data class Constant(val kind: MathConstant) : CalculatorAction
    data object Random : CalculatorAction
    data object LeftParen : CalculatorAction
    data object RightParen : CalculatorAction
    data object ScientificExponent : CalculatorAction
    data object ToggleSign : CalculatorAction
    data object BackspaceOrClear : CalculatorAction
    data object AllClear : CalculatorAction
    data object Equals : CalculatorAction
    data object ToggleAngleUnit : CalculatorAction
    data object ToggleSecondFunction : CalculatorAction
    data object MemoryClear : CalculatorAction
    data object MemoryAdd : CalculatorAction
    data object MemorySubtract : CalculatorAction
    data object MemoryRecall : CalculatorAction

    data class MoveCursor(val formattedOffset: Int) : CalculatorAction
    data object ClearCursor : CalculatorAction

    data object ToggleConvertMode : CalculatorAction
    data object SwapConvertUnits : CalculatorAction
    data class OpenUnitPicker(val target: UnitPickerTarget) : CalculatorAction
    data object CloseUnitPicker : CalculatorAction
    data class SelectConvertCategory(val category: UnitCategory) : CalculatorAction
    data class SelectConvertUnit(val unit: ConversionUnit) : CalculatorAction

    data class UpdateMathNotes(val text: String) : CalculatorAction
    data class InsertMathNoteTemplate(val template: String) : CalculatorAction
    data object ClearMathNotes : CalculatorAction

    data class PasteText(val text: String) : CalculatorAction
    data class SelectMode(val mode: CalculatorMode) : CalculatorAction
    data class SetModeMenuVisible(val visible: Boolean) : CalculatorAction
    data class SetHistorySheetVisible(val visible: Boolean) : CalculatorAction
    data class RecallHistory(val entry: HistoryEntry) : CalculatorAction
    data class DeleteHistory(val id: String) : CalculatorAction
    data object ClearAllHistory : CalculatorAction
    data object CycleAppearanceMode : CalculatorAction
    data class SetAppearanceMode(val mode: AppearanceMode) : CalculatorAction
    data class ShowToast(val message: String) : CalculatorAction
    data object DismissToast : CalculatorAction
}
