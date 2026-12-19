package com.centlore.app.feature.profile

import androidx.lifecycle.ViewModel
import com.centlore.app.core.data.LedgerRepository
import com.centlore.app.core.data.LedgerSnapshot
import kotlinx.coroutines.flow.StateFlow

class ProfileViewModel : ViewModel() {
    val snapshot: StateFlow<LedgerSnapshot> = LedgerRepository.snapshot

    fun addAccount(name: String, initialRawBalance: String, subtitle: String) {
        LedgerRepository.addAccount(
            name = name,
            initialRawBalance = initialRawBalance,
            subtitle = subtitle,
        )
        fun reorderAccounts(orderedIds: List<String>) {
        LedgerRepository.reorderAccounts(orderedIds)
    }
}
    fun reorderAccounts(orderedIds: List<String>) {
        LedgerRepository.reorderAccounts(orderedIds)
    }
}
