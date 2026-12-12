package com.kintmin.data.local_datastore

import androidx.datastore.preferences.core.MutablePreferences

class PreferencesEntry<T>(
    private val preferencesKey: PreferencesKey<T>,
    private val value: T,
) {
    internal fun writeTo(preferences: MutablePreferences) {
        preferences[preferencesKey.key] = value
    }
}
