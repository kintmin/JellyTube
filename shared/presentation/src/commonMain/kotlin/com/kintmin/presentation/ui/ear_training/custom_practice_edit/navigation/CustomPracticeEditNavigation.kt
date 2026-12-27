package com.kintmin.presentation.ui.ear_training.custom_practice_edit.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.presentation.ui.ear_training.custom_practice_edit.CustomPracticeEditScreen
import kotlinx.serialization.Serializable

/** [createdAtMillis] 는 고칠 연습이고, null 이면 새로 만든다. */
@Serializable
data class CustomPracticeEditScreenRoute(val createdAtMillis: Long? = null)

fun NavController.navigateToCustomPracticeEditScreen(createdAtMillis: Long?, navOptions: NavOptions) =
    navigate(CustomPracticeEditScreenRoute(createdAtMillis), navOptions)

fun NavGraphBuilder.customPracticeEditScreen(navigateToBack: () -> Unit) {
    composable<CustomPracticeEditScreenRoute> {
        CustomPracticeEditScreen(navigateToBack = navigateToBack)
    }
}
