package com.kintmin.presentation.ui.data_migration_receive.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.data_migration_receive.DataMigrationReceiveScreen
import kotlinx.serialization.Serializable

@Serializable
object DataMigrationReceiveScreenRoute

fun NavController.navigateToDataMigrationReceiveScreen(
    navOptions: NavOptions,
) = navigate(DataMigrationReceiveScreenRoute, navOptions)

fun NavGraphBuilder.dataMigrationReceiveScreen(
    navigateToBack: () -> Unit,
) {
    composable<DataMigrationReceiveScreenRoute> {
        DataMigrationReceiveScreen(
            navigateToBack = navigateToBack,
        )
    }
}
