package dev.soundbox.local

import android.app.Application
import dev.soundbox.local.core.common.AppLog
import dev.soundbox.local.di.AppContainer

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
            container
        }.onFailure { error ->
            AppLog.warn("app", "AppContainer eager init failed; will retry lazily", error)
        }
    }
}
