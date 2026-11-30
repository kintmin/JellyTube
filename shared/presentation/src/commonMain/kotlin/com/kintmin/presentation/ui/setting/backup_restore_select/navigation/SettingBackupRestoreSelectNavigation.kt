package com.kintmin.presentation.ui.setting.backup_restore_select.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.setting.backup_restore_select.SettingBackupRestoreSelectScreen
import kotlinx.serialization.Serializable

@Serializable
object SettingBackupRestoreSelectScreenRoute

fun NavController.navigateToSettingBackupRestoreSelectScreen(
    navOptions: NavOptions,
) = navigate(SettingBackupRestoreSelectScreenRoute, navOptions)

fun NavGraphBuilder.settingBackupRestoreSelectScreen(
    navigateToBack: () -> Unit,
    navigateToRestorePreview: (fileName: String) -> Unit,
) {
    composable<SettingBackupRestoreSelectScreenRoute> {
        SettingBackupRestoreSelectScreen(
            navigateToBack = navigateToBack,
            navigateToRestorePreview = navigateToRestorePreview,
        )
    }
}
