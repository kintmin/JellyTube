package com.kintmin.presentation.ui.my_music_audio_list.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.kintmin.domain.listening_stats.model.ListenedAudioMediaKind
import com.kintmin.presentation.ui.my_music_audio_list.MyMusicAudioListScreen
import kotlinx.serialization.Serializable

/** 종류는 이름으로 나른다. 도메인 enum 은 라우트 인자가 될 수 없다. */
@Serializable
data class MyMusicAudioListScreenRoute(val kindName: String) {
    val kind: ListenedAudioMediaKind get() = ListenedAudioMediaKind.valueOf(kindName)
}

fun NavController.navigateToMyMusicAudioListScreen(
    kind: ListenedAudioMediaKind,
    navOptions: NavOptions,
) = navigate(MyMusicAudioListScreenRoute(kind.name), navOptions)

fun NavGraphBuilder.myMusicAudioListScreen(
    navigateToBack: () -> Unit,
    navigateToAudioMediaDetail: (audioMediaId: Int) -> Unit,
) {
    composable<MyMusicAudioListScreenRoute> {
        MyMusicAudioListScreen(
            navigateToBack = navigateToBack,
            navigateToAudioMediaDetail = navigateToAudioMediaDetail,
        )
    }
}
