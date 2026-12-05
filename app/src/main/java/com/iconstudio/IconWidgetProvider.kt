package com.iconstudio

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.widget.RemoteViews
import java.io.File

class IconWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { updateWidget(context, manager, it) }
    }

    companion object {
        fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val prefs = context.getSharedPreferences("icon_widgets", Context.MODE_PRIVATE)
            val value = prefs.getString("widget_$widgetId", null) ?: return
            val parts = value.split("|", limit = 3)
            if (parts.size < 3) return
            val packageName = parts[0]
            val imageFile = File(parts[1])
            val label = parts[2]
            val views = RemoteViews(context.packageName, R.layout.widget_single_icon)
            if (imageFile.exists()) {
                BitmapFactory.decodeFile(imageFile.absolutePath)?.let {
                    views.setImageViewBitmap(R.id.widget_icon, it)
                }
            }
            views.setContentDescription(R.id.widget_icon, label)
            val launch = context.packageManager.getLaunchIntentForPackage(packageName)
            if (launch != null) {
                val pending = PendingIntent.getActivity(
                    context, widgetId, launch,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_icon, pending)
            }
            manager.updateAppWidget(widgetId, views)
        }
    }
}
