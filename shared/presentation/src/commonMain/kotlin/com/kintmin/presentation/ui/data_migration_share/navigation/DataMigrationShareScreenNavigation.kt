package com.kintmin.presentation.ui.data_migration_share.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.data_migration_share.DataMigrationShareScreen
import kotlinx.serialization.Serializable

@Serializable
object DataMigrationShareScreenRoute

fun NavController.navigateToDataMigrationShareScreen(
    navOptions: NavOptions,
) = navigate(DataMigrationShareScreenRoute, navOptions)

fun NavGraphBuilder.dataMigrationShareScreen(
    navigateToBack: () -> Unit,
    navigateToReceive: () -> Unit,
    navigateToSync: () -> Unit,
    navigateToPlaylistSelect: () -> Unit,
    navigateToAudioMediaSelect: () -> Unit,
    navigateToMelodyProjectSelect: () -> Unit,
) {
    composable<DataMigrationShareScreenRoute> {
        DataMigrationShareScreen(
            navigateToBack = navigateToBack,
            navigateToReceive = navigateToReceive,
            navigateToSync = navigateToSync,
            navigateToPlaylistSelect = navigateToPlaylistSelect,
            navigateToAudioMediaSelect = navigateToAudioMediaSelect,
            navigateToMelodyProjectSelect = navigateToMelodyProjectSelect,
        )
    }
}
