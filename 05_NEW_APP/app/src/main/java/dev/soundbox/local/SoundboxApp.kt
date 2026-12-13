package dev.soundbox.local

import android.app.Application
import dev.soundbox.local.di.AppContainer

class SoundboxApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
