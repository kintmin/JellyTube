package com.kintmin.presentation.ui.data_migration_send.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import com.kintmin.presentation.navigation.EnumNavType
import com.kintmin.presentation.ui.data_migration_send.DataMigrationSendScreen
import com.kintmin.presentation.ui.data_migration_share.MigrationShareKind
import kotlin.reflect.KType
import kotlin.reflect.typeOf
import kotlinx.serialization.Serializable

/** [idList] 는 [kind] 에 따라 플레이리스트나 곡, 프로젝트의 id 다. 동기화에서는 비어 있다. */
@Serializable
data class DataMigrationSendScreenRoute(
    val kind: MigrationShareKind,
    val idList: List<Int> = emptyList(),
)

internal val dataMigrationSendTypeMap: Map<KType, NavType<*>> =
    mapOf(typeOf<MigrationShareKind>() to EnumNavType(MigrationShareKind.entries))

fun NavController.navigateToDataMigrationSendScreen(
    kind: MigrationShareKind,
    navOptions: NavOptions,
    idList: List<Int> = emptyList(),
) = navigate(DataMigrationSendScreenRoute(kind, idList), navOptions)

fun NavGraphBuilder.dataMigrationSendScreen(
    navigateToBack: () -> Unit,
) {
    composable<DataMigrationSendScreenRoute>(typeMap = dataMigrationSendTypeMap) {
        DataMigrationSendScreen(
            navigateToBack = navigateToBack,
        )
    }
}
