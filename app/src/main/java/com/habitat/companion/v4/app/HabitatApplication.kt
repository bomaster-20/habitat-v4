package com.habitat.companion.v4.app

import android.app.Application

class HabitatApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
