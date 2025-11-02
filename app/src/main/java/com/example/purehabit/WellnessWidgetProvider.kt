package com.example.purehabit

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class WellnessWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_UPDATE_STEPS = "com.example.wellnessapp.UPDATE_WIDGET_STEPS"

        @SuppressLint("RemoteViewLayout")
        fun updateAppWidget(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.card_home_widget)

            val intent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_title, pendingIntent)

            manager.updateAppWidget(appWidgetId, views)
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { updateAppWidget(context, manager, it) }
    }

    @SuppressLint("RemoteViewLayout")
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)

        if (intent.action == ACTION_UPDATE_STEPS) {
            val steps = intent.getIntExtra("steps", 0)
            val progress = intent.getIntExtra("progress", 0)

            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, WellnessWidgetProvider::class.java))

            for (id in ids) {
                val views = RemoteViews(context.packageName, R.layout.card_home_widget)
                views.setTextViewText(R.id.widget_steps, "$steps steps")
                views.setTextViewText(R.id.widget_progress, "$progress% completed")
                manager.updateAppWidget(id, views)
            }
        }
    }
}