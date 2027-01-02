package com.kintmin.presentation.ui.ear_training.wrong_answer_note.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.domain.ear_training.model.TrainingTask
import com.kintmin.presentation.ui.ear_training.wrong_answer_note.WrongAnswerNoteScreen
import kotlinx.serialization.Serializable

@Serializable
object WrongAnswerNoteScreenRoute

fun NavController.navigateToWrongAnswerNoteScreen(navOptions: NavOptions) = navigate(WrongAnswerNoteScreenRoute, navOptions)

fun NavGraphBuilder.wrongAnswerNoteScreen(
    navigateToBack: () -> Unit,
    navigateToRun: (TrainingTask) -> Unit,
    navigateToStatistics: () -> Unit,
) {
    composable<WrongAnswerNoteScreenRoute> {
        WrongAnswerNoteScreen(navigateToBack = navigateToBack, navigateToRun = navigateToRun, navigateToStatistics = navigateToStatistics)
    }
}
