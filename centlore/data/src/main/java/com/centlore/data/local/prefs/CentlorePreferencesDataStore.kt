package com.centlore.data.local.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore

internal val Context.centloreUserDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "centlore_user_prefs",
)

internal val Context.centloreSecurityDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "centlore_security_prefs",
)
