package com.centlore.app

import android.app.Application
import com.centlore.app.core.data.LedgerRepository
import com.centlore.data.di.CentloreDataContainer

class CentloreApplication : Application() {
    lateinit var container: CentloreDataContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = CentloreDataContainer(this)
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
