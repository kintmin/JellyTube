package com.kintmin.presentation.ui.device_save_select.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.device_save_select.DeviceSaveSelectScreen
import kotlinx.serialization.Serializable

@Serializable
data class DeviceSaveSelectScreenRoute(val preselectedMediaId: Int? = null)

fun NavController.navigateToDeviceSaveSelectScreen(
    navOptions: NavOptions,
    preselectedMediaId: Int? = null,
) = navigate(DeviceSaveSelectScreenRoute(preselectedMediaId), navOptions)

fun NavGraphBuilder.deviceSaveSelectScreen(
    navigateToBack: () -> Unit,
    navigateToAudioEdit: (audioMediaId: Int) -> Unit,
) {
    composable<DeviceSaveSelectScreenRoute> {
        DeviceSaveSelectScreen(
            navigateToBack = navigateToBack,
            navigateToAudioEdit = navigateToAudioEdit,
        )
    }
}
