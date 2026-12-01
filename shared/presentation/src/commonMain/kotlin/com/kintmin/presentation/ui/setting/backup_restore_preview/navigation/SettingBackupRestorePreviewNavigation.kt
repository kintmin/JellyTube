package com.kintmin.presentation.ui.setting.backup_restore_preview.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.setting.backup_restore_preview.SettingBackupRestorePreviewScreen
import kotlinx.serialization.Serializable

@Serializable
data class SettingBackupRestorePreviewScreenRoute(val fileName: String)

fun NavController.navigateToSettingBackupRestorePreviewScreen(
    fileName: String,
    navOptions: NavOptions,
) = navigate(SettingBackupRestorePreviewScreenRoute(fileName), navOptions)

fun NavGraphBuilder.settingBackupRestorePreviewScreen(
    navigateToBack: () -> Unit,
    navigateToBackupRestore: () -> Unit,
) {
    composable<SettingBackupRestorePreviewScreenRoute> {
        SettingBackupRestorePreviewScreen(
            navigateToBack = navigateToBack,
            navigateToBackupRestore = navigateToBackupRestore,
        )
    }
}
