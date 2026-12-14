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

    // Published asynchronously: the input flow is mapped and shared on viewModelScope, so a read of
    // uiState.value straight after onAction may still show the previous state. Compose collects the
    // flow and is unaffected. Eagerly keeps the cheap in-memory map hot with no collector.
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
