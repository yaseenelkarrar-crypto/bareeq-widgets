package com.bareeq.glasswidgets.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.bareeq.glasswidgets.ui.MainActivity

object WidgetUpdater {
    const val ACTION_REFRESH_ALL = "com.bareeq.glasswidgets.ACTION_REFRESH_ALL"
    const val ACTION_REFRESH_MATCHES = "com.bareeq.glasswidgets.ACTION_REFRESH_MATCHES"
    const val ACTION_REFRESH_WEATHER = "com.bareeq.glasswidgets.ACTION_REFRESH_WEATHER"
    const val ACTION_NEXT_AZKAR = "com.bareeq.glasswidgets.ACTION_NEXT_AZKAR"
    const val ACTION_TASBEEH_INC = "com.bareeq.glasswidgets.ACTION_TASBEEH_INC"
    const val ACTION_TASBEEH_RESET = "com.bareeq.glasswidgets.ACTION_TASBEEH_RESET"
    const val ACTION_TASBEEH_NEXT = "com.bareeq.glasswidgets.ACTION_TASBEEH_NEXT"

    fun refreshAll(ctx: Context) {
        val mgr = AppWidgetManager.getInstance(ctx)
        val providers = listOf(
            ClockWidgetProvider::class.java to { c: Context, m: AppWidgetManager, id: Int -> ClockWidgetProvider.update(c, m, id) },
            PrayerWidgetProvider::class.java to { c: Context, m: AppWidgetManager, id: Int -> PrayerWidgetProvider.update(c, m, id) },
            MatchesWidgetProvider::class.java to { c: Context, m: AppWidgetManager, id: Int -> MatchesWidgetProvider.update(c, m, id) },
            WeatherWidgetProvider::class.java to { c: Context, m: AppWidgetManager, id: Int -> WeatherWidgetProvider.update(c, m, id) },
            AzkarWidgetProvider::class.java to { c: Context, m: AppWidgetManager, id: Int -> AzkarWidgetProvider.update(c, m, id) },
            TasbeehWidgetProvider::class.java to { c: Context, m: AppWidgetManager, id: Int -> TasbeehWidgetProvider.update(c, m, id) }
        )
        providers.forEach { (cls, fn) ->
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, cls))
            ids.forEach { fn(ctx, mgr, it) }
        }
    }

    fun openAppIntent(ctx: Context, tabIndex: Int = 0, reqCode: Int = 100): PendingIntent {
        val intent = Intent(ctx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_tab", tabIndex)
        }
        return PendingIntent.getActivity(
            ctx, reqCode + tabIndex, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun broadcastIntent(ctx: Context, cls: Class<*>, action: String, reqCode: Int): PendingIntent {
        val intent = Intent(ctx, cls).apply { this.action = action }
        return PendingIntent.getBroadcast(
            ctx, reqCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
