package com.kintmin.presentation.ui.data_migration_share_audio.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.data_migration_share_audio.DataMigrationShareAudioScreen
import kotlinx.serialization.Serializable

@Serializable
object DataMigrationShareAudioScreenRoute

fun NavController.navigateToDataMigrationShareAudioScreen(
    navOptions: NavOptions,
) = navigate(DataMigrationShareAudioScreenRoute, navOptions)

fun NavGraphBuilder.dataMigrationShareAudioScreen(
    navigateToBack: () -> Unit,
    navigateToSend: (audioMediaIdList: List<Int>) -> Unit,
) {
    composable<DataMigrationShareAudioScreenRoute> {
        DataMigrationShareAudioScreen(
            navigateToBack = navigateToBack,
            navigateToSend = navigateToSend,
        )
    }
}
