package com.kintmin.presentation.ui.ear_training.pitch_test.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.domain.ear_training.model.PitchTest
import com.kintmin.presentation.ui.ear_training.pitch_test.PitchTestScreen
import kotlinx.serialization.Serializable

/** 종류는 이름으로 나른다. 도메인 enum 은 라우트 인자가 될 수 없다. */
@Serializable
data class PitchTestScreenRoute(val testName: String) {
    val test: PitchTest get() = PitchTest.valueOf(testName)
}

fun NavController.navigateToPitchTestScreen(test: PitchTest, navOptions: NavOptions) =
    navigate(PitchTestScreenRoute(test.name), navOptions)

fun NavGraphBuilder.pitchTestScreen(navigateToBack: () -> Unit) {
    composable<PitchTestScreenRoute> {
        PitchTestScreen(navigateToBack = navigateToBack)
    }
}
