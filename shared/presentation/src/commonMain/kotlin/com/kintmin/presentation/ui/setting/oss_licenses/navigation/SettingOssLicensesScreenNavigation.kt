package com.kintmin.presentation.ui.setting.oss_licenses.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.setting.oss_licenses.SettingOssLicensesScreen
import kotlinx.serialization.Serializable

@Serializable
object SettingOssLicensesScreenRoute

fun NavController.navigateToSettingOssLicensesScreen(
    navOptions: NavOptions,
) = navigate(SettingOssLicensesScreenRoute, navOptions)

fun NavGraphBuilder.settingOssLicensesScreen(
    navigateToBack: () -> Unit,
) {
    composable<SettingOssLicensesScreenRoute> {
        SettingOssLicensesScreen(navigateToBack = navigateToBack)
    }
}
