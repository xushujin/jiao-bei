package com.jiaobei.app

import android.app.Application

class JiaoBeiApp : Application() {
    /**
     * Lazy on purpose: Robolectric tests create this Application too and should not spin up
     * DataStore / SQLite / updater scopes unless they actually touch the UI container.
     */
    val container: AppContainer by lazy { AppContainer(this) }
}