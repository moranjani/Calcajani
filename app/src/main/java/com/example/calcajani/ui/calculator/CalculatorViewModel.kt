package com.example.calcajani.ui.calculator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.calcajani.domain.CalculatorEngine
import com.example.calcajani.domain.CalculatorInput
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

class CalculatorViewModel(
    private val engine: CalculatorEngine = CalculatorEngine(),
) : ViewModel() {

    /** Single source of truth; the UI state is derived from it, never stored separately. */
    private val input = MutableStateFlow<CalculatorInput>(CalculatorInput.Editing())

    // Eagerly: the upstream is a cheap in-memory map over a MutableStateFlow, and keeping it hot
    // makes uiState.value current even with no collector (the unit tests read it directly).
    val uiState: StateFlow<CalculatorUiState> = input
        .map { it.toUiState() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, input.value.toUiState())

    fun onAction(action: CalculatorAction) {
        input.update {
            when (action) {
                is CalculatorAction.Digit -> it.appendDigit(action.value)
                is CalculatorAction.Operator -> it.appendOperator(action.operator)
                CalculatorAction.Decimal -> it.appendDecimal()
                CalculatorAction.Negate -> it.negate()
                CalculatorAction.Equals -> it.evaluate(engine)
                CalculatorAction.Delete -> it.delete()
                CalculatorAction.Clear -> it.clear()
            }
        }
    }
}
