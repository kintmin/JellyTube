package com.kintmin.data.local_datastore

import androidx.datastore.preferences.core.MutablePreferences

/** [value] 가 null 이면 그 항목을 지운다. */
class PreferencesEntry<T>(
    private val preferencesKey: PreferencesKey<T>,
    private val value: T?,
) {
    internal fun writeTo(preferences: MutablePreferences) {
        if (value == null) preferences.remove(preferencesKey.key) else preferences[preferencesKey.key] = value
    }
}
