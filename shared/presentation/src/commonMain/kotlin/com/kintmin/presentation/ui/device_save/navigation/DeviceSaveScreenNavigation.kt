package com.kintmin.presentation.ui.device_save.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.kintmin.presentation.ui.device_save.DeviceSaveScreen
import kotlinx.serialization.Serializable

@Serializable
data class DeviceSaveScreenRoute(val preselectedMediaId: Int? = null)

fun NavController.navigateToDeviceSaveScreen(
    navOptions: NavOptions,
    preselectedMediaId: Int? = null,
) = navigate(DeviceSaveScreenRoute(preselectedMediaId), navOptions)

fun NavGraphBuilder.deviceSaveScreen(
    navigateToBack: () -> Unit,
    navigateToDeviceSaveSelect: (preselectedMediaId: Int?) -> Unit,
) {
    composable<DeviceSaveScreenRoute> { backStackEntry ->
        val preselectedMediaId = backStackEntry.toRoute<DeviceSaveScreenRoute>().preselectedMediaId
        DeviceSaveScreen(
            navigateToBack = navigateToBack,
            navigateToDeviceSaveSelect = { navigateToDeviceSaveSelect(preselectedMediaId) },
        )
    }
}
