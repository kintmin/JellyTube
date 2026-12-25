package com.kintmin.presentation.ui.ear_training.rhythm_test.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.domain.ear_training.model.RhythmTest
import com.kintmin.presentation.ui.ear_training.rhythm_test.RhythmTestScreen
import kotlinx.serialization.Serializable

/** 종류는 이름으로 나른다. 도메인 enum 은 라우트 인자가 될 수 없다. */
@Serializable
data class RhythmTestScreenRoute(val testName: String) {
    val test: RhythmTest get() = RhythmTest.valueOf(testName)
}

fun NavController.navigateToRhythmTestScreen(test: RhythmTest, navOptions: NavOptions) =
    navigate(RhythmTestScreenRoute(test.name), navOptions)

fun NavGraphBuilder.rhythmTestScreen(navigateToBack: () -> Unit) {
    composable<RhythmTestScreenRoute> {
        RhythmTestScreen(navigateToBack = navigateToBack)
    }
}
