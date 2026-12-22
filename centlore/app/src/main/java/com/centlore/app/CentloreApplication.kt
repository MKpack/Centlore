package com.centlore.app

import android.app.Application
import com.centlore.app.core.data.LedgerRepository
import com.centlore.data.di.CentloreDataContainer
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class CentloreApplication : Application() {

    @Inject
    lateinit var container: CentloreDataContainer

    override fun onCreate() {
        super.onCreate()
        instance = this
        LedgerRepository.bindPersistence(container)
        LedgerRepository.ensureStandaloneEventPhotosLoaded(this)
    }

    companion object {
        @Volatile
        private var instance: CentloreApplication? = null

        fun dataContainer(): CentloreDataContainer? = instance?.container
    }
}
