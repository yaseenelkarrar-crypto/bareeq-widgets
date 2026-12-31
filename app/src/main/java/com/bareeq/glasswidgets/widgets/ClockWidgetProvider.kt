package com.bareeq.glasswidgets.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.bareeq.glasswidgets.R
import com.bareeq.glasswidgets.core.AppPrefs
import com.bareeq.glasswidgets.render.WidgetRenderer

class ClockWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) {
        ids.forEach { update(context, mgr, it) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == WidgetUpdater.ACTION_REFRESH_ALL) {
            val mgr = AppWidgetManager.getInstance(context)
            mgr.getAppWidgetIds(android.content.ComponentName(context, ClockWidgetProvider::class.java))
                .forEach { update(context, mgr, it) }
        }
    }

    companion object {
        fun update(ctx: Context, mgr: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(ctx.packageName, R.layout.widget_clock)
            views.setImageViewBitmap(R.id.widget_image, WidgetRenderer.renderClockCard(ctx, drawTime = false))
            val is24 = AppPrefs.isHour24(ctx)
            views.setCharSequence(R.id.widget_clock_live, "setFormat12Hour", if (is24) "HH:mm" else "h:mm a")
            views.setCharSequence(R.id.widget_clock_live, "setFormat24Hour", if (is24) "HH:mm" else "h:mm a")
            views.setOnClickPendingIntent(R.id.widget_root, WidgetUpdater.openAppIntent(ctx, 1, 10))
            mgr.updateAppWidget(appWidgetId, views)
        }
    }
}
