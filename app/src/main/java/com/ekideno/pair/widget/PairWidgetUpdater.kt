package com.ekideno.pair.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Non-blocking entry point for refreshing placed widgets. Call from anywhere a
 * context is available (alarm/boot receivers, screen save paths); the actual
 * Glance update is dispatched on a background scope, never on the caller's thread.
 */
object PairWidgetUpdater {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun refresh(context: Context) {
        val app = context.applicationContext
        scope.launch {
            listOf(PairWidgetSmall(), PairWidgetLarge()).forEach { widget ->
                runCatching { widget.updateAll(app) }
            }
        }
    }
}