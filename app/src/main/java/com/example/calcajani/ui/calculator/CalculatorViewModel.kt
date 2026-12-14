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

    // Shared only while subscribed: the map runs on viewModelScope while a collector exists and for 5 s
    // after the last one leaves (rotation, brief backgrounding). Published asynchronously: even with a
    // collector, uiState.value read straight after onAction may lag until the map runs. Without a
    // collector it returns the last published value, or the initial value if never collected.
    val uiState: StateFlow<CalculatorUiState> = input
        .map { it.toUiState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), input.value.toUiState())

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
