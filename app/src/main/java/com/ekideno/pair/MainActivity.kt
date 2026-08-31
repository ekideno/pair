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
import com.ekideno.pair.data.prefs.AppearancePrefs
import com.ekideno.pair.ui.PairApp
import com.ekideno.pair.ui.theme.PairTheme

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
        setContent {
            val appearance by appearanceSettings.settings.collectAsState(initial = AppearancePrefs())
            PairTheme(appearance = appearance) {
                CompositionLocalProvider(LocalIndication provides NoRipple) {
                    PairApp(appearance = appearance, appearanceSettings = appearanceSettings)
                }
            }
        }
    }
}