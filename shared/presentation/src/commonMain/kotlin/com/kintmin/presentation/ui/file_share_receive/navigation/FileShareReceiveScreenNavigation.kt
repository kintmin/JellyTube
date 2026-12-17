package com.kintmin.presentation.ui.file_share_receive.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.file_share_receive.FileShareReceiveScreen
import kotlinx.serialization.Serializable

@Serializable
object FileShareReceiveScreenRoute

fun NavController.navigateToFileShareReceiveScreen(
    navOptions: NavOptions,
) = navigate(FileShareReceiveScreenRoute, navOptions)

fun NavGraphBuilder.fileShareReceiveScreen(
    navigateToBack: () -> Unit,
) {
    composable<FileShareReceiveScreenRoute> {
        FileShareReceiveScreen(
            navigateToBack = navigateToBack,
        )
    }
}
