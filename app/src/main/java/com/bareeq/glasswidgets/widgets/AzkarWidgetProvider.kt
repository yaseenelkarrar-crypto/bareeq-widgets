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

class AzkarWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) {
        ids.forEach { update(context, mgr, it) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            WidgetUpdater.ACTION_NEXT_AZKAR -> {
                val next = (AppPrefs.getAzkarIndex(context) + 1) % CitiesAndContent.AZKAR_LIST.size
                AppPrefs.setAzkarIndex(context, next)
                val mgr = AppWidgetManager.getInstance(context)
                mgr.getAppWidgetIds(ComponentName(context, AzkarWidgetProvider::class.java))
                    .forEach { update(context, mgr, it) }
            }
            WidgetUpdater.ACTION_REFRESH_ALL -> {
                val mgr = AppWidgetManager.getInstance(context)
                mgr.getAppWidgetIds(ComponentName(context, AzkarWidgetProvider::class.java))
                    .forEach { update(context, mgr, it) }
            }
        }
    }

    companion object {
        fun update(ctx: Context, mgr: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(ctx.packageName, R.layout.widget_bitmap_refresh)
            views.setImageViewBitmap(R.id.widget_image, WidgetRenderer.renderAzkarWidget(ctx))
            views.setOnClickPendingIntent(
                R.id.widget_action_area,
                WidgetUpdater.broadcastIntent(ctx, AzkarWidgetProvider::class.java, WidgetUpdater.ACTION_NEXT_AZKAR, 51)
            )
            mgr.updateAppWidget(appWidgetId, views)
        }
    }
}
