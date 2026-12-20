package com.miui.systemapp.core

import android.app.Application
import android.os.Build
import com.resukisu.resukisu.di.appModules
import com.resukisu.resukisu.domain.usecase.InitializeApplicationUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin

class SysCoreApp : Application() {
    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val processName = getProcessName()
            if (processName.endsWith("CoreService")) {
                // avoid loading unnecessary things when starting CoreService
                return
            }
        }

        val koin = startKoin {
            androidLogger()
            androidContext(this@SysCoreApp)
            modules(appModules)
        }.koin
        runBlocking(Dispatchers.IO) {
            koin.get<InitializeApplicationUseCase>()()
        }
    }
}
