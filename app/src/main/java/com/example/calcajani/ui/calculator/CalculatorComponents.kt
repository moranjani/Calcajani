package com.example.calcajani.ui.calculator

import androidx.annotation.StringRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calcajani.R
import com.example.calcajani.domain.CalculatorError
import com.example.calcajani.domain.MathOperator
import com.example.calcajani.ui.theme.CalcColors
import com.example.calcajani.ui.theme.CalcajaniTheme
import kotlin.math.ceil
import kotlinx.coroutines.flow.collect

// region Key model (plain Kotlin, JVM-testable)

enum class KeyRole { Digit, Operator, Utility, Equals }

/** One keypad key: what it shows, what it does, and how it is laid out. */
data class CalculatorKey(
    val label: String,
    val action: CalculatorAction,
    val role: KeyRole,
    val testTag: String,
    @param:StringRes val contentDescriptionRes: Int,
    val span: Int = 1,
)

private val digitNames = intArrayOf(
    R.string.key_0, R.string.key_1, R.string.key_2, R.string.key_3, R.string.key_4,
    R.string.key_5, R.string.key_6, R.string.key_7, R.string.key_8, R.string.key_9,
)

private fun digitKey(c: Char) = CalculatorKey(
    label = c.toString(),
    action = CalculatorAction.Digit(c),
    role = KeyRole.Digit,
    testTag = "btn_$c",
    contentDescriptionRes = digitNames[c - '0'],
    span = if (c == '0') 2 else 1,
)

private fun operatorKey(
    op: MathOperator,
    tag: String,
    @StringRes description: Int,
) = CalculatorKey(
    label = op.symbol,
    action = CalculatorAction.Operator(op),
    role = KeyRole.Operator,
    testTag = tag,
    contentDescriptionRes = description,
)

const val KEYPAD_COLUMNS = 4

/** The keypad layout, row by row. Each row's spans add up to [KEYPAD_COLUMNS]. */
val CalculatorKeyRows: List<List<CalculatorKey>> = listOf(
    listOf(
        CalculatorKey(
            "C",
            CalculatorAction.Clear,
            KeyRole.Utility,
            "btn_clear",
            R.string.key_clear,
        ),
        CalculatorKey(
            "±",
            CalculatorAction.Negate,
            KeyRole.Utility,
            "btn_negate",
            R.string.key_negate,
        ),
        CalculatorKey(
            "⌫",
            CalculatorAction.Delete,
            KeyRole.Utility,
            "btn_delete",
            R.string.key_delete,
        ),
        operatorKey(MathOperator.Divide, "btn_divide", R.string.key_divide),
    ),
    listOf(
        digitKey('7'),
        digitKey('8'),
        digitKey('9'),
        operatorKey(MathOperator.Multiply, "btn_multiply", R.string.key_multiply),
    ),
    listOf(
        digitKey('4'),
        digitKey('5'),
        digitKey('6'),
        operatorKey(MathOperator.Subtract, "btn_subtract", R.string.key_subtract),
    ),
    listOf(
        digitKey('1'),
        digitKey('2'),
        digitKey('3'),
        operatorKey(MathOperator.Add, "btn_add", R.string.key_add),
    ),
    listOf(
        digitKey('0'),
        CalculatorKey(
            ".",
            CalculatorAction.Decimal,
            KeyRole.Digit,
            "btn_decimal",
            R.string.key_decimal,
        ),
        CalculatorKey(
            "=",
            CalculatorAction.Equals,
            KeyRole.Equals,
            "btn_equals",
            R.string.key_equals,
        ),
    ),
)

// endregion

// region Plastic key rendering

/** Colours for one key type: gradient top, base, bottom, and the 3D bottom edge. */
data class KeyStyle(val top: Color, val base: Color, val bottom: Color, val edge: Color)

object PlasticKeyStyles {
    val Digit = KeyStyle(
        CalcColors.DigitTop,
        CalcColors.DigitBase,
        CalcColors.DigitBottom,
        CalcColors.DigitEdge,
    )
    val Operator = KeyStyle(
        CalcColors.OperatorTop,
        CalcColors.OperatorBase,
        CalcColors.OperatorBottom,
        CalcColors.OperatorEdge,
    )
    val Utility = KeyStyle(
        CalcColors.UtilityTop,
        CalcColors.UtilityBase,
        CalcColors.UtilityBottom,
        CalcColors.UtilityEdge,
    )
    val Equals = KeyStyle(
        CalcColors.EqualsTop,
        CalcColors.EqualsBase,
        CalcColors.EqualsBottom,
        CalcColors.EqualsEdge,
    )

    fun forRole(role: KeyRole): KeyStyle = when (role) {
        KeyRole.Digit -> Digit
        KeyRole.Operator -> Operator
        KeyRole.Utility -> Utility
        KeyRole.Equals -> Equals
    }
}

private val KeyEdgeDepth: Dp = 5.dp
private val KeyPressDepth: Dp = 4.dp
private val KeyCorner: Dp = 20.dp
private val KeyGap: Dp = 12.dp
private val MinKeySize: Dp = 48.dp

/**
 * A pastel 3D key. [modifier] controls width and total height; the 5 dp edge is part of
 * that height, so the face is the total height minus 5 dp. [PlasticKeypad] guarantees keys of at
 * least 48 dp; the key itself only asks for a 48 dp minimum height and defers to tighter
 * incoming constraints.
 */
@Composable
fun PlasticKey(
    label: String,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: KeyStyle = PlasticKeyStyles.Digit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    // Haptic on press, not on release: fire as soon as the press interaction is emitted.
    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { interaction ->
            if (interaction is PressInteraction.Press) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }
    val shape = RoundedCornerShape(KeyCorner)

    val faceOffset by animateDpAsState(
        targetValue = if (isPressed) KeyPressDepth else 0.dp,
        animationSpec = if (isPressed) {
            tween(durationMillis = 60)
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow,
            )
        },
        label = "faceOffset",
    )

    Box(
        modifier = modifier
            .heightIn(min = MinKeySize)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
    ) {
        // Fixed 3D edge underneath; it shows as the face sinks.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = KeyEdgeDepth)
                .background(style.edge, shape),
        )

        // Moving top face.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = KeyEdgeDepth)
                .offset(y = faceOffset)
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to style.top,
                            0.6f to style.base,
                            1f to style.bottom,
                        ),
                    ),
                    shape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                color = CalcColors.KeyLabel,
                fontSize = 26.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.clearAndSetSemantics { },
            )
        }
    }
}

/** Pixel sizes and scroll flags for [PlasticKeypad], computed by [keypadMetrics]. */
internal data class KeypadMetrics(
    val columnWidthPx: Int,
    val rowHeightPx: Int,
    val keypadWidthPx: Int,
    val keypadHeightPx: Int,
    val scrollsHorizontally: Boolean,
    val scrollsVertically: Boolean,
)

/**
 * Pure sizing rules for the keypad, in whole pixels (see [PlasticKeypad] for the behaviour).
 * [gapPx] is the already-rounded gap, and [minKeyPx] the minimum key size rounded up.
 */
internal fun keypadMetrics(
    maxWidthPx: Int,
    maxHeightPx: Int,
    hasBoundedWidth: Boolean,
    hasBoundedHeight: Boolean,
    minKeyPx: Int,
    gapPx: Int,
    rowCount: Int,
    columns: Int,
): KeypadMetrics {
    val fitKeyWidthPx = (maxWidthPx - gapPx * (columns - 1)) / columns
    // An unbounded width cannot be divided into columns, so treat it as too narrow and scroll
    // at the minimum width instead of failing.
    val scrollsHorizontally = !hasBoundedWidth || fitKeyWidthPx < minKeyPx
    val minWidthPx = minKeyPx * columns + gapPx * (columns - 1)
    val keypadWidthPx = if (scrollsHorizontally) minWidthPx else maxWidthPx
    // One shared column width for every row, so the bottom row lines up with the rows above.
    // A key spanning N columns is N column widths plus the N-1 gaps between them.
    val columnWidthPx = (keypadWidthPx - gapPx * (columns - 1)) / columns
    // Square keys (row height = column width) shrink to fit a bounded height, but never go
    // below the minimum. Integer division floors, so the rows and gaps never exceed maxHeight.
    val fitRowPx = if (hasBoundedHeight) {
        (maxHeightPx - gapPx * (rowCount - 1)) / rowCount
    } else {
        Int.MAX_VALUE
    }
    val rowHeightPx = maxOf(minKeyPx, minOf(columnWidthPx, fitRowPx))
    val contentHeightPx = rowHeightPx * rowCount + gapPx * (rowCount - 1)
    return KeypadMetrics(
        columnWidthPx = columnWidthPx,
        rowHeightPx = rowHeightPx,
        keypadWidthPx = keypadWidthPx,
        keypadHeightPx = if (hasBoundedHeight) {
            minOf(contentHeightPx, maxHeightPx)
        } else {
            contentHeightPx
        },
        scrollsHorizontally = scrollsHorizontally,
        // Scroll only when rows of the minimum height do not fit.
        scrollsVertically = fitRowPx < minKeyPx,
    )
}

/** Width of a key spanning [span] columns: its columns plus the gaps between them. */
internal fun keySpanWidthPx(columnWidthPx: Int, span: Int, gapPx: Int): Int =
    columnWidthPx * span + gapPx * (span - 1)

/**
 * Full keypad. Sizes to min(rows, max height). Keys are square when they fit, shrink toward 48 dp
 * when the height is short, and scroll only below 48 dp. In a Column, use
 * `Modifier.weight(1f, fill = false)`. Below the minimum width ([KEYPAD_COLUMNS] keys of 48 dp
 * plus gaps), or when the width is unbounded, it scrolls horizontally at that minimum width.
 *
 * The fit/scroll decision is made in whole pixels, after the gaps are rounded the way layout
 * rounds them, so every row and column is at least 48 dp on screen. Scroll containers delay press
 * feedback, so each scroll is enabled only when the keypad overflows or its width is unbounded.
 */
@Composable
fun PlasticKeypad(
    onAction: (CalculatorAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    BoxWithConstraints(modifier = modifier) {
        val gapPx = with(density) { KeyGap.roundToPx() }
        // Round up so a key is never below 48 dp; gaps round as Arrangement.spacedBy rounds them.
        val m = keypadMetrics(
            maxWidthPx = constraints.maxWidth,
            maxHeightPx = constraints.maxHeight,
            hasBoundedWidth = constraints.hasBoundedWidth,
            hasBoundedHeight = constraints.hasBoundedHeight,
            minKeyPx = ceil(with(density) { MinKeySize.toPx() }).toInt(),
            gapPx = gapPx,
            rowCount = CalculatorKeyRows.size,
            columns = KEYPAD_COLUMNS,
        )
        val keypadHeight = with(density) { m.keypadHeightPx.toDp() }
        val rowHeight = with(density) { m.rowHeightPx.toDp() }
        val keypadWidth = with(density) { m.keypadWidthPx.toDp() }

        // The size modifiers come first: they give the Column its viewport (full width, and the
        // rows' height or the cap). The scroll modifiers come after them, since they measure
        // their child with unbounded max constraints. horizontalScroll throws on an unbounded
        // max width even when disabled, and fillMaxWidth does nothing then, so an unbounded
        // width gets an explicit finite one.
        Column(
            modifier = Modifier
                .then(
                    if (constraints.hasBoundedWidth) {
                        Modifier.fillMaxWidth()
                    } else {
                        Modifier.width(keypadWidth)
                    },
                )
                .height(keypadHeight)
                .horizontalScroll(rememberScrollState(), enabled = m.scrollsHorizontally)
                .verticalScroll(rememberScrollState(), enabled = m.scrollsVertically),
            verticalArrangement = Arrangement.spacedBy(KeyGap),
        ) {
            CalculatorKeyRows.forEach { row ->
                Row(
                    modifier = Modifier.width(keypadWidth).height(rowHeight),
                    horizontalArrangement = Arrangement.spacedBy(KeyGap),
                ) {
                    row.forEach { key ->
                        val keyWidth = with(density) {
                            keySpanWidthPx(m.columnWidthPx, key.span, gapPx).toDp()
                        }
                        PlasticKey(
                            label = key.label,
                            contentDescription = stringResource(key.contentDescriptionRes),
                            onClick = { onAction(key.action) },
                            modifier = Modifier
                                .width(keyWidth)
                                .fillMaxHeight()
                                .testTag(key.testTag),
                            style = PlasticKeyStyles.forRole(key.role),
                        )
                    }
                }
            }
        }
    }
}

// endregion

// region Display

/** Value-line font size by character count: <= 9 chars 56 sp, <= 13 chars 40 sp, else 28 sp. */
fun displayTextSizeFor(charCount: Int): TextUnit = when {
    charCount <= 9 -> 56.sp
    charCount <= 13 -> 40.sp
    else -> 28.sp
}

@StringRes
private fun CalculatorError.messageRes(): Int = when (this) {
    CalculatorError.DivisionByZero -> R.string.error_division_by_zero
    CalculatorError.Overflow -> R.string.error_overflow
    CalculatorError.InvalidExpression -> R.string.error_invalid
}

/** Single-line text that scrolls horizontally, reversed so its end stays visible on overflow. */
@Composable
private fun EndPinnedText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = TextUnit.Unspecified,
) {
    // Only the scroll state is keyed on the text, so a new text starts at offset 0 (the end in
    // reverse-scrolling mode) while the Text node, and its live region, stays stable.
    val scrollState = key(text) { rememberScrollState() }
    Text(
        text = text,
        style = style,
        fontSize = fontSize,
        color = color,
        maxLines = 1,
        softWrap = false,
        modifier = modifier.horizontalScroll(scrollState, reverseScrolling = true),
    )
}

/**
 * Expression line above a large value line; the value line shows [error] instead when set.
 * The parent must give it a bounded height (the expression's `weight(fill = false)` needs one);
 * `CalculatorContent` does this via `heightIn(max)`.
 */
@Composable
fun CalculatorDisplay(
    expression: String,
    displayValue: String,
    error: CalculatorError?,
    modifier: Modifier = Modifier,
) {
    val valueText = error?.let { stringResource(it.messageRes()) } ?: displayValue
    // Layout is forced LTR so the end-pinned scroll shows the newest characters in any locale.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            // Defensive: keeps any overflow inside the capped display from drawing over the keypad.
            modifier = modifier.fillMaxWidth().clipToBounds(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.End,
        ) {
            EndPinnedText(
                text = expression,
                style = MaterialTheme.typography.titleLarge.copy(textDirection = TextDirection.Ltr),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                // The value line has priority: it is measured first, up to the cap. The expression
                // gets what is left (and is clipped) if a height cap leaves too little.
                modifier = Modifier.weight(1f, fill = false).testTag("display_expression"),
            )
            EndPinnedText(
                text = valueText,
                // Numbers read left to right in every locale; errors keep their natural direction.
                style = MaterialTheme.typography.displayLarge.let {
                    if (error == null) it.copy(textDirection = TextDirection.Ltr) else it
                },
                fontSize = displayTextSizeFor(valueText.length),
                color = if (error != null) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier
                    .testTag("display_value")
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

// endregion

@Preview(showBackground = true, name = "Keypad light")
@Composable
private fun PlasticKeypadLightPreview() {
    CalcajaniTheme(darkTheme = false, dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            PlasticKeypad(onAction = {}, modifier = Modifier.height(420.dp))
        }
    }
}

@Preview(showBackground = true, name = "Keypad dark")
@Composable
private fun PlasticKeypadDarkPreview() {
    CalcajaniTheme(darkTheme = true, dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            PlasticKeypad(onAction = {}, modifier = Modifier.height(420.dp))
        }
    }
}
