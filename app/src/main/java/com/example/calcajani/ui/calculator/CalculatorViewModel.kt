package com.example.calcajani.ui.calculator

import androidx.lifecycle.ViewModel
import com.example.calcajani.domain.CalculatorEngine
import com.example.calcajani.domain.CalculatorInput
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class CalculatorViewModel(
    private val engine: CalculatorEngine = CalculatorEngine(),
) : ViewModel() {

    private var input: CalculatorInput = CalculatorInput.Editing()

    private val _uiState = MutableStateFlow(CalculatorUiState())
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    fun onAction(action: CalculatorAction) {
        input = when (action) {
            is CalculatorAction.Digit -> {
                if (action.value !in '0'..'9') return
                input.appendDigit(action.value)
            }
            is CalculatorAction.Operator -> input.appendOperator(action.operator)
            CalculatorAction.Decimal -> input.appendDecimal()
            CalculatorAction.Negate -> input.negate()
            CalculatorAction.Equals -> input.evaluate(engine)
            CalculatorAction.Delete -> input.delete()
            CalculatorAction.Clear -> input.clear()
        }
        _uiState.update { input.toUiState() }
    }
}
