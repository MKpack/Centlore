package com.centlore.app.feature.profile

import androidx.lifecycle.ViewModel
import com.centlore.app.core.data.LedgerRepository
import com.centlore.app.core.data.LedgerSnapshot
import kotlinx.coroutines.flow.StateFlow

class ProfileViewModel : ViewModel() {
    val snapshot: StateFlow<LedgerSnapshot> = LedgerRepository.snapshot
    val currencyCode: StateFlow<String> = LedgerRepository.currencyCode
    val hideAssetsByDefault: StateFlow<Boolean> = LedgerRepository.hideAssetsByDefault

    fun setHideAssetsByDefault(hidden: Boolean) {
        LedgerRepository.setHideAssetsByDefault(hidden)
    }

    fun deleteAccount(accountId: String) {
        LedgerRepository.deleteAccount(accountId)
    }

    fun reorderAccounts(orderedIds: List<String>) {
        LedgerRepository.reorderAccounts(orderedIds)
    }
}
