package com.veyra.vpn

import android.app.Application
import com.veyra.vpn.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import org.koin.core.logger.Level

class VeyraApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        com.veyra.vpn.ui.home.GlobeMask.load(this)
        startKoin {
            androidLogger(if (BuildConfig.DEBUG) Level.ERROR else Level.NONE)
            androidContext(this@VeyraApplication)
            modules(appModule)
        }
    }
}
