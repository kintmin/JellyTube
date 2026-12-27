package com.kintmin.presentation.ui.ear_training.lesson.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.TrainingTask
import com.kintmin.presentation.ui.ear_training.lesson.LessonScreen
import kotlinx.serialization.Serializable

/** 과는 이름으로 나른다. 도메인 타입은 라우트 인자가 될 수 없다. [isDaily] 면 오늘의 연습에서 연 것이다. */
@Serializable
data class LessonScreenRoute(val lessonName: String, val isDaily: Boolean = false)

fun NavController.navigateToLessonScreen(lesson: EarLesson, isDaily: Boolean, navOptions: NavOptions) =
    navigate(LessonScreenRoute(lesson.name, isDaily), navOptions)

fun NavGraphBuilder.lessonScreen(navigateToBack: () -> Unit, navigateToRun: (task: TrainingTask, isDaily: Boolean) -> Unit) {
    composable<LessonScreenRoute> { backStackEntry ->
        LessonScreen(
            navigateToBack = navigateToBack,
            navigateToRun = { navigateToRun(it, backStackEntry.toRoute<LessonScreenRoute>().isDaily) },
        )
    }
}
