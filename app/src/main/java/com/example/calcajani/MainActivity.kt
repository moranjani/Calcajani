package com.example.calcajani

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.calcajani.ui.calculator.CalculatorScreen
import com.example.calcajani.ui.theme.CalcajaniTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CalcajaniTheme {
                CalculatorScreen()
            }
        }
    }
}
