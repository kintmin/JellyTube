package com.kintmin.data.local_datastore

import androidx.datastore.preferences.core.MutablePreferences

class PreferencesEntry<T : Any>(
    private val preferencesKey: PreferencesKey<T>,
    private val value: T?,
) {

    internal fun writeTo(preferences: MutablePreferences) {
        if (value == null) preferences.remove(preferencesKey.key) else preferences[preferencesKey.key] = value
    }
}
