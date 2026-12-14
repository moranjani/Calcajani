package com.example.calcajani.ui.calculator

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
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
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            val displayMaxHeight = maxHeight * 0.4f
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // The display takes its natural height, capped at 40% of the content area so a tall
                // display (large font scale, short window) can never push the keypad to zero
                // height. The keypad takes the rest and scrolls internally if keys don't fit.
                CalculatorDisplay(
                    expression = uiState.expression,
                    displayValue = uiState.displayValue,
                    error = uiState.error,
                    modifier = Modifier.heightIn(max = displayMaxHeight),
                )
                // The keypad is always LTR: the key order is fixed and must not mirror under RTL.
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    PlasticKeypad(onAction = onAction, modifier = Modifier.weight(1f))
                }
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

@Preview(
    showBackground = true,
    heightDp = 320,
    widthDp = 640,
    fontScale = 2f,
    name = "Capped display (short, large font)",
)
@Composable
private fun CappedDisplayPreview() = ContentPreview(
    CalculatorUiState(
        expression = "123456789012345 × 987654321098765 +",
        displayValue = "12345678901234567",
    ),
    dark = false,
)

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
