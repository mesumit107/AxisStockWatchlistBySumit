package com.axis.watchlist

import android.app.Application
import com.axis.watchlist.di.AppContainer

/**
 * Application class initializing the Clean Architecture Dependency Injection container.
 */
class WatchlistApplication : Application() {

    lateinit var appContainer: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        appContainer = AppContainer()
    }
}
