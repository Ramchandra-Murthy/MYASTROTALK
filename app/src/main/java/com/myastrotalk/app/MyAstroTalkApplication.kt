package com.myastrotalk.app

import android.app.Application

/**
 * Application entry point for process-scoped manual dependency wiring.
 */
class MyAstroTalkApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
