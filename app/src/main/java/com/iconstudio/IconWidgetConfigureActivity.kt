package com.iconstudio

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle

class IconWidgetConfigureActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val widgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        val token = intent.getStringExtra(EXTRA_TOKEN)
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID || token.isNullOrBlank()) {
            finish()
            return
        }
        val prefs = getSharedPreferences("icon_widgets", MODE_PRIVATE)
        val pending = prefs.getString("pending_$token", null)
        if (pending.isNullOrBlank()) {
            finish()
            return
        }
        prefs.edit()
            .putString("widget_$widgetId", pending)
            .remove("pending_$token")
            .apply()
        IconWidgetProvider.updateWidget(
            this, AppWidgetManager.getInstance(this), widgetId
        )
        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
        finish()
    }

    companion object {
        const val EXTRA_TOKEN = "com.iconstudio.EXTRA_WIDGET_TOKEN"
    }
}
