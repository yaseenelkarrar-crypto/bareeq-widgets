package com.bareeq.glasswidgets.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.bareeq.glasswidgets.R
import com.bareeq.glasswidgets.core.AppPrefs
import com.bareeq.glasswidgets.data.CitiesAndContent
import com.bareeq.glasswidgets.render.WidgetRenderer

class TasbeehWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) {
        ids.forEach { update(context, mgr, it) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            WidgetUpdater.ACTION_TASBEEH_INC -> {
                AppPrefs.setTasbeehCount(context, AppPrefs.getTasbeehCount(context) + 1)
                AppPrefs.setTasbeehTotal(context, AppPrefs.getTasbeehTotal(context) + 1)
            }
            WidgetUpdater.ACTION_TASBEEH_RESET -> {
                AppPrefs.setTasbeehCount(context, 0)
            }
            WidgetUpdater.ACTION_TASBEEH_NEXT -> {
                val next = (AppPrefs.getTasbeehDhikrIndex(context) + 1) % CitiesAndContent.TASBEEH_PHRASES.size
                AppPrefs.setTasbeehDhikrIndex(context, next)
                AppPrefs.setTasbeehCount(context, 0)
            }
            WidgetUpdater.ACTION_REFRESH_ALL -> Unit
            else -> return
        }
        val mgr = AppWidgetManager.getInstance(context)
        mgr.getAppWidgetIds(ComponentName(context, TasbeehWidgetProvider::class.java))
            .forEach { update(context, mgr, it) }
    }

    companion object {
        fun update(ctx: Context, mgr: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(ctx.packageName, R.layout.widget_tasbeeh)
            views.setImageViewBitmap(R.id.widget_image, WidgetRenderer.renderTasbeehWidget(ctx))
            views.setOnClickPendingIntent(
                R.id.tasbeeh_inc_zone,
                WidgetUpdater.broadcastIntent(ctx, TasbeehWidgetProvider::class.java, WidgetUpdater.ACTION_TASBEEH_INC, 61)
            )
            views.setOnClickPendingIntent(
                R.id.tasbeeh_next_zone,
                WidgetUpdater.broadcastIntent(ctx, TasbeehWidgetProvider::class.java, WidgetUpdater.ACTION_TASBEEH_NEXT, 62)
            )
            views.setOnClickPendingIntent(
                R.id.tasbeeh_reset_zone,
                WidgetUpdater.broadcastIntent(ctx, TasbeehWidgetProvider::class.java, WidgetUpdater.ACTION_TASBEEH_RESET, 63)
            )
            mgr.updateAppWidget(appWidgetId, views)
        }
    }
}
