package com.kintmin.presentation.ui.data_migration_share_melody_project

import com.kintmin.presentation.ui.data_migration_share_melody_project.list.DataMigrationShareMelodyProjectListItemUiState

data class DataMigrationShareMelodyProjectUiState(
    val projectList: List<DataMigrationShareMelodyProjectListItemUiState> = emptyList(),
    val checkedProjectIdList: List<Int> = emptyList(),
) {
    val checkedCount: Int get() = checkedProjectIdList.size
    val isAllChecked: Boolean get() = projectList.isNotEmpty() && checkedCount == projectList.size
    val isSendEnabled: Boolean get() = checkedCount > 0

    companion object {
        fun getMock() = DataMigrationShareMelodyProjectUiState(
            projectList = DataMigrationShareMelodyProjectListItemUiState.getMockList(),
            checkedProjectIdList = DataMigrationShareMelodyProjectListItemUiState.getMockList()
                .filter { it.isChecked }.map { it.id },
        )
    }
}
