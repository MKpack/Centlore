package com.centlore.domain.usecase

import com.centlore.domain.model.AccountRecord
import com.centlore.domain.model.CategoryRecord
import com.centlore.domain.model.CustomEventIconRecord
import com.centlore.domain.model.LedgerDomainSnapshot
import com.centlore.domain.model.LifeEventRecord
import com.centlore.domain.model.MerchantProductRecord
import com.centlore.domain.model.QuickTemplateRecord
import com.centlore.domain.model.ThemeConfigData
import com.centlore.domain.model.TransactionAttachmentRecord
import com.centlore.domain.model.TransactionItemRecord
import com.centlore.domain.model.TransactionRecord
import com.centlore.domain.model.UserProfileData
import com.centlore.domain.repository.LedgerDataRepository
import com.centlore.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine

class ObserveLedgerDomainSnapshotUseCase(
    private val ledgerDataRepository: LedgerDataRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
) {
    operator fun invoke(): Flow<LedgerDomainSnapshot> {
        val coreFlow = combine(
            ledgerDataRepository.observeAccounts(),
            ledgerDataRepository.observeEvents(),
            ledgerDataRepository.observeTransactions(),
            ledgerDataRepository.observeAllTransactionItems(),
            ledgerDataRepository.observeAllTransactionAttachments(),
        ) { accounts, events, txs, items, atts ->
            CoreBundle(accounts, events, txs, items, atts)
        }
        val extrasFlow = combine(
            ledgerDataRepository.observeCategories(includeArchived = false),
            ledgerDataRepository.observeAllMerchantProducts(includeArchived = false),
            ledgerDataRepository.observeQuickTemplates(),
            ledgerDataRepository.observeCustomEventIcons(),
        ) { cats, products, templates, icons ->
            ExtrasBundle(cats, products, templates, icons)
        }
        val prefsFlow = combine(
            userPreferencesRepository.observeUserProfile(),
            userPreferencesRepository.observeThemeConfig(),
        ) { profile, theme ->
            profile to theme
        }
        return combine(coreFlow, extrasFlow, prefsFlow) { core, extras, (profile, theme) ->
            LedgerDomainSnapshot(
                accounts = core.accounts,
                events = core.events,
                transactions = core.transactions,
                allItems = core.allItems,
                allAttachments = core.allAttachments,
                categories = extras.categories,
                merchantProducts = extras.merchantProducts,
                quickTemplates = extras.quickTemplates,
                customEventIcons = extras.customEventIcons,
                userProfile = profile,
                themeConfig = theme,
            )
        }
    }

    fun currentSnapshotOrDefault(): LedgerDomainSnapshot {
        fun <T> Flow<T>.peekOr(default: T): T = (this as? StateFlow<T>)?.value ?: default
        return LedgerDomainSnapshot(
            accounts = ledgerDataRepository.observeAccounts().peekOr(emptyList()),
            events = ledgerDataRepository.observeEvents().peekOr(emptyList()),
            transactions = ledgerDataRepository.observeTransactions().peekOr(emptyList()),
            allItems = ledgerDataRepository.observeAllTransactionItems().peekOr(emptyList()),
            allAttachments = ledgerDataRepository.observeAllTransactionAttachments().peekOr(emptyList()),
            categories = ledgerDataRepository.observeCategories(includeArchived = false).peekOr(emptyList()),
            merchantProducts = ledgerDataRepository.observeAllMerchantProducts(includeArchived = false).peekOr(emptyList()),
            quickTemplates = ledgerDataRepository.observeQuickTemplates().peekOr(emptyList()),
            customEventIcons = ledgerDataRepository.observeCustomEventIcons().peekOr(emptyList()),
            userProfile = userPreferencesRepository.observeUserProfile().peekOr(UserProfileData()),
            themeConfig = userPreferencesRepository.observeThemeConfig().peekOr(ThemeConfigData()),
        )
    }

    private data class CoreBundle(
        val accounts: List<AccountRecord>,
        val events: List<LifeEventRecord>,
        val transactions: List<TransactionRecord>,
        val allItems: List<TransactionItemRecord>,
        val allAttachments: List<TransactionAttachmentRecord>,
    )

    private data class ExtrasBundle(
        val categories: List<CategoryRecord>,
        val merchantProducts: List<MerchantProductRecord>,
        val quickTemplates: List<QuickTemplateRecord>,
        val customEventIcons: List<CustomEventIconRecord>,
    )
}
