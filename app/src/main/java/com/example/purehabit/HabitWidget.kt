package com.example.purehabit

import android.annotation.SuppressLint
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews

class HabitWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        @SuppressLint("RemoteViewLayout")
        fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val sharedPref = context.getSharedPreferences("WellnessAppPrefs", Context.MODE_PRIVATE)
            val percentage = sharedPref.getInt("habit_percentage", 0)
            val views = RemoteViews(context.packageName, R.layout.habit_widget)
            views.setTextViewText(R.id.widget_text, "Habit Completion: $percentage%")
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}