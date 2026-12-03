package com.kintmin.presentation.ui.thumbnail_edit.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import com.kintmin.domain.thumbnail_edit.model.ThumbnailEditTarget
import com.kintmin.presentation.navigation.EnumNavType
import com.kintmin.presentation.ui.thumbnail_edit.ThumbnailEditScreen
import kotlin.reflect.KType
import kotlin.reflect.typeOf
import kotlinx.serialization.Serializable

/** domain 의 [ThumbnailEditTarget] 은 `@Serializable` 이 아니라 라우트에 바로 실을 수 없다. */
@Serializable
enum class ThumbnailEditRouteTarget(val target: ThumbnailEditTarget) {
    AudioMedia(ThumbnailEditTarget.AudioMedia),
    Playlist(ThumbnailEditTarget.Playlist),
}

/** [targetId] 는 [target] 에 따라 곡 id 이거나 플레이리스트 id 다. */
@Serializable
data class ThumbnailEditScreenRoute(
    val target: ThumbnailEditRouteTarget,
    val targetId: Int,
)

internal val thumbnailEditTypeMap: Map<KType, NavType<*>> =
    mapOf(typeOf<ThumbnailEditRouteTarget>() to EnumNavType(ThumbnailEditRouteTarget.entries))

fun NavController.navigateToThumbnailEditScreen(
    target: ThumbnailEditTarget,
    targetId: Int,
    navOptions: NavOptions,
) = navigate(
    ThumbnailEditScreenRoute(
        target = ThumbnailEditRouteTarget.entries.first { it.target == target },
        targetId = targetId,
    ),
    navOptions,
)

fun NavGraphBuilder.thumbnailEditScreen(
    navigateToBack: () -> Unit,
) {
    composable<ThumbnailEditScreenRoute>(typeMap = thumbnailEditTypeMap) {
        ThumbnailEditScreen(navigateToBack = navigateToBack)
    }
}
