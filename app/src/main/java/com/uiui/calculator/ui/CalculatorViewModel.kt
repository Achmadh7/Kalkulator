package com.uiui.calculator.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.uiui.calculator.data.HistoryEntry
import com.uiui.calculator.data.HistoryRepository
import com.uiui.calculator.data.MathNotesRepository
import com.uiui.calculator.domain.CalculatorReducer
import com.uiui.calculator.domain.MathNotesEngine
import com.uiui.calculator.domain.UnitConverter
import com.uiui.calculator.theme.AppearanceMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class CalculatorViewModel(application: Application) : AndroidViewModel(application) {
    private val historyRepository = HistoryRepository(application)
    private val mathNotesRepository = MathNotesRepository(application)

    private val _uiState = MutableStateFlow(CalculatorUiState())
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val savedHistory = historyRepository.loadHistory()
            val savedNotes = mathNotesRepository.loadNotes()
            _uiState.update { state ->
                state.copy(
                    history = savedHistory,
                    mathNotesText = savedNotes,
                    mathNotesEval = MathNotesEngine.evaluateDocument(savedNotes, state.core.angleUnit)
                )
            }
        }
    }

    fun dispatch(action: CalculatorAction) {
        when (action) {
            is CalculatorAction.Digit -> updateCore { CalculatorReducer.onDigit(it, action.char) }
            CalculatorAction.Decimal -> updateCore { CalculatorReducer.onDecimalPoint(it) }
            is CalculatorAction.BinaryOp -> updateCore { CalculatorReducer.onBinaryOperator(it, action.op) }
            is CalculatorAction.PrefixFn -> updateCore { CalculatorReducer.onPrefixFunction(it, action.fn) }
            is CalculatorAction.PostfixOp -> updateCore { CalculatorReducer.onPostfixOperator(it, action.op) }
            is CalculatorAction.Constant -> updateCore { CalculatorReducer.onConstant(it, action.kind) }
            CalculatorAction.Random -> updateCore { CalculatorReducer.onRandom(it) }
            CalculatorAction.LeftParen -> updateCore { CalculatorReducer.onLeftParen(it) }
            CalculatorAction.RightParen -> updateCore { CalculatorReducer.onRightParen(it) }
            CalculatorAction.ScientificExponent -> updateCore { CalculatorReducer.onScientificExponent(it) }
            CalculatorAction.ToggleSign -> updateCore { CalculatorReducer.onToggleSign(it) }
            CalculatorAction.BackspaceOrClear -> updateCore { CalculatorReducer.onBackspaceOrClear(it) }
            CalculatorAction.AllClear -> updateCore { CalculatorReducer.onAllClear(it) }
            CalculatorAction.ToggleAngleUnit -> {
                _uiState.update { state ->
                    val nextCore = CalculatorReducer.onToggleAngleUnit(state.core)
                    state.copy(
                        core = nextCore,
                        mathNotesEval = MathNotesEngine.evaluateDocument(state.mathNotesText, nextCore.angleUnit),
                        isModeMenuVisible = false
                    )
                }
            }
            CalculatorAction.ToggleSecondFunction -> updateCore { CalculatorReducer.onToggleSecondFunction(it) }
            CalculatorAction.MemoryClear -> _uiState.update {
                it.copy(
                    core = CalculatorReducer.onMemoryClear(it.core),
                    isModeMenuVisible = false,
                    toastMessage = "Memory cleared"
                )
            }
            CalculatorAction.MemoryAdd -> _uiState.update {
                val next = CalculatorReducer.onMemoryAdd(it.core)
                it.copy(
                    core = next,
                    isModeMenuVisible = false,
                    toastMessage = "M+ updated"
                )
            }
            CalculatorAction.MemorySubtract -> _uiState.update {
                val next = CalculatorReducer.onMemorySubtract(it.core)
                it.copy(
                    core = next,
                    isModeMenuVisible = false,
                    toastMessage = "M− updated"
                )
            }
            CalculatorAction.MemoryRecall -> updateCore { CalculatorReducer.onMemoryRecall(it) }
            is CalculatorAction.PasteText -> updateCore { CalculatorReducer.onPasteNumber(it, action.text) }

            is CalculatorAction.MoveCursor -> {
                _uiState.update {
                    it.copy(
                        core = CalculatorReducer.onMoveCursorToFormattedOffset(it.core, action.formattedOffset),
                        isModeMenuVisible = false
                    )
                }
            }
            CalculatorAction.ClearCursor -> {
                _uiState.update { it.copy(core = CalculatorReducer.onClearCursor(it.core)) }
            }

            CalculatorAction.ToggleConvertMode -> {
                _uiState.update { state ->
                    val nextEnabled = !state.isConvertEnabled
                    state.copy(
                        isConvertEnabled = nextEnabled,
                        mode = if (nextEnabled && state.mode == CalculatorMode.MathNotes) CalculatorMode.Basic else state.mode,
                        isModeMenuVisible = false,
                        toastMessage = if (nextEnabled) "Convert: ${state.convertFromUnit.symbol} → ${state.convertToUnit.symbol}" else "Convert off"
                    )
                }
            }
            CalculatorAction.SwapConvertUnits -> {
                _uiState.update { state ->
                    state.copy(
                        convertFromUnit = state.convertToUnit,
                        convertToUnit = state.convertFromUnit
                    )
                }
            }
            is CalculatorAction.OpenUnitPicker -> {
                _uiState.update { it.copy(unitPickerTarget = action.target, isModeMenuVisible = false) }
            }
            CalculatorAction.CloseUnitPicker -> {
                _uiState.update { it.copy(unitPickerTarget = null) }
            }
            is CalculatorAction.SelectConvertCategory -> {
                val (from, to) = UnitConverter.defaultPairFor(action.category)
                _uiState.update { state ->
                    state.copy(
                        convertCategory = action.category,
                        convertFromUnit = from,
                        convertToUnit = to
                    )
                }
            }
            is CalculatorAction.SelectConvertUnit -> {
                _uiState.update { state ->
                    val target = state.unitPickerTarget ?: return@update state
                    if (action.unit.category != state.convertCategory) {
                        val (_, fallbackOther) = UnitConverter.defaultPairFor(action.unit.category)
                        val other = if (fallbackOther.id == action.unit.id) {
                            UnitConverter.unitsFor(action.unit.category).first { it.id != action.unit.id }
                        } else {
                            fallbackOther
                        }
                        return@update state.copy(
                            convertCategory = action.unit.category,
                            convertFromUnit = if (target == UnitPickerTarget.From) action.unit else other,
                            convertToUnit = if (target == UnitPickerTarget.To) action.unit else other,
                            unitPickerTarget = null
                        )
                    }

                    val nextFrom: com.uiui.calculator.domain.ConversionUnit
                    val nextTo: com.uiui.calculator.domain.ConversionUnit
                    if (target == UnitPickerTarget.From) {
                        if (action.unit.id == state.convertToUnit.id) {
                            nextFrom = action.unit
                            nextTo = state.convertFromUnit
                        } else {
                            nextFrom = action.unit
                            nextTo = state.convertToUnit
                        }
                    } else {
                        if (action.unit.id == state.convertFromUnit.id) {
                            nextTo = action.unit
                            nextFrom = state.convertToUnit
                        } else {
                            nextFrom = state.convertFromUnit
                            nextTo = action.unit
                        }
                    }
                    state.copy(
                        convertFromUnit = nextFrom,
                        convertToUnit = nextTo,
                        unitPickerTarget = null
                    )
                }
            }

            is CalculatorAction.UpdateMathNotes -> {
                _uiState.update { state ->
                    state.copy(
                        mathNotesText = action.text,
                        mathNotesEval = MathNotesEngine.evaluateDocument(action.text, state.core.angleUnit)
                    )
                }
                persistMathNotes(action.text)
            }
            is CalculatorAction.InsertMathNoteTemplate -> {
                var combined = ""
                _uiState.update { state ->
                    combined = if (state.mathNotesText.isBlank()) {
                        action.template
                    } else {
                        state.mathNotesText.trimEnd() + "\n\n" + action.template
                    }
                    state.copy(
                        mathNotesText = combined,
                        mathNotesEval = MathNotesEngine.evaluateDocument(combined, state.core.angleUnit)
                    )
                }
                persistMathNotes(combined)
            }
            CalculatorAction.ClearMathNotes -> {
                _uiState.update { state ->
                    state.copy(
                        mathNotesText = "",
                        mathNotesEval = MathNotesEvaluationResult(),
                        toastMessage = "Math Notes cleared"
                    )
                }
                persistMathNotes("")
            }

            CalculatorAction.Equals -> {
                val commit = CalculatorReducer.onEquals(_uiState.value.core)
                var updatedHistory: List<HistoryEntry>? = null
                _uiState.update { state ->
                    val newHistory = if (commit.recordedExpression != null && commit.recordedResult != null) {
                        val entry = HistoryEntry(
                            id = UUID.randomUUID().toString(),
                            expression = commit.recordedExpression,
                            result = commit.recordedResult,
                            timestampMillis = System.currentTimeMillis()
                        )
                        (listOf(entry) + state.history).take(200).also { updatedHistory = it }
                    } else {
                        state.history
                    }
                    state.copy(core = commit.state, history = newHistory)
                }
                updatedHistory?.let { persistHistory(it) }
            }

            is CalculatorAction.SelectMode -> {
                _uiState.update {
                    it.copy(
                        mode = action.mode,
                        isConvertEnabled = if (action.mode == CalculatorMode.MathNotes) false else it.isConvertEnabled,
                        isModeMenuVisible = false
                    )
                }
            }
            is CalculatorAction.SetModeMenuVisible -> {
                _uiState.update { it.copy(isModeMenuVisible = action.visible) }
            }
            is CalculatorAction.SetHistorySheetVisible -> {
                _uiState.update { it.copy(isHistorySheetVisible = action.visible, isModeMenuVisible = false) }
            }
            is CalculatorAction.RecallHistory -> {
                _uiState.update { state ->
                    state.copy(
                        core = CalculatorReducer.onRecallResult(
                            state = state.core,
                            formattedResult = action.entry.result,
                            expression = action.entry.expression
                        ),
                        mode = if (state.mode == CalculatorMode.MathNotes) CalculatorMode.Basic else state.mode,
                        isHistorySheetVisible = false,
                        toastMessage = "Recalled ${action.entry.result}"
                    )
                }
            }
            is CalculatorAction.DeleteHistory -> {
                var updated: List<HistoryEntry> = emptyList()
                _uiState.update { state ->
                    updated = state.history.filterNot { it.id == action.id }
                    state.copy(history = updated)
                }
                persistHistory(updated)
            }
            CalculatorAction.ClearAllHistory -> {
                _uiState.update { it.copy(history = emptyList(), toastMessage = "History cleared") }
                persistHistory(emptyList())
            }
            CalculatorAction.CycleAppearanceMode -> {
                _uiState.update { state ->
                    val next = when (state.appearanceMode) {
                        AppearanceMode.Dark -> AppearanceMode.Light
                        AppearanceMode.Light -> AppearanceMode.Dark
                    }
                    state.copy(appearanceMode = next)
                }
            }
            is CalculatorAction.SetAppearanceMode -> {
                _uiState.update { it.copy(appearanceMode = action.mode) }
            }
            is CalculatorAction.ShowToast -> {
                _uiState.update { it.copy(toastMessage = action.message) }
            }
            CalculatorAction.DismissToast -> {
                _uiState.update { it.copy(toastMessage = null) }
            }
        }
    }

    private inline fun updateCore(transform: (com.uiui.calculator.domain.CalculatorCoreState) -> com.uiui.calculator.domain.CalculatorCoreState) {
        _uiState.update { it.copy(core = transform(it.core), isModeMenuVisible = false) }
    }

    private fun persistHistory(entries: List<HistoryEntry>) {
        viewModelScope.launch {
            historyRepository.saveHistory(entries)
        }
    }

    private fun persistMathNotes(text: String) {
        viewModelScope.launch {
            mathNotesRepository.saveNotes(text)
        }
    }
}
