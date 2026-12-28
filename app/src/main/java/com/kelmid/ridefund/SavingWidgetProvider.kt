package com.kelmid.ridefund

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.text.NumberFormat
import java.util.Locale

class SavingWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { updateOne(context, manager, it) }
    }

    companion object {
        const val PREFS = "saving_widget_data"
        const val KEY_GOAL = "goal"
        const val KEY_SAVED = "saved"

        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, SavingWidgetProvider::class.java))
            ids.forEach { updateOne(context, manager, it) }
        }

        private fun money(value: Long): String =
            NumberFormat.getIntegerInstance(Locale("fr", "MA")).format(value) + " DH"

        private fun updateOne(context: Context, manager: AppWidgetManager, id: Int) {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val goal = prefs.getLong(KEY_GOAL, 0L).coerceAtLeast(0L)
            val saved = prefs.getLong(KEY_SAVED, 0L).coerceAtLeast(0L)
            val percent = if (goal > 0L) ((saved.toDouble() / goal) * 100).toInt().coerceIn(0, 100) else 0
            val views = RemoteViews(context.packageName, R.layout.widget_saving)
            views.setTextViewText(R.id.widget_saved, money(saved))
            views.setTextViewText(R.id.widget_goal, if (goal > 0L) "الهدف: ${money(goal)}" else "حدد هدف الادخار من التطبيق")
            views.setTextViewText(R.id.widget_percent, "$percent%")
            views.setProgressBar(R.id.widget_progress, 100, percent, false)

            val open = Intent(context, MainActivity::class.java)
            val pending = PendingIntent.getActivity(
                context, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pending)
            manager.updateAppWidget(id, views)
        }
    }
}
