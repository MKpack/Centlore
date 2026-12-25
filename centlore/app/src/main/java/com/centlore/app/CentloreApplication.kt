package com.centlore.app

import android.app.Application
import android.content.Context
import com.centlore.app.core.locale.CentloreLocaleManager
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class CentloreApplication : Application() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(CentloreLocaleManager.wrapContext(base))
    }
}
