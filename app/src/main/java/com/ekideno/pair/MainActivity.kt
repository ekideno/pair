package com.ekideno.pair

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.node.DelegatableNode
import com.ekideno.pair.ui.PairApp
import com.ekideno.pair.ui.theme.PairTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/** No-op indication: disables Material ripples app-wide (they linger after taps). */
private object NoRipple : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode =
        object : Modifier.Node() {}

    override fun hashCode(): Int = System.identityHashCode(this)

    override fun equals(other: Any?): Boolean = other === this
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val appearanceSettings = (application as ScheduleApplication).appearanceSettings
        // Read the saved appearance synchronously so the very first frame
        // already uses it. Collecting the DataStore flow from the default
        // AppearancePrefs() instead flashes the SYSTEM theme first and
        // only switches to the saved one (e.g. AMOLED) once DataStore emits.
        val initialAppearance = runBlocking { appearanceSettings.settings.first() }
        setContent {
            val appearance by appearanceSettings.settings.collectAsState(initial = initialAppearance)
            PairTheme(appearance = appearance) {
                CompositionLocalProvider(LocalIndication provides NoRipple) {
                    PairApp(appearance = appearance, appearanceSettings = appearanceSettings)
                }
            }
        }
    }
}