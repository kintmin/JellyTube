package com.kintmin.presentation.ui.data_migration_share_playlist.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.data_migration_share_playlist.DataMigrationSharePlaylistScreen
import kotlinx.serialization.Serializable

@Serializable
object DataMigrationSharePlaylistScreenRoute

fun NavController.navigateToDataMigrationSharePlaylistScreen(
    navOptions: NavOptions,
) = navigate(DataMigrationSharePlaylistScreenRoute, navOptions)

fun NavGraphBuilder.dataMigrationSharePlaylistScreen(
    navigateToBack: () -> Unit,
    navigateToSend: (playlistIdList: List<Int>) -> Unit,
) {
    composable<DataMigrationSharePlaylistScreenRoute> {
        DataMigrationSharePlaylistScreen(
            navigateToBack = navigateToBack,
            navigateToSend = navigateToSend,
        )
    }
}
