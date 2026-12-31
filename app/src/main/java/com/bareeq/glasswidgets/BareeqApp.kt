package com.bareeq.glasswidgets

import android.app.Application

class BareeqApp : Application() {
    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        lateinit var instance: BareeqApp
            private set
    }
}
