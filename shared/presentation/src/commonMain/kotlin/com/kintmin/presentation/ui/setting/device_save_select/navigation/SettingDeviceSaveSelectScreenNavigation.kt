package com.kintmin.presentation.ui.setting.device_save_select.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.setting.device_save_select.SettingDeviceSaveSelectScreen
import kotlinx.serialization.Serializable

@Serializable
data class SettingDeviceSaveSelectScreenRoute(val preselectedMediaId: Int? = null)

fun NavController.navigateToSettingDeviceSaveSelectScreen(
    navOptions: NavOptions,
    preselectedMediaId: Int? = null,
) = navigate(SettingDeviceSaveSelectScreenRoute(preselectedMediaId), navOptions)

fun NavGraphBuilder.settingDeviceSaveSelectScreen(
    navigateToBack: () -> Unit,
    navigateToAudioEdit: (audioMediaId: Int) -> Unit,
) {
    composable<SettingDeviceSaveSelectScreenRoute> {
        SettingDeviceSaveSelectScreen(
            navigateToBack = navigateToBack,
            navigateToAudioEdit = navigateToAudioEdit,
        )
    }
}
