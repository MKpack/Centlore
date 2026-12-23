package com.centlore.app

import android.app.Application
import com.centlore.app.core.data.CentloreLedgerStore
import com.centlore.app.core.data.CentloreLocalMediaStore
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class CentloreApplication : Application() {

    // 由 Hilt 注入并预热响应式状态流与本地相册索引，彻底移除旧全局 LedgerRepository 与 dataContainer()
    @Inject
    lateinit var ledgerStore: CentloreLedgerStore

    @Inject
    lateinit var localMediaStore: CentloreLocalMediaStore
}
