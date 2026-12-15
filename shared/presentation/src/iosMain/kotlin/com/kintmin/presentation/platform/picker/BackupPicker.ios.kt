package com.kintmin.presentation.platform.picker

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState

/** 폴더는 복사할 수 없어 원본 URL 을 받고, 앱을 다시 켜도 열리도록 security-scoped bookmark 로 남긴다. */
@Composable
actual fun rememberBackupFolderPicker(onPicked: (folderId: String, label: String) -> Unit): FilePickerLauncher {
    val currentOnPicked by rememberUpdatedState(onPicked)
    return rememberFolderPicker { url ->
        val bookmark = url.securityScopedBookmark() ?: return@rememberFolderPicker
        currentOnPicked(bookmark, url.lastPathComponent.orEmpty())
    }
}
