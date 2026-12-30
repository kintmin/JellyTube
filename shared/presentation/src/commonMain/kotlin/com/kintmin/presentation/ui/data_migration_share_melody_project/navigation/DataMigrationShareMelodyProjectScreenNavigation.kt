package com.kintmin.presentation.ui.data_migration_share_melody_project.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.data_migration_share_melody_project.DataMigrationShareMelodyProjectScreen
import kotlinx.serialization.Serializable

@Serializable
object DataMigrationShareMelodyProjectScreenRoute

fun NavController.navigateToDataMigrationShareMelodyProjectScreen(
    navOptions: NavOptions,
) = navigate(DataMigrationShareMelodyProjectScreenRoute, navOptions)

fun NavGraphBuilder.dataMigrationShareMelodyProjectScreen(
    navigateToBack: () -> Unit,
    navigateToSend: (projectIdList: List<Int>) -> Unit,
) {
    composable<DataMigrationShareMelodyProjectScreenRoute> {
        DataMigrationShareMelodyProjectScreen(
            navigateToBack = navigateToBack,
            navigateToSend = navigateToSend,
        )
    }
}
