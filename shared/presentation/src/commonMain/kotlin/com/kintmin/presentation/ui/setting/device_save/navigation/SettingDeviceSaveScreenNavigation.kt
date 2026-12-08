package com.kintmin.presentation.ui.setting.device_save.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.kintmin.presentation.ui.setting.device_save.SettingDeviceSaveScreen
import kotlinx.serialization.Serializable

@Serializable
data class SettingDeviceSaveScreenRoute(val preselectedMediaId: Int? = null)

fun NavController.navigateToSettingDeviceSaveScreen(
    navOptions: NavOptions,
    preselectedMediaId: Int? = null,
) = navigate(SettingDeviceSaveScreenRoute(preselectedMediaId), navOptions)

fun NavGraphBuilder.settingDeviceSaveScreen(
    navigateToBack: () -> Unit,
    navigateToDeviceSaveSelect: (preselectedMediaId: Int?) -> Unit,
) {
    composable<SettingDeviceSaveScreenRoute> { backStackEntry ->
        val preselectedMediaId = backStackEntry.toRoute<SettingDeviceSaveScreenRoute>().preselectedMediaId
        SettingDeviceSaveScreen(
            navigateToBack = navigateToBack,
            navigateToDeviceSaveSelect = { navigateToDeviceSaveSelect(preselectedMediaId) },
        )
    }
}
