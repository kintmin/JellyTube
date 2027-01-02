package com.kintmin.presentation.ui.ear_training.arcade_run.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.domain.ear_training.model.ArcadeGame
import com.kintmin.domain.ear_training.model.EarLesson
import com.kintmin.domain.ear_training.model.SeaCreatureGrowth
import com.kintmin.presentation.ui.ear_training.arcade_run.ArcadeRunScreen
import kotlinx.serialization.Serializable

/** 게임은 이름으로 나른다. 도메인 enum 은 라우트 인자가 될 수 없다. null 이면 섞어서 한 판이다. */
@Serializable
data class ArcadeRunScreenRoute(val gameName: String? = null) {
    val game: ArcadeGame? get() = gameName?.let(ArcadeGame::valueOf)
}

fun NavController.navigateToArcadeRunScreen(game: ArcadeGame?, navOptions: NavOptions) =
    navigate(ArcadeRunScreenRoute(game?.name), navOptions)

fun NavGraphBuilder.arcadeRunScreen(
    navigateToBack: () -> Unit,
    navigateToLesson: (EarLesson) -> Unit,
    navigateToWrongAnswerNote: () -> Unit,
    navigateToShareCreature: (SeaCreatureGrowth) -> Unit,
) {
    composable<ArcadeRunScreenRoute> {
        ArcadeRunScreen(
            navigateToBack = navigateToBack,
            navigateToLesson = navigateToLesson,
            navigateToWrongAnswerNote = navigateToWrongAnswerNote,
            navigateToShareCreature = navigateToShareCreature,
        )
    }
}
