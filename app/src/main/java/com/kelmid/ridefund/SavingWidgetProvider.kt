package com.kelmid.ridefund

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.text.NumberFormat
import java.util.Locale

class SavingWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { updateOne(context, manager, it) }
    }

    companion object {
        private const val PREFS = "saving_widget"

        @JvmStatic
        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, SavingWidgetProvider::class.java)
            manager.getAppWidgetIds(component).forEach { updateOne(context, manager, it) }
        }

        private fun updateOne(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val goal = prefs.getLong("goal", 0L) / 100.0
            val saved = prefs.getLong("saved", 0L) / 100.0
            val left = prefs.getLong("left", 0L) / 100.0
            val progress = prefs.getInt("progress", 0).coerceIn(0, 100)
            val lang = prefs.getString("lang", "ar") ?: "ar"
            val locale = when (lang) {
                "en" -> Locale.US
                "fr" -> Locale.FRANCE
                else -> Locale("ar", "MA")
            }
            val number = NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 2 }
            val views = RemoteViews(context.packageName, R.layout.saving_widget)
            val fallbackTitle = if (lang == "en") "SAVING GOAL" else if (lang == "fr") "OBJECTIF D’ÉPARGNE" else "هدف الادخار"
            val customTitle = prefs.getString("title", null)?.trim().orEmpty()
            views.setTextViewText(R.id.widget_title, customTitle.ifBlank { fallbackTitle })
            views.setTextViewText(R.id.widget_remaining_label, if (lang == "en") "REMAINING" else if (lang == "fr") "RESTE À ÉPARGNER" else "المبلغ المتبقي")
            views.setTextViewText(R.id.widget_remaining, if (goal > 0) number.format(left) + " DH" else "—")
            views.setTextViewText(R.id.widget_goal_label, if (lang == "en") "GOAL" else if (lang == "fr") "OBJECTIF" else "الهدف")
            views.setTextViewText(R.id.widget_goal, if (goal > 0) number.format(goal) + " DH" else "—")
            views.setTextViewText(R.id.widget_saved, (if (lang == "en") "SAVED " else if (lang == "fr") "ÉPARGNÉ " else "تم ادخار ") + number.format(saved) + " DH")
            views.setProgressBar(R.id.widget_progress, 100, progress, false)
            val photoFile = File(context.filesDir, "saving_widget_bg.jpg")
            if (photoFile.exists()) {
                try {
                    val source = BitmapFactory.decodeFile(photoFile.absolutePath)
                    if (source != null) {
                        val zoom = prefs.getInt("photoZoom", 100).coerceIn(70, 180) / 100f
                        val cropWidth = (source.width / zoom).toInt().coerceIn(1, source.width)
                        val cropHeight = (source.height / zoom).toInt().coerceIn(1, source.height)
                        val left = (source.width - cropWidth) / 2
                        val top = (source.height - cropHeight) / 2
                        val cropped = Bitmap.createBitmap(source, left, top, cropWidth, cropHeight)
                        views.setImageViewBitmap(R.id.widget_photo, cropped)
                        views.setInt(R.id.widget_photo, "setImageAlpha", (prefs.getInt("photoOpacity", 35).coerceIn(5, 100) * 255 / 100))
                        if (cropped !== source) cropped.recycle()
                        source.recycle()
                    }
                } catch (_: Exception) { }
            }
            val openApp = Intent(context, MainActivity::class.java)
            val pending = PendingIntent.getActivity(context, 0, openApp, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.widget_root, pending)
            manager.updateAppWidget(widgetId, views)
        }
    }
}
