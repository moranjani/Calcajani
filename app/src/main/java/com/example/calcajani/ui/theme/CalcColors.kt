package com.example.calcajani.ui.theme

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

    // Utility keys (peach): C ± ⌫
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
