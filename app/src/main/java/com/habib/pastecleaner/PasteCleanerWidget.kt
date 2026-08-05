package com.habib.pastecleaner

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.Toast

/**
 * Home screen widget with a single "Clean Clipboard" button.
 * Tap → reads clipboard → cleans with PDF preset → copies back → brief toast.
 */
class PasteCleanerWidget : AppWidgetProvider() {

    companion object {
        const val ACTION_CLEAN_CLIPBOARD = "com.habib.pastecleaner.ACTION_CLEAN_CLIPBOARD"
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { id ->
            updateWidget(context, appWidgetManager, id)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_CLEAN_CLIPBOARD) {
            cleanClipboard(context)
        }
    }

    private fun updateWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_paste_cleaner)

        // Wire up the "Clean Clipboard" button
        val intent = Intent(context, PasteCleanerWidget::class.java).apply {
            action = ACTION_CLEAN_CLIPBOARD
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widgetCleanButton, pendingIntent)

        // Open main app on widget title tap
        val openAppIntent = Intent(context, MainActivity::class.java)
        val openAppPending = PendingIntent.getActivity(
            context, 1, openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widgetTitle, openAppPending)

        appWidgetManager.updateAppWidget(appWidgetId, views)
    }

    private fun cleanClipboard(context: Context) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = clipboard.primaryClip

        if (clip == null || clip.itemCount == 0) {
            Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
            return
        }

        val rawText = clip.getItemAt(0).coerceToText(context).toString()
        if (rawText.isBlank()) {
            Toast.makeText(context, "Nothing to clean", Toast.LENGTH_SHORT).show()
            return
        }

        val result = CleanerEngine.clean(rawText, CleanPreset.PDF)
        val newClip = ClipData.newPlainText("cleaned", result.cleaned)
        clipboard.setPrimaryClip(newClip)

        val saved = result.charsBefore - result.charsAfter
        val msg = if (saved > 0) "✓ Cleaned! ($saved chars removed)" else "✓ Clipboard copied!"
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }
}
