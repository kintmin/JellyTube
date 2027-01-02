package com.kintmin.presentation.ui.ear_training.training_track.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.EarLessonTrack
import com.kintmin.presentation.ui.ear_training.training_track.TrainingTrackScreen
import kotlinx.serialization.Serializable

/** 갈래는 이름으로 나른다. 도메인 타입은 라우트 인자가 될 수 없다. */
@Serializable
data class TrainingTrackScreenRoute(val trackName: String) {
    val track: EarLessonTrack get() = EarLessonTrack.valueOf(trackName)
}

fun NavController.navigateToTrainingTrackScreen(track: EarLessonTrack, navOptions: NavOptions) =
    navigate(TrainingTrackScreenRoute(track.name), navOptions)

fun NavGraphBuilder.trainingTrackScreen(navigateToBack: () -> Unit, navigateToLesson: (EarLesson) -> Unit) {
    composable<TrainingTrackScreenRoute> {
        TrainingTrackScreen(navigateToBack = navigateToBack, navigateToLesson = navigateToLesson)
    }
}
