package com.ekideno.pair

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.ekideno.pair.ui.PairApp
import com.ekideno.pair.ui.theme.PairTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PairTheme {
                PairApp()
            }
        }
    }
}
