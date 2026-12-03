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

/** [targetId] 는 [target] 에 따라 곡 id 이거나 플레이리스트 id 다. */
@Serializable
data class ThumbnailEditScreenRoute(
    val target: ThumbnailEditTarget,
    val targetId: Int,
)

internal val thumbnailEditTypeMap: Map<KType, NavType<*>> =
    mapOf(typeOf<ThumbnailEditTarget>() to EnumNavType(ThumbnailEditTarget.entries))

fun NavController.navigateToThumbnailEditScreen(
    target: ThumbnailEditTarget,
    targetId: Int,
    navOptions: NavOptions,
) = navigate(ThumbnailEditScreenRoute(target = target, targetId = targetId), navOptions)

fun NavGraphBuilder.thumbnailEditScreen(
    navigateToBack: () -> Unit,
) {
    composable<ThumbnailEditScreenRoute>(typeMap = thumbnailEditTypeMap) {
        ThumbnailEditScreen(navigateToBack = navigateToBack)
    }
}
