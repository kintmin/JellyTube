package com.kintmin.presentation.ui.data_migration_receive

import com.kintmin.domain.playlist.model.PlaylistType
import com.kintmin.presentation.mvi.ThrottledIntent
import com.kintmin.presentation.port.local_network.MigrationSource

sealed interface DataMigrationReceiveIntent {
    data object OnClickSearch : DataMigrationReceiveIntent
    data class OnSelectSource(val source: MigrationSource) : DataMigrationReceiveIntent
    data class OnChangeCode(val code: String) : DataMigrationReceiveIntent
    data object OnClickConnect : DataMigrationReceiveIntent
    data object OnClickRetry : DataMigrationReceiveIntent

    data class OnToggleMergePlaylist(val sourceId: Int) : DataMigrationReceiveIntent
    data class OnClickMergeAll(val isMerging: Boolean) : DataMigrationReceiveIntent
    data class OnSelectDestinationPlaylist(val playlistId: Int) : DataMigrationReceiveIntent
    data class OnCreateDestinationPlaylist(val title: String, val type: PlaylistType) : DataMigrationReceiveIntent, ThrottledIntent

    /** 비밀 플레이리스트도 받을지 바꿨다. 켜면 받는 동안 이 기기의 비밀모드가 켜진다. */
    data class OnToggleAcceptSecret(val accepts: Boolean) : DataMigrationReceiveIntent
    data object OnClickStartReceive : DataMigrationReceiveIntent

    /** 확인 화면에서 받지 않기로 했다. */
    data object OnDeclineReceive : DataMigrationReceiveIntent

    /** 나가기 확인 다이얼로그에서 나가기를 골랐다. */
    data object OnConfirmExit : DataMigrationReceiveIntent, ThrottledIntent
}
