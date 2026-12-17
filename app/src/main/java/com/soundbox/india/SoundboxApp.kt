package com.soundbox.india

import android.app.Application
import com.soundbox.india.core.common.AppLog
import com.soundbox.india.core.theme.ThemeManager
import com.soundbox.india.di.AppContainer

class SoundboxApp : Application() {

    @Volatile
    private var _container: AppContainer? = null

    val container: AppContainer
        get() = _container ?: synchronized(this) {
            _container ?: AppContainer(this).also { _container = it }
        }

    override fun onCreate() {
        super.onCreate()
        runCatching {
            ThemeManager.init(this)
        }
        runCatching {
            container
        }.onFailure { error ->
            AppLog.warn("app", "AppContainer eager init failed; will retry lazily", error)
        }
    }
}
