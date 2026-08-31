@file:OptIn(ExperimentalGlanceApi::class)

package com.ekideno.pair.widget

import androidx.glance.ExperimentalGlanceApi
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

class PairWidgetSmallReceiver : GlanceAppWidgetReceiver() {

    override val glanceAppWidget: GlanceAppWidget = PairWidgetSmall()
}

class PairWidgetLargeReceiver : GlanceAppWidgetReceiver() {

    override val glanceAppWidget: GlanceAppWidget = PairWidgetLarge()
}