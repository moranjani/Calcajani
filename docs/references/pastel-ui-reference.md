# Pastel UI Reference

Source: the plastic keypad design from the Claude AI UX session (`CLAUDE_CODE_PROMPT.md`, `Colors.kt`, `PlasticKeys.kt`).
This file is a **verbatim snapshot** for android-dev. The app's version is adapted per `docs/architecture-plan.md` §4 and §2:

- Package names change to `com.example.calcajani.ui.theme` (colours) and `com.example.calcajani.ui.calculator` (keys).
- `PlasticKeypad` takes `onAction: (CalculatorAction) -> Unit` instead of `onKey: (String) -> Unit` (typed actions).
- Keys have no fixed 60 dp height. Keys are square where they fit and shrink toward a 48 dp minimum (§4.3).
- The `%` key is replaced by `⌫` (Delete). The layout is `[C][±][⌫][÷]` / `[7][8][9][×]` / `[4][5][6][−]` / `[1][2][3][+]` / `[0 (2 cols)][.][=]`.
- `CalcColors` lives in `ui/theme/CalcColors.kt`. Key composables live in `ui/calculator/CalculatorComponents.kt`.

## Design rules (from the design brief, unchanged)

- **Keys:** custom `Box` + `clickable`. Do not use Material `Button`, `FilledTonalButton` or `IconButton`.
- **Ripple:** `indication = null`. The press sink is the feedback.
- **Press:** the face sinks 4 dp in 60 ms when pressed, then springs back with `Spring.DampingRatioMediumBouncy` and `Spring.StiffnessMediumLow`.
- **3D edge:** a 5 dp tinted plate under each face, coloured from `KeyStyle.edge`. Never grey or black.
- **Labels:** `#1E2630`, 26 sp, `FontWeight.Medium`. Never white. Set the colour explicitly.
- **Key colours:** fixed pastels in every theme. Digits cream, operators lavender, utility keys (C, ±, ⌫) peach, `=` mint. Do not switch for dark mode.
- **Haptics:** `HapticFeedbackType.TextHandleMove` on each press.
- **Layout:** 4 columns, 12 dp gaps. `0` spans 2 columns (`Modifier.weight(2f)`).
- **Accessibility:** `Role.Button` on each key. Add an explicit `contentDescription` per key (`⌫` = "Delete", `±` = "Negate"). Touch targets at least 48 dp.

## `ui/theme/CalcColors.kt` (source: `Colors.kt`)

```kotlin
package com.example.calculator.ui.theme // TODO: change to the app's theme package

import androidx.compose.ui.graphics.Color

/**
 * Colour palette for the plastic calculator keys.
 * Each key type has four stops: top (gradient highlight), base (main body),
 * bottom (gradient shade), and edge (the 3D plate under the key).
 * These are fixed pastels and do not change between light and dark themes.
 */
object CalcColors {

    // Digits (cream)
    val DigitTop = Color(0xFFF7F4EC)
    val DigitBase = Color(0xFFEAE5D8)
    val DigitBottom = Color(0xFFDDD6C4)
    val DigitEdge = Color(0xFFCFC4A6)

    // Operators (lavender): + − × ÷
    val OperatorTop = Color(0xFFE3D8F8)
    val OperatorBase = Color(0xFFC4ADEB)
    val OperatorBottom = Color(0xFFB199E0)
    val OperatorEdge = Color(0xFF9C80CF)

    // Utility keys (peach): C ± %
    val UtilityTop = Color(0xFFFFDDC4)
    val UtilityBase = Color(0xFFFFBF96)
    val UtilityBottom = Color(0xFFF2A578)
    val UtilityEdge = Color(0xFFE08E62)

    // Equals (mint)
    val EqualsTop = Color(0xFFCBEEDD)
    val EqualsBase = Color(0xFF9ED9BD)
    val EqualsBottom = Color(0xFF83C8A6)
    val EqualsEdge = Color(0xFF66B88F)

    // Key label text: near-black slate, readable on every pastel above
    val KeyLabel = Color(0xFF1E2630)
}
```

## `PlasticKeys.kt` (source: `PlasticKeys.kt`, reference for `CalculatorComponents.kt`)

```kotlin
package com.example.calculator.ui // TODO: change to the app's package

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calculator.ui.theme.CalcColors // TODO: match the Colors.kt package

/** Colours for one key type: gradient top, base, bottom, and the 3D bottom edge. */
data class KeyStyle(val top: Color, val base: Color, val bottom: Color, val edge: Color)

object PlasticKeyStyles {
    val Digit = KeyStyle(CalcColors.DigitTop, CalcColors.DigitBase, CalcColors.DigitBottom, CalcColors.DigitEdge)
    val Operator = KeyStyle(CalcColors.OperatorTop, CalcColors.OperatorBase, CalcColors.OperatorBottom, CalcColors.OperatorEdge)
    val Utility = KeyStyle(CalcColors.UtilityTop, CalcColors.UtilityBase, CalcColors.UtilityBottom, CalcColors.UtilityEdge)
    val Equals = KeyStyle(CalcColors.EqualsTop, CalcColors.EqualsBase, CalcColors.EqualsBottom, CalcColors.EqualsEdge)
}

val PlasticLabelColor = CalcColors.KeyLabel

private val KeyFaceHeight: Dp = 60.dp
private val KeyEdgeDepth: Dp = 5.dp     // visible 3D bottom edge
private val KeyPressDepth: Dp = 4.dp    // how far the face sinks on press
private val KeyCorner: Dp = 20.dp

@Composable
fun PlasticKey(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: KeyStyle = PlasticKeyStyles.Digit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(KeyCorner)

    val faceOffset by animateDpAsState(
        targetValue = if (isPressed) KeyPressDepth else 0.dp,
        animationSpec = if (isPressed) {
            tween(durationMillis = 60)
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        },
        label = "faceOffset"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(KeyFaceHeight + KeyEdgeDepth)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = androidx.compose.ui.semantics.Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
    ) {
        // Fixed 3D edge underneath; it shows as the key sinks
        Box(
            modifier = Modifier
                .offset(y = KeyEdgeDepth)
                .fillMaxWidth()
                .height(KeyFaceHeight)
                .background(style.edge, shape)
        )

        // Moving top face
        Box(
            modifier = Modifier
                .offset(y = faceOffset)
                .fillMaxWidth()
                .height(KeyFaceHeight)
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to style.top,
                            0.6f to style.base,
                            1f to style.bottom
                        )
                    ),
                    shape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = PlasticLabelColor,
                fontSize = 26.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

private data class KeySpec(val label: String, val style: KeyStyle)

@Composable
private fun KeyRow(keys: List<KeySpec>, onKey: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        keys.forEach { key ->
            PlasticKey(
                label = key.label,
                onClick = { onKey(key.label) },
                modifier = Modifier.weight(1f),
                style = key.style
            )
        }
    }
}

/**
 * Full keypad. [onKey] receives the label of the pressed key ("0".."9", ".", "+", "−",
 * "×", "÷", "%", "±", "=", "C"). Wire it to the existing calculator logic.
 */
@Composable
fun PlasticKeypad(
    onKey: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val S = PlasticKeyStyles
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        KeyRow(listOf(KeySpec("C", S.Utility), KeySpec("±", S.Utility), KeySpec("%", S.Utility), KeySpec("÷", S.Operator)), onKey)
        KeyRow(listOf(KeySpec("7", S.Digit), KeySpec("8", S.Digit), KeySpec("9", S.Digit), KeySpec("×", S.Operator)), onKey)
        KeyRow(listOf(KeySpec("4", S.Digit), KeySpec("5", S.Digit), KeySpec("6", S.Digit), KeySpec("−", S.Operator)), onKey)
        KeyRow(listOf(KeySpec("1", S.Digit), KeySpec("2", S.Digit), KeySpec("3", S.Digit), KeySpec("+", S.Operator)), onKey)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PlasticKey("0", { onKey("0") }, Modifier.weight(2f), S.Digit)
            PlasticKey(".", { onKey(".") }, Modifier.weight(1f), S.Digit)
            PlasticKey("=", { onKey("=") }, Modifier.weight(1f), S.Equals)
        }
    }
}
```
