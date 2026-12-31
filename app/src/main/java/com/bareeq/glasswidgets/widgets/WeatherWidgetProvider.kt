package com.bareeq.glasswidgets.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.bareeq.glasswidgets.R
import com.bareeq.glasswidgets.data.LiveApis
import com.bareeq.glasswidgets.render.WidgetRenderer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WeatherWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) {
        ids.forEach { update(context, mgr, it) }
        refreshLiveAsync(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            WidgetUpdater.ACTION_REFRESH_ALL -> {
                val mgr = AppWidgetManager.getInstance(context)
                mgr.getAppWidgetIds(ComponentName(context, WeatherWidgetProvider::class.java))
                    .forEach { update(context, mgr, it) }
            }
            WidgetUpdater.ACTION_REFRESH_WEATHER -> refreshLiveAsync(context)
        }
    }

    private fun refreshLiveAsync(context: Context) {
        val pending = goAsync()
        val appCtx = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val weather = LiveApis.fetchWeather(appCtx, force = true)
                val mgr = AppWidgetManager.getInstance(appCtx)
                val bmp = WidgetRenderer.renderWeatherWidget(appCtx, weather)
                mgr.getAppWidgetIds(ComponentName(appCtx, WeatherWidgetProvider::class.java)).forEach { id ->
                    val views = RemoteViews(appCtx.packageName, R.layout.widget_bitmap_refresh)
                    views.setImageViewBitmap(R.id.widget_image, bmp)
                    views.setOnClickPendingIntent(
                        R.id.widget_action_area,
                        WidgetUpdater.broadcastIntent(appCtx, WeatherWidgetProvider::class.java, WidgetUpdater.ACTION_REFRESH_WEATHER, 41)
                    )
                    mgr.updateAppWidget(id, views)
                }
            } finally {
                pending?.finish()
            }
        }
    }

    companion object {
        fun update(ctx: Context, mgr: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(ctx.packageName, R.layout.widget_bitmap_refresh)
            views.setImageViewBitmap(R.id.widget_image, WidgetRenderer.renderWeatherWidget(ctx))
            views.setOnClickPendingIntent(
                R.id.widget_action_area,
                WidgetUpdater.broadcastIntent(ctx, WeatherWidgetProvider::class.java, WidgetUpdater.ACTION_REFRESH_WEATHER, 41)
            )
            mgr.updateAppWidget(appWidgetId, views)
        }
    }
}
