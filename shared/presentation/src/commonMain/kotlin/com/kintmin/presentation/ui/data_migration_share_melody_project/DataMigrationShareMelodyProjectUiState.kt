package com.kintmin.presentation.ui.data_migration_share_melody_project

import com.kintmin.presentation.ui.data_migration_share_melody_project.list.DataMigrationShareMelodyProjectListItemUiState

data class DataMigrationShareMelodyProjectUiState(
    val projectList: List<DataMigrationShareMelodyProjectListItemUiState> = emptyList(),
    val checkedProjectIdList: List<Int> = emptyList(),
    /** 고른 것을 모두 읽어 봤다. 읽을 수 없는 것은 보내도 담기지 않아, 다 가려낸 뒤에 보낸다. */
    val isCheckedRead: Boolean = true,
) {
    val selectableIdList: List<Int> get() = projectList.filterNot { it.isUnreadable }.map { it.id }
    val checkedCount: Int get() = checkedProjectIdList.size
    val isAllChecked: Boolean get() = selectableIdList.isNotEmpty() && checkedCount == selectableIdList.size
    val isSendEnabled: Boolean get() = checkedCount > 0 && isCheckedRead

    companion object {
        fun getMock() = DataMigrationShareMelodyProjectUiState(
            projectList = DataMigrationShareMelodyProjectListItemUiState.getMockList(),
            checkedProjectIdList = DataMigrationShareMelodyProjectListItemUiState.getMockList()
                .filter { it.isChecked }.map { it.id },
        )
    }
}
