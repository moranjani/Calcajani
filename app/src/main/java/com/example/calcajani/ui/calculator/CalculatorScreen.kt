package com.example.calcajani.ui.calculator

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.calcajani.domain.CalculatorError
import com.example.calcajani.ui.theme.CalcajaniTheme

@Composable
fun CalculatorContent(
    uiState: CalculatorUiState,
    onAction: (CalculatorAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            CalculatorDisplay(
                expression = uiState.expression,
                displayValue = uiState.displayValue,
                error = uiState.error,
            )
            // Display is natural height; the keypad takes the rest and scrolls if keys don't fit.
            // The keypad is always LTR: the key order is fixed and must not mirror under RTL.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                PlasticKeypad(onAction = onAction, modifier = Modifier.weight(1f))
            }
        }
    }
}

// region Previews

private val previewStates = listOf(
    CalculatorUiState(),
    CalculatorUiState(expression = "12 + 3 ×", displayValue = "3"),
    CalculatorUiState(displayValue = "12345678901234567"),
    CalculatorUiState(
        expression = "8 ÷ 0 =",
        displayValue = "0",
        error = CalculatorError.DivisionByZero,
    ),
)

@Composable
private fun ContentPreview(state: CalculatorUiState, dark: Boolean) {
    CalcajaniTheme(darkTheme = dark, dynamicColor = false) {
        CalculatorContent(uiState = state, onAction = {})
    }
}

@Preview(showBackground = true, name = "Initial light")
@Composable
private fun InitialLightPreview() = ContentPreview(previewStates[0], dark = false)

@Preview(showBackground = true, name = "Initial dark")
@Composable
private fun InitialDarkPreview() = ContentPreview(previewStates[0], dark = true)

@Preview(showBackground = true, name = "Mid-expression light")
@Composable
private fun MidLightPreview() = ContentPreview(previewStates[1], dark = false)

@Preview(showBackground = true, name = "Mid-expression dark")
@Composable
private fun MidDarkPreview() = ContentPreview(previewStates[1], dark = true)

@Preview(showBackground = true, locale = "ar", name = "Calculator RTL (ar)")
@Composable
private fun RtlPreview() = ContentPreview(previewStates[1], dark = false)

@Preview(showBackground = true, name = "Long number light")
@Composable
private fun LongLightPreview() = ContentPreview(previewStates[2], dark = false)

@Preview(showBackground = true, name = "Long number dark")
@Composable
private fun LongDarkPreview() = ContentPreview(previewStates[2], dark = true)

@Preview(showBackground = true, name = "Error light")
@Composable
private fun ErrorLightPreview() = ContentPreview(previewStates[3], dark = false)

@Preview(showBackground = true, name = "Error dark")
@Composable
private fun ErrorDarkPreview() = ContentPreview(previewStates[3], dark = true)

// endregion
