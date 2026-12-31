package com.bareeq.glasswidgets.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.bareeq.glasswidgets.R
import com.bareeq.glasswidgets.render.WidgetRenderer

class PrayerWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) {
        ids.forEach { update(context, mgr, it) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == WidgetUpdater.ACTION_REFRESH_ALL) {
            val mgr = AppWidgetManager.getInstance(context)
            mgr.getAppWidgetIds(ComponentName(context, PrayerWidgetProvider::class.java))
                .forEach { update(context, mgr, it) }
        }
    }

    companion object {
        fun update(ctx: Context, mgr: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(ctx.packageName, R.layout.widget_bitmap)
            views.setImageViewBitmap(R.id.widget_image, WidgetRenderer.renderPrayerWidget(ctx))
            views.setOnClickPendingIntent(R.id.widget_root, WidgetUpdater.openAppIntent(ctx, 4, 20))
            mgr.updateAppWidget(appWidgetId, views)
        }
    }
}
