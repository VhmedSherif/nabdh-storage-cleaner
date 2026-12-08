package com.nabdh.storagecleaner.ui.widget
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
class NabdhBoostWidgetProvider : AppWidgetProvider() {
  override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray
  ) {
    val views = NabdhWidgetController.buildDashboardRemoteViews(context, isBoosting = false)
    for (widgetId in appWidgetIds) {
      appWidgetManager.updateAppWidget(widgetId, views)
    }
  }
  override fun onReceive(context: Context, intent: Intent) {
    if (intent.action == NabdhWidgetController.ACTION_WIDGET_BOOST) {
      val pendingResult = goAsync()
      NabdhWidgetController.handleBoostBroadcast(context, pendingResult)
      return
    }
    super.onReceive(context, intent)
  }
}
